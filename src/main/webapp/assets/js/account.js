/* 账号设置共用登录会话，只在服务端确认后显示账号和导航。 */
function initAccount(session, logout) {
  'use strict';
  const byId = id => document.getElementById(id);
  const form = byId('pwdForm');
  const submit = byId('pwdSubmit');
  const note = byId('acctNote');
  const leave = byId('accountLeave');
  const oldPwd = byId('oldPwd');
  const newPwd = byId('newPwd');
  const confirmPwd = byId('newPwd2');
  const fields = [oldPwd, newPwd, confirmPwd];
  const rules = Array.from(byId('pwdRules').children);
  let busy = false;
  let destination = null;

  session.then(user => {
    const loading = byId('accountLoading');
    if (!user) {
      loading.textContent = '暂时无法读取账号信息。';
      const retry = document.createElement('button');
      retry.className = 'btn btn-ghost';
      retry.textContent = '重新加载';
      retry.onclick = () => location.reload();
      loading.append(retry);
      return;
    }
    loading.hidden = true;
    document.querySelector('.shell').hidden = false;
  });

  function updateRules() {
    const value = newPwd.value;
    const results = [value.length >= 8 && value.length <= 64, /[a-zA-Z]/.test(value), /[0-9]/.test(value)];
    rules.forEach((rule, i) => {
      rule.classList.toggle('passed', results[i]);
      rule.setAttribute('aria-label', rule.textContent + (results[i] ? '，已满足' : '，未满足'));
    });
    return results;
  }

  function fieldError(input, message) {
    const box = byId(input.id + 'Error');
    input.closest('.field').classList.toggle('is-err', !!message);
    input.setAttribute('aria-invalid', String(!!message));
    box.hidden = !message;
    box.textContent = message || '';
    if (message) {
      submit.textContent = '重新提交';
      input.focus();
    }
  }

  fields.forEach(input => {
    const toggle = input.nextElementSibling;
    toggle.addEventListener('click', () => {
      const show = input.type === 'password';
      input.type = show ? 'text' : 'password';
      toggle.setAttribute('aria-pressed', String(show));
    });
    input.addEventListener('input', () => {
      fieldError(input);
      if (input === newPwd) {
        updateRules();
        fieldError(confirmPwd);
      }
    });
  });

  function clearForm() {
    fields.forEach(input => {
      input.value = '';
      input.type = 'password';
      input.nextElementSibling.setAttribute('aria-pressed', 'false');
      fieldError(input);
    });
    updateRules();
    note.hidden = true;
    submit.textContent = '保存新口令';
  }

  function showDone(user, firstChange) {
    clearForm();
    const studentEntry = user.role === 'STUDENT';
    if (!studentEntry || !firstChange) document.body.classList.remove('auth-panel');
    byId('acctFormView').hidden = true;
    byId('acctDoneView').hidden = false;
    byId('enterStudentHome').hidden = !studentEntry;
    const home = byId('returnHome');
    home.hidden = user.role === 'STUDENT';
    if (!home.hidden) {
      home.href = user.role === 'TEACHER' ? 'dashboard.html' : 'registrar.html';
      home.textContent = user.role === 'TEACHER' ? '返回教师看板' : '返回教务工作台';
    }
    (studentEntry ? byId('enterStudentHome') : document.querySelector('.ok-title')).focus();
    if (!studentEntry || !firstChange) window.scrollTo(0, 0);
  }

  byId('pwdAgain').addEventListener('click', () => {
    document.body.classList.remove('auth-panel');
    byId('acctDoneView').hidden = true;
    byId('acctFormView').hidden = false;
    oldPwd.focus();
  });

  form.addEventListener('submit', async event => {
    event.preventDefault();
    if (busy) return;
    note.hidden = true;
    fields.forEach(input => fieldError(input));
    const [length, letters, digits] = updateRules();
    if (!oldPwd.value) return fieldError(oldPwd, '请输入当前口令');
    if (!length) return fieldError(newPwd, '新口令长度应为 8–64 位');
    if (!letters || !digits) return fieldError(newPwd, '新口令须同时包含英文字母和数字');
    if (newPwd.value !== confirmPwd.value) return fieldError(confirmPwd, '两次输入的新口令不一致');

    busy = submit.disabled = true;
    fields.forEach(input => { input.readOnly = true; });
    submit.textContent = '提交中…';
    try {
      const response = await fetch('api/password', {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ oldPassword: oldPwd.value, newPassword: newPwd.value, confirmPassword: confirmPwd.value })
      });
      if (response.status === 401) {
        clearForm();
        location.replace('index.html');
        return;
      }
      if (response.status >= 500) throw new Error('Service unavailable');
      const body = await response.json();
      if (!response.ok || body.success !== true) {
        const msg = body.message || '修改失败，请重试';
        if (msg.includes('当前口令')) return fieldError(oldPwd, '当前口令不正确，请重新输入。其他内容已保留。');
        return fieldError(msg.includes('不一致') ? confirmPwd : newPwd, msg);
      }
      const user = body.data;
      if (!user || user.mustChangePwd !== false || user.role !== document.body.dataset.role.toUpperCase()) {
        clearForm();
        location.reload();
        return;
      }
      showDone(user, response.headers.get('X-Initial-Password-Changed') === 'true');
    } catch {
      note.textContent = '暂时无法确认修改结果，已保留填写内容，请稍后重试。';
      note.hidden = false;
      submit.textContent = '重新提交';
    } finally {
      busy = submit.disabled = false;
      fields.forEach(input => { input.readOnly = false; });
    }
  });

  const dirty = () => fields.some(input => input.value !== '');
  document.addEventListener('click', event => {
    const link = event.target.closest('a[href]');
    if (!link || event.defaultPrevented) return;
    const exit = link.matches('.side-exit, .first-exit');
    if (!exit && (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey || !dirty())) return;
    event.preventDefault();
    if (busy) return;
    destination = link;
    byId('leaveTitle').textContent = exit ? '确认退出登录？' : '放弃本次修改？';
    byId('leaveDetail').textContent = dirty() ? '离开后已填写的口令会被清空，原口令不变。' : '下次使用时需要重新登录。';
    leave.querySelector('[value="cancel"]').textContent = exit ? '取消' : '继续填写';
    leave.querySelector('[value="leave"]').textContent = exit ? '退出登录' : '放弃并离开';
    leave.returnValue = '';
    leave.showModal();
  });
  leave.addEventListener('close', async () => {
    if (leave.returnValue !== 'leave') return;
    clearForm();
    if (!destination.matches('.side-exit, .first-exit')) {
      location.assign(destination.href);
      return;
    }
    busy = submit.disabled = true;
    try {
      await logout();
    } catch {
      busy = submit.disabled = false;
      byId('leaveDetail').textContent = '未能确认退出，请检查网络后重试。';
      leave.returnValue = '';
      leave.showModal();
    }
  });

  window.addEventListener('beforeunload', event => {
    if (!dirty()) return;
    event.preventDefault();
    event.returnValue = '';
  });
  window.addEventListener('pagehide', clearForm);
  window.addEventListener('pageshow', event => {
    if (event.persisted) location.reload();
  });
}

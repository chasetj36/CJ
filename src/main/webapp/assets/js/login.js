(function () {
  var form = document.getElementById('loginForm');
  var err = document.getElementById('err');
  var eye = document.getElementById('eye');
  var pwd = document.getElementById('password');
  var accountInput = document.getElementById('account');
  var submitBtn = form.querySelector('.login-btn');
  var help = document.getElementById('help');
  var dialog = document.getElementById('resetHelp');
  help.addEventListener('click', function () { dialog.showModal(); });
  dialog.addEventListener('close', function () { help.focus(); });

  function showError(message) {
    err.textContent = message;
    err.classList.add('is-on');
  }

  eye.addEventListener('click', function () {
    pwd.type = pwd.type === 'password' ? 'text' : 'password';
    eye.setAttribute('aria-label', pwd.type === 'text' ? '隐藏口令' : '显示口令');
    eye.setAttribute('aria-pressed', String(pwd.type === 'text'));
  });

  form.addEventListener('submit', function (e) {
    e.preventDefault();
    if (submitBtn.disabled) return;
    var account = accountInput.value.trim();
    var password = pwd.value;

    if (!account || !password) {
      showError('请输入账号与登录口令。');
      (account ? pwd : accountInput).focus();
      return;
    }

    err.classList.remove('is-on');
    submitBtn.disabled = true;
    form.setAttribute('aria-busy', 'true');
    submitBtn.textContent = '登录中…';

    fetch('api/session', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ loginName: account, password: password })
    })
      .then(function (res) {
        return res.json().then(function (body) {
          return { status: res.status, body: body };
        });
      })
      .then(function (r) {
        if (!r.body || !r.body.success) {
          showError((r.body && r.body.message) || '账号或口令不正确，请检查后重新输入。');
          return;
        }
        var user = r.body.data;
        // 角色与"是否须改密"都由服务端给出，前端不按登录名格式猜测（BR01 / BR16）
        if (user.mustChangePwd) {
          window.location.href = 'account.html';
        } else {
          window.location.href = user.role === 'REGISTRAR' ? 'registrar.html' : user.role === 'TEACHER' ? 'dashboard.html' : 'my-grades.html';
        }
      })
      .catch(function () {
        // file:// 打开时浏览器会直接拦掉 fetch，表现与"服务没起"一模一样。
        // 分开提示，避免把打开方式的问题误判成后端故障。
        if (location.protocol === 'file:') {
          showError('当前是本地文件方式打开的，浏览器会拦截接口请求。请改用 http://127.0.0.1:8080/grade-keeper/ 访问。');
        } else {
          showError('无法连接服务器，请确认服务已启动后重试。');
        }
      })
      .then(function () {
        form.removeAttribute('aria-busy');
        submitBtn.disabled = false;
        submitBtn.textContent = '登录';
      });
  });
})();

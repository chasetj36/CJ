/* ==========================================================================
   绩枢 · 原型外壳与页面渲染
   --------------------------------------------------------------------------
   侧栏与各页数据区由本文件生成，页面本身只保留结构骨架。
   数据与身份信息均来自后端接口。
   ========================================================================== */

(function () {
  'use strict';


  /* ------------------------------------------------------------- 图标 */

  var ICON = {
    bell: '<svg viewBox="0 0 24 24"><path d="M4 17h16l-2-4V9a6 6 0 0 0-12 0v4zM10 20q2 3 4 0"/></svg>',
    panel: '<svg viewBox="0 0 24 24"><rect x="2" y="4" width="20" height="16" rx="2"/><path d="M9 4v16m8-11-3 3 3 3"/></svg>',
    menu: '<svg viewBox="0 0 24 24"><path d="M3 5h18M3 12h18M3 19h18"/></svg>',
    home: '<svg viewBox="0 0 24 24"><path d="M4 10.5 12 4l8 6.5"/><path d="M6.5 9.5V20h11V9.5"/></svg>',
    folder: '<svg viewBox="0 0 24 24"><path d="M4 7.5A1.5 1.5 0 0 1 5.5 6h4l2 2.5h7A1.5 1.5 0 0 1 20 10v8a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 18V7.5Z"/></svg>',
    book: '<svg viewBox="0 0 24 24"><path d="M5 5.5A1.5 1.5 0 0 1 6.5 4H19v14H6.5A1.5 1.5 0 0 0 5 19.5V5.5Z"/><path d="M5 19.5A1.5 1.5 0 0 1 6.5 18H19v2H6.5"/></svg>',
    layout: '<svg viewBox="0 0 24 24"><rect x="4" y="4.5" width="16" height="15" rx="2"/><path d="M4 9.5h16M10 9.5v10"/></svg>',
    user: '<svg viewBox="0 0 24 24"><circle cx="12" cy="8" r="3"/><path d="M7 19.5a5 5 0 0 1 10 0"/></svg>',
    gear: '<svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="3"/><path d="M10 2h4l.6 2.5 2 .9 2.2-1.2 2.9 3-1.4 2.2.8 2 1.4.6v3l-2.4.6-1.2 1.9.4 2-3.4 2-1.6-1.7h-4.6l-1.6 1.7-3.4-2 .4-2-1.2-1.9L1.5 15v-3l1.4-.6.8-2-1.4-2.2 2.9-3 2.2 1.2 2-.9z"/></svg>',
    exit: '<svg viewBox="0 0 24 24"><path d="M14 5.5H6.5A1.5 1.5 0 0 0 5 7v10a1.5 1.5 0 0 0 1.5 1.5H14"/><path d="M16 8.5 19.5 12 16 15.5M9.5 12h10"/></svg>',
    grid: '<svg viewBox="0 0 24 24"><rect x="4" y="5" width="6.5" height="6" rx="1.2"/><rect x="13.5" y="5" width="6.5" height="6" rx="1.2"/><rect x="4" y="13" width="6.5" height="6" rx="1.2"/><rect x="13.5" y="13" width="6.5" height="6" rx="1.2"/></svg>',
    db: '<svg viewBox="0 0 24 24"><ellipse cx="12" cy="6.8" rx="7" ry="2.8"/><path d="M5 6.8v10.4c0 1.5 3.1 2.8 7 2.8s7-1.3 7-2.8V6.8"/><path d="M5 12c0 1.5 3.1 2.8 7 2.8s7-1.3 7-2.8"/></svg>',
    bars: '<svg viewBox="0 0 24 24"><path d="M6 19v-6M12 19V8M18 19v-8"/><path d="M4 19h16"/></svg>',
    search: '<svg viewBox="0 0 24 24"><circle cx="11" cy="11" r="6"/><path d="M15.5 15.5 20 20"/></svg>',
    eye: '<svg viewBox="0 0 24 24"><path d="M3 12s3.3-5.5 9-5.5S21 12 21 12s-3.3 5.5-9 5.5S3 12 3 12Z"/><circle cx="12" cy="12" r="2.4"/></svg>',
    pencil: '<svg viewBox="0 0 24 24"><path d="M4 20h4l10-10-4-4L4 16v4Z"/><path d="M13.5 6.5l4 4"/></svg>',
    trash: '<svg viewBox="0 0 24 24"><path d="M5.5 7.5h13M9.5 7.5V5.5h5v2M7.5 7.5 8.3 19h7.4l.8-11.5"/></svg>',
    chevron: '<svg viewBox="0 0 24 24"><path d="M9 5.5 15.5 12 9 18.5"/></svg>',
    ban: '<svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="8.5"/><path d="M6.2 17.8 17.8 6.2"/></svg>',
    check: '<svg viewBox="0 0 24 24"><path d="M5 12.5 10 17.5 19 7"/></svg>'
  };

  var NAV = {
    registrar: [
      { key: 'registrar', href: 'registrar.html', label: '教务工作台', icon: 'grid' },
      { key: 'progress', href: 'registrar.html?view=courses', label: '课程进度', icon: 'book' },
      { key: 'approvals', href: 'registrar.html?view=corrections', label: '更正审批', icon: 'check' },
      { key: 'account', href: 'account.html', label: '账号设置', icon: 'gear' }
    ],
    teacher: [
      { key: 'dashboard', href: 'dashboard.html', label: '教师看板', icon: 'grid' },
      { key: 'classes', href: 'classes.html', label: '班级目录', icon: 'folder' },
      { key: 'courses', href: 'courses.html', label: '我的课程', icon: 'book' },
      { key: 'workspace', href: 'workspace.html', label: '课程工作台', icon: 'layout' },
      { key: 'affairs', href: 'affairs.html', label: '通知与申请', icon: 'bell' },
      { key: 'account', href: 'account.html', label: '账号设置', icon: 'gear' }
    ],
    student: [
      { key: 'my-grades', href: 'my-grades.html', label: '我的课程与成绩', icon: 'book' },
      { key: 'affairs', href: 'affairs.html', label: '通知与申请', icon: 'bell' },
      { key: 'profile', href: 'profile.html', label: '个人信息', icon: 'user' },
      { key: 'account', href: 'account.html', label: '账号设置', icon: 'gear' }
    ]
  };

  // 共用页只沿用本标签页已确认的导航身份；权限仍由服务端判断。
  var SHARED_PAGES = ['account', 'affairs', 'communication', 'profile-requests'];
  var NAV_ROLE_KEY = 'gk:navigation-role';

  function rememberNavRole(role) {
    try {
      if (role) window.sessionStorage.setItem(NAV_ROLE_KEY, role);
      else { window.sessionStorage.removeItem(NAV_ROLE_KEY); window.sessionStorage.removeItem('gk:navigation-account'); }
    } catch (e) { /* 禁用存储时，等待真实会话身份。 */ }
  }

  /* ------------------------------------------------------------- 工具 */

  function $(sel, root) { return (root || document).querySelector(sel); }

  function esc(s) {
    return String(s == null ? '' : s)
      .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  // All teachers share the same labels, based on saved counts and publication history.
  function sheetLabel(g) {
    if (!g || !Number(g.sheetId)) return '未建单';
    if (g.status === 'confirmed') return '已确认';
    if (g.confirmedAt) return '更正中';
    var members = Number(g.memberCount) || 0, entered = Number(g.enteredCount) || 0;
    if (members > 0 && entered === members) return '待确认';
    return entered > 0 ? '录入中' : '未录入';
  }

  function chip(status, text) {
    var cls = status === 'confirmed' ? 'chip-done' : 'chip-draft';
    return '<span class="chip ' + cls + '">' + esc(text) + '</span>';
  }

  function avatarSq(glyph) {
    return '<span class="avatar-sq">' + (ICON[glyph] || ICON.grid) + '</span>';
  }

  function filled(rows, fn) {
    return rows.map(fn).join('');
  }

  /* --------------------------------------------------------- 弹窗与提示 */

  /*
     这一组原本长在课程工作台内部，S33 的录分设置也要用，挪到顶层共用。
     弹窗里装的常常是刚填好的一大片内容，所以遮罩不响应点击关闭：
     手指在触屏上蹭一下就把整页输入清空，是最难解释给用户听的一类事故。
  */

  var modalHost = null;

  function closeModal() {
    if (modalHost && modalHost.parentNode) {
      modalHost.close();
      modalHost.remove();
    }
    modalHost = null;
  }

  /**
   * 弹窗外壳。原型 S19/S21/S22 与 S33 共用。
   *
   * @param {Object} opts title/sub/body/buttons/wide/cls/icon
   */
  function showModal(opts) {
    closeModal();
    var buttons = opts.buttons || [];
    var foot = buttons.map(function (b, i) {
      return '<button type="button" class="btn ' + (b.primary ? 'btn-primary' : 'btn-ghost') + (b.danger ? ' btn-danger' : '') +
        (buttons.length === 1 ? ' btn-single' : '') + '" data-idx="' + i + '">' +
        esc(b.text) + '</button>';
    }).join('');

    var mask = document.createElement('dialog');
    mask.className = 'modal-mask';
    mask.innerHTML =
      '<div class="modal' + (opts.wide ? ' modal-wide' : '') +
        (opts.cls ? ' ' + opts.cls : '') + '" data-content="modal">' +
        (opts.icon ? '<div class="modal-ico">' + opts.icon + '</div>' : '') +
        '<h3 id="feedbackTitle" class="modal-title">' + esc(opts.title) + '</h3>' +
        (opts.sub ? '<p class="modal-sub">' + esc(opts.sub) + '</p>' : '') +
        (opts.body || '') +
        '<div class="modal-foot">' + foot + '</div>' +
      '</div>';

    mask.addEventListener('click', function (e) {
      var btn = e.target.closest ? e.target.closest('.modal-foot .btn') : null;
      if (!btn || mask !== modalHost || mask.getAttribute('aria-busy') === 'true') return;
      var def = buttons[Number(btn.getAttribute('data-idx'))];
      if (!def) return;
      // 先关再执行：处理函数可能马上打开下一个弹窗（"查看最新值"就是这种）
      if (!def.keepOpen) closeModal();
      if (def.onClick) def.onClick();
    });

    mask.setAttribute('aria-labelledby', 'feedbackTitle');
    var cancel = Array.from(mask.querySelectorAll('.modal-foot button')).find(function (btn) {
      return /^(取消|关闭|知道了|返回录入|返回设置|暂不|留在)/.test(btn.textContent);
    });
    function dismiss() {
      if (cancel) cancel.click();
      else closeModal();
    }
    mask.addEventListener('cancel', function (event) {
      event.preventDefault();
      dismiss();
    });
    var close = closeButton(dismiss);
    mask.querySelector('.modal').appendChild(close);
    document.body.appendChild(mask);
    modalHost = mask;
    mask.showModal();
    var target = mask.querySelector('.btn-danger') ? cancel :
      mask.querySelector('input:not([type=hidden]):enabled,textarea:enabled,select:enabled');
    (target || cancel || close).focus({preventScroll:true});
  }

  // 顶层对话框负责焦点边界，避免点击空白后 Tab 跳到浏览器工具栏。
  document.addEventListener('keydown', function (event) {
    var dialog = event.target.closest('dialog:modal');
    if (!dialog || event.key !== 'Tab' || event.defaultPrevented) return;
    var controls = Array.from(dialog.querySelectorAll(
      'button:enabled, input:enabled, textarea:enabled, select:enabled, a[href], [tabindex]'
    )).filter(function (el) { return el.tabIndex >= 0 && el.getClientRects().length && !el.closest('[inert]'); });
    var first = controls[0], last = controls[controls.length - 1];
    if (!first || event.target === dialog || event.target === (event.shiftKey ? first : last)) {
      event.preventDefault();
      if (first) (event.shiftKey ? last : first).focus();
    }
  });

  document.addEventListener('toggle', function (event) {
    var dialog = event.target;
    if (!dialog.matches('dialog.modal[open]') || dialog.querySelector('.feedback-close')) return;
    var cancel = dialog.querySelector('#gradeTrialCancel,#gradeSchemeCancel,#gradeImportCancel,#registrarDialogCancel,#sheetPublicationClose,#analysisClose,#classReportCancel');
    if (cancel) dialog.appendChild(closeButton(function () { cancel.click(); }));
  }, true);

  function closeButton(action) {
    var button = document.createElement('button');
    button.type = 'button';
    button.className = 'feedback-close';
    button.setAttribute('aria-label', '关闭');
    button.innerHTML = '<svg width="18" height="18" viewBox="0 0 20 20" aria-hidden="true"><path d="M5 5L15 15M15 5L5 15" stroke="currentColor" stroke-width="1.8"/></svg>';
    button.addEventListener('click', action);
    return button;
  }

  // 原生对话框在顶层显示，消息也挂到当前对话框，关闭时一起清理。
  function toast(text, tone) {
    tone = tone || (/^已/.test(text) ? 'success' : 'info');
    var host = document.querySelector('dialog:modal:focus-within') || document.body;
    var stack = host.querySelector(':scope > .feedback-stack');
    if (!stack) {
      stack = document.createElement('div');
      stack.className = 'feedback-stack';
      host.appendChild(stack);
      if (host !== document.body) host.addEventListener('close', function () { stack.remove(); }, {once:true});
    }
    var prior = Array.from(stack.children).find(function (item) {
      return item.dataset.tone === tone && item.textContent === text;
    });
    if (prior) prior.remove();
    if (stack.childElementCount >= 3) stack.firstElementChild.remove();
    var item = document.createElement('div');
    item.className = 'feedback-note';
    item.dataset.tone = tone;
    item.setAttribute('role', tone === 'error' ? 'alert' : 'status');
    var path = {success:'M5 12l5 5 9-10',warning:'M12 6v8m0 3v1',error:'M8 8l8 8M16 8l-8 8',info:'M12 10v8m0-12v1'};
    item.innerHTML = '<svg width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><circle cx="12" cy="12" r="10"/><path d="' + (path[tone] || path.info) + '"/></svg>';
    var label = document.createElement('span');
    label.textContent = text;
    var timer;
    function remove() { clearTimeout(timer); item.remove(); }
    function resume() {
      clearTimeout(timer);
      if (!item.matches(':hover,:focus-within')) timer = setTimeout(remove, tone === 'error' ? 6000 : tone === 'warning' ? 4000 : 2500);
    }
    item.append(label, closeButton(remove));
    stack.appendChild(item);
    ['mouseenter','mouseleave','focusin','focusout'].forEach(function (event) {
      item.addEventListener(event, function () { queueMicrotask(resume); });
    });
    resume();
  }
  function confirmCorrection(field, record, approve) {
    showModal({
      title: '批准资料纠错？',
      sub: field + '将由“' + record.beforeLabel + '”改为“' + record.requestedLabel + '”。请确认已核对。',
      buttons: [
        { text: '取消' },
        { text: '批准并更正', primary: true, danger: true, onClick: approve }
      ]
    });
  }
  window.GKFeedback = { toast: toast, confirmCorrection: confirmCorrection };

  /** DECIMAL(6,2) 读出来是 59.90，界面按原型显示 59.9 / 0 */
  function fmtScore(value) {
    if (value === null || value === undefined || value === '') return '';
    var s = String(value);
    if (s.indexOf('.') < 0) return s;
    return s.replace(/0+$/, '').replace(/\.$/, '');
  }

  /**
   * 表单里的一格：标签 + 输入框 + 该格自己的错误文字。
   *
   * <p>错误落在出问题的那一格下面，而不是顶部一条总述：原型 S12 画的就是代码框红边 +
   * 紧贴其下的红字，教师在填第二格时还能看见第一格的冲突原因。
   *
   * <p>建课、改名与添加学生共用这一个函数，三处弹窗的字体、间距、错误态才不会各走各的。
   */
  function formRow(id, label, value, placeholder, extra, bad) {
    return '<div class="field' + (bad ? ' is-err' : '') + '">' +
      '<label for="' + id + '">' + esc(label) + '</label>' +
      '<input class="input" id="' + id + '" value="' + esc(value) + '"' +
        (placeholder ? ' placeholder="' + esc(placeholder) + '"' : '') +
        (extra || '') + '>' +
      (bad ? '<p class="field-err">' + esc(bad) + '</p>' : '') +
      '</div>';
  }

  /**
   * 弹窗里的输入框在按钮回调触发时已被摘掉，读 DOM 只能拿到 null。
   * 统一在 input 事件里把值同步进传入的 draft，提交时读副本。
   */
  function bindDraft(ids, draft, keys) {
    ids.forEach(function (id, i) {
      var el = document.getElementById(id);
      if (!el) return;
      el.addEventListener('input', function () { draft[keys[i]] = el.value; });
    });
  }

  function createPager(host, repaint) {
    var page = 1, pages = 1, size = 20;
    function move(offset) {
      var next = page + offset;
      if (next < 1 || next > pages) return false;
      page = next;
      repaint();
      return true;
    }
    if (host) host.addEventListener('click', function (e) {
      var button = e.target.closest('[data-page]');
      if (!button || button.disabled) return;
      move(Number(button.dataset.page));
    });
    return {
      reset: function () { page = 1; },
      move: move,
      slice: function (items) {
        pages = Math.max(1, Math.ceil(items.length / size));
        page = Math.max(1, Math.min(page, pages));
        if (host) host.innerHTML =
          '<button class="btn btn-ghost btn-sm" type="button" data-page="-1"' + (page === 1 ? ' disabled' : '') + '>上一页</button>' +
          '<span class="current" aria-live="polite">第 ' + page + ' / ' + pages + ' 页 · 每页 ' + size + ' 条</span>' +
          '<button class="btn btn-ghost btn-sm" type="button" data-page="1"' + (page === pages ? ' disabled' : '') + '>下一页</button>';
        return items.slice((page - 1) * size, page * size);
      }
    };
  }

  /* ------------------------------------------------------------- 外壳 */

  var roleNames = { teacher: '教师', student: '学生', registrar: '教务' };
  var unreadCount = 0;

  function updateUnread(count) {
    unreadCount = Math.max(0, Number(count) || 0);
    var bell = $('.bar-bell:not(.bar-approval)');
    if (bell) {
      bell.classList.toggle('has-unread', !!unreadCount);
      bell.title = '消息通知，未读 ' + unreadCount + ' 条';
      bell.setAttribute('aria-label', bell.title);
    }
    var badge = $('.nav-badge:not(.approval-count)');
    if (!badge) return;
    badge.hidden = !unreadCount;
    badge.textContent = unreadCount > 99 ? '99+' : String(unreadCount);
    var hint = unreadCount ? '，' + unreadCount + ' 条未读通知' : '';
    var link = badge.parentElement;
    link.title = '通知与申请' + hint;
    link.setAttribute('aria-label', link.title);
    var menu = $('.nav-trigger');
    menu.classList.toggle('has-unread', !!unreadCount);
    menu.setAttribute('aria-label', '展开导航' + hint);
  }

  // 当前页只保留一份通知数据，事项页和教务页可直接提交其已有的响应。
  var notices = null, noticeFailed = false, noticeBusy = false;
  function renderNotices(data) {
    notices = data;
    noticeFailed = !data;
    updateUnread(data ? data.unread : 0);
    var panel = $('#navNotices');
    if (!panel) return;
    var rows = data ? data.items.slice(0, 5) : [];
    panel.innerHTML = '<strong>消息通知</strong>' +
      (data ? '<span>未读 ' + unreadCount + '</span>' : '') +
      (noticeFailed ? '<p>通知加载失败，请稍后重试。</p><button type="button">重新加载</button>' :
        rows.map(function (row) {
          var read = Number(row.isRead) === 1;
          return '<a class="notice-row" href="affairs.html?tab=notifications&amp;notice=' + encodeURIComponent(row.id) + '">' +
            '<strong>' + (read ? '' : '<em>未读</em>') + esc(row.title) + '</strong><span>' +
            esc(row.message) + '</span><small>' + esc(row.createdAt) + '</small></a>';
        }).join('') || '<p>暂无通知</p>') +
      '<a class="notice-all" href="affairs.html?tab=notifications">查看全部通知</a>';
    if (data) document.dispatchEvent(new CustomEvent('notifications:loaded', { detail: unreadCount }));
  }

  async function loadNotices() {
    if (noticeBusy) return;
    noticeBusy = true;
    var panel = $('#navNotices');
    if (panel) panel.textContent = '正在加载通知…';
    try {
      var reply = await fetch('api/notifications');
      var body = await reply.json();
      if (!reply.ok || !body.success || !Array.isArray(body.data.items)) throw Error();
      renderNotices(body.data);
    } catch (_) {
      renderNotices(null);
    } finally {
      noticeBusy = false;
    }
  }

  function approvalCount(count) {
    var badge = $('.approval-count'), bell = $('.bar-approval');
    var label = '更正审批' + (count == null ? '' : '，全部学期待审批 ' + count + ' 条');
    if (badge) {
      badge.hidden = !count;
      badge.textContent = count > 99 ? '99+' : String(count || '');
      badge.parentElement.setAttribute('aria-label', label);
    }
    if (bell) {
      bell.title = label;
      bell.setAttribute('aria-label', label);
      bell.classList.toggle('has-unread', !!count);
    }
  }

  function bindAlerts(role, page) {
    var host = $('.bar-alerts');
    if (role === 'registrar') {
      host.innerHTML = '<a class="bar-bell bar-approval" href="registrar.html?view=corrections">' + ICON.bell + '</a>';
      approvalCount(null);
      // 教务工作台与待审视图由 registrar.js 传回数量。
      if (page !== 'registrar' || ['courses','history'].includes(new URLSearchParams(location.search).get('view'))) {
        fetch('api/registrar/corrections').then(r => r.json()).then(body => {
          if (body.success && Array.isArray(body.data)) approvalCount(body.data.length);
        }).catch(() => approvalCount(null));
      }
      return;
    }
    host.innerHTML = '<button type="button" class="bar-bell" aria-label="消息通知" aria-expanded="false" aria-controls="navNotices">' +
      ICON.bell + '</button><section id="navNotices" aria-label="消息通知" aria-live="polite" hidden>正在加载通知…</section>';
    var button = $('.bar-bell', host), panel = $('#navNotices');
    function close(restore) {
      panel.hidden = true;
      button.setAttribute('aria-expanded','false');
      if (restore) button.focus();
    }
    button.onclick = function () {
      if (!panel.hidden) return close(true);
      panel.hidden = false;
      button.setAttribute('aria-expanded','true');
    };
    panel.onclick = function (e) {
      if (e.target.closest('button')) {
        button.focus();
        if (page === 'affairs' || page === 'communication') {
          panel.textContent = '正在加载通知…';
          document.getElementById(page + 'Refresh').click();
        } else loadNotices();
      }
    };
    document.addEventListener('click', e => {
      if (!panel.hidden && !e.composedPath().includes(host)) close(host.contains(document.activeElement));
    });
    document.addEventListener('focusin', e => {
      if (!panel.hidden && !host.contains(e.target)) close(false);
    });
    document.addEventListener('keydown', e => {
      if (!panel.hidden && e.key === 'Escape') { e.preventDefault(); close(true); }
    });
    if (page !== 'affairs' && page !== 'communication') loadNotices();
    else if (notices || noticeFailed) renderNotices(notices);
  }

  function breadcrumbs(courseName) {
    var nav = $('.bar-path');
    if (!nav) return;
    var page = document.body.dataset.nav, role = document.body.dataset.role;
    var query = new URLSearchParams(location.search), view = query.get('view');
    var key = page, child = '';
    if (page === 'registrar') {
      if (view === 'courses') {
        key = 'progress';
        child = query.has('sheet') ? '考试结果核定' : query.get('archive') === '1' ? '课程归档' : '';
      } else if (view === 'corrections' || view === 'history') {
        key = 'approvals';
        if (view === 'history') child = '审批历史';
      }
    } else if (page === 'workspace') child = courseName || '';
    else if (page === 'communication' || page === 'profile-requests') key = 'affairs';
    var entry = (NAV[role] || []).find(it => it.key === key);
    if (!entry) return;
    nav.replaceChildren();
    if (child) {
      var parent = document.createElement('a');
      parent.textContent = entry.label;
      var url = new URL(entry.href, location.href);
      if (page === 'workspace') url = new URL('courses.html', location.href);
      if (query.has('term')) url.searchParams.set('term',query.get('term'));
      parent.href = url.href;
      nav.append(parent);
    }
    var label = document.createElement('strong');
    label.className = 'bar-title';
    label.title = label.textContent = child || entry.label;
    nav.append(label);
  }

  window.addEventListener('pageshow', e => {
    if (!e.persisted || !$('.bar-alerts')) return;
    fetch('api/me').then(r => r.json()).then(body => {
      if (!body.success || body.data.loginName !== $('.bar-alerts').dataset.owner) location.reload();
      else if ($('#navNotices')) loadNotices();
    }).catch(() => location.reload());
  });

  function mountShell() {
    var shell = $('.shell');
    if (!shell) return;
    var role = document.body.dataset.role;
    var page = document.body.dataset.nav;
    var active = page === 'communication' || page === 'profile-requests' ? 'affairs' : page;
    if (page === 'registrar') {
      var view = new URLSearchParams(location.search).get('view');
      if (view === 'courses') active = 'progress';
      if (view === 'corrections' || view === 'history') active = 'approvals';
    }
    var roleName = roleNames[role] ? roleNames[role] + '端' : '绩枢';
    var items = NAV[role] || [];
    var sidebar = $('.sidebar', shell);
    if (!sidebar) {
      shell.insertAdjacentHTML('afterbegin',
        '<aside class="sidebar" id="appNavigation">' +
          '<div class="side-brand"><img src="assets/logo.svg" alt="" width="40" height="40"><span>绩枢</span>' +
            '<button type="button" class="nav-toggle" aria-controls="appLinks">' + ICON.panel + '</button></div>' +
          '<nav class="side-nav" id="appLinks"></nav>' +
          '<div class="side-foot">' +
            '<a class="side-user" href="account.html" title="账号设置">' +
              '<span class="avatar" data-me="initial"></span>' +
              '<span class="side-identity"><strong data-me="name">加载中</strong><small data-me="role-line">身份确认中</small></span>' +
              ICON.gear + '</a>' +
            '<a class="side-exit" href="index.html" aria-label="退出登录" title="退出登录">' + ICON.exit + '<span>退出登录</span></a>' +
          '</div>' +
        '</aside>' +
        '<header class="app-bar">' +
          '<button type="button" class="nav-trigger" aria-label="展开导航" aria-controls="appNavigation" aria-expanded="false">' + ICON.menu + '</button>' +
          '<span class="bar-role"></span><nav class="bar-path" aria-label="面包屑"></nav>' +
          '<div class="bar-alerts"></div>' +
        '</header>' +
        '<button type="button" class="nav-shade" tabindex="-1" aria-label="关闭导航"></button>');
      sidebar = $('.sidebar', shell);
      bindNavigation(shell);
      bindLogout();
    }
    if (sidebar.dataset.role === role) return;
    sidebar.dataset.role = role;
    $('.bar-role', shell).textContent = roleName;
    breadcrumbs();
    var links = $('.side-nav', sidebar);
    links.setAttribute('aria-label', roleName + '导航');
    links.innerHTML = filled(items, function (it) {
      var selected = it.key === active;
      return '<a class="nav-item" href="' + it.href + '" title="' + it.label + '" aria-label="' + it.label + '"' +
        (selected ? ' aria-current="page"' : '') + '>' + ICON[it.icon] + '<span>' + it.label + '</span>' +
        (it.key === 'affairs' ? '<b class="nav-badge" hidden></b>' : it.key === 'approvals' ? '<b class="nav-badge approval-count" hidden></b>' : '') + '</a>';
    });
    updateUnread(unreadCount);
  }

  function bindNavigation(shell) {
    var small = matchMedia('(max-width: 1210px)');
    var toggle = $('.nav-toggle', shell);
    var trigger = $('.nav-trigger', shell);
    var sidebar = $('.sidebar', shell);
    var bar = $('.app-bar', shell);
    var main = $('.main', shell);
    var compact = false;
    try { compact = sessionStorage.getItem('gk:compact-nav') === '1'; } catch (e) {}

    function drawer(open) {
      var wasOpen = shell.classList.contains('nav-open');
      shell.classList.toggle('nav-open', open);
      trigger.setAttribute('aria-expanded', String(open));
      bar.inert = main.inert = open;
      if (open) toggle.focus();
      else if (wasOpen) (small.matches ? trigger : toggle).focus();
    }

    function layout() {
      drawer(false);
      shell.classList.toggle('nav-compact', !small.matches && compact);
      toggle.title = small.matches ? '关闭导航' : compact ? '展开导航' : '收起导航';
      toggle.setAttribute('aria-label', toggle.title);
      if (small.matches) toggle.removeAttribute('aria-expanded');
      else toggle.setAttribute('aria-expanded', String(!compact));
    }

    trigger.addEventListener('click', function () { drawer(true); });
    $('.nav-shade', shell).addEventListener('click', function () { drawer(false); });
    toggle.addEventListener('click', function () {
      if (small.matches) return drawer(false);
      compact = !compact;
      try { sessionStorage.setItem('gk:compact-nav', compact ? '1' : '0'); } catch (e) {}
      layout();
    });
    sidebar.addEventListener('keydown', function (event) {
      if (!shell.classList.contains('nav-open')) return;
      if (event.key === 'Escape') drawer(false);
      if (event.key !== 'Tab') return;
      var last = $('.side-exit', sidebar);
      if (event.shiftKey && document.activeElement === toggle) {
        event.preventDefault();
        last.focus();
      } else if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault();
        toggle.focus();
      }
    });
    small.addEventListener('change', layout);
    layout();
  }

  /* ------------------------------------------------------------- 会话 */

  async function endSession() {
    var res = await fetch('api/session', { method: 'DELETE' });
    if (!res.ok && res.status !== 401) throw new Error('Logout failed');
    rememberNavRole(null);
    window.location.replace('index.html');
  }

  /**
   * 退出登录：先让服务端作废会话，再回登录页。
   * 若直接跳转，服务端会话还在，按浏览器后退键又能回到内页，
   * 而且已登录状态访问登录页会被过滤器再送回内页，看起来像"退不出去"。
   *
   * 账号设置页由独立的确认框处理退出。
   */
  function bindLogout() {
    // 账号页的退出、放弃填写使用同一个确认框。
    if (document.body.dataset.nav === 'account') return;
    var leaving = false;
    var exits = document.querySelectorAll('.side-exit, a[href="index.html"]');
    Array.prototype.forEach.call(exits, function (el) {
      if (el.dataset.logoutBound) return;
      el.dataset.logoutBound = 'true';
      el.addEventListener('click', function (e) {
        e.preventDefault();
        if (leaving) return;
        leaving = true;
        endSession().catch(function () {
          leaving = false;
          toast('未能确认退出，请检查网络后重试，暂勿离开设备。', 'error');
        });
      });
    });
  }

  /**
   * 用服务端会话校正界面：姓名、角色、以及"这个人该不该看这个页面"。
   *
   * 后端没启动时（直接双击打开 html 预览原型）这里会静默失败，
   * 身份信息保持加载占位，避免把演示账号误认为当前用户。
   */
  function syncSession() {
    return fetch('api/me', { headers: { 'Accept': 'application/json' } })
      .then(function (res) {
        if (res.status === 401) {
          rememberNavRole(null);
          window.location.href = 'index.html';
          return null;
        }
        return res.json();
      })
      .then(function (body) {
        if (!body || !body.success || !body.data) return;
        var user = body.data;
        var actual = user.role.toLowerCase();
        var expected = document.body.dataset.role;

        // 账号设置页是三种角色共用的（首次登录强制改密会落到这里），
        // 因此不参与角色归属校验，否则教师改密会被弹回看板、又被拦截回来，来回打转。
        if (expected && expected !== actual && !SHARED_PAGES.includes(document.body.dataset.nav)) {
          window.location.href = NAV[actual][0].href;
          return;
        }

        rememberNavRole(actual);
        document.body.dataset.role = actual;
        if (document.body.dataset.nav === 'account') {
          document.body.classList.toggle('auth-panel', user.mustChangePwd === true);
        }
        mountShell();
        var page = document.body.dataset.nav;
        // 事项页面自行加载并在标记已读后同步角标，避免较早的请求覆盖新状态。
        if (!user.mustChangePwd) {
          $('.bar-alerts').dataset.owner = user.loginName;
          bindAlerts(actual, page);
        }
        $('.side-user').title = user.displayName + '，账号设置';
        $('.side-identity strong').title = user.displayName;
        fill('[data-me="name"]', user.displayName);
        fill('[data-me="initial"]', user.displayName.charAt(0));
        fill('[data-me="login"]', user.loginName);
        fill('[data-me="role"]', roleNames[actual]);
        fill('[data-me="role-line"]', roleNames[actual] + ' · ' + user.loginName);
        $('.side-user').setAttribute('aria-label', user.displayName + '，账号设置');

        // 看板问候语按原型口径称"姓 + 老师"，取姓名首字，不把全名念一遍
        var greetTitle = $('.greet-title');
        if (greetTitle) {
          greetTitle.textContent = '你好，' + user.displayName + '老师';
        }
        return user;
      })
      .catch(function () { /* 请求失败时保留身份占位，各页面显示各自的加载错误 */ });
  }

  function fill(selector, text) {
    Array.prototype.forEach.call(document.querySelectorAll(selector), function (el) {
      el.textContent = text;
    });
  }

  /* ------------------------------------------------------- 班级目录 */

  /**
   * 班级目录：数据来自 GET /api/classes 与 GET /api/classes/{id}/students。
   *
   * 两个搜索框都做本地过滤：班级数十个、一个班数十人，全量取回再筛比每敲一键发一次请求
   * 更跟手，也省得后端为两个关键词各开一个参数。数据量真上来了再改服务端分页。
   */
  function addClearFilter(container, input, reset) {
    var button = document.createElement('button');
    button.type = 'button';
    button.className = 'btn btn-soft';
    button.textContent = '清空筛选';
    button.onclick = function () {
      if (reset) reset();
      input.value = '';
      input.dispatchEvent(new Event('input'));
      input.focus();
    };
    container.appendChild(button);
  }

  function renderClasses() {
    var list = $('#classList');
    var table = $('#studentRows');
    var title = $('#classTitle');
    var sub = $('#classSub');
    var footTotal = $('#studentTotal');
    var countEl = $('#classCount');
    var classSearch = $('#classSearch');
    var studentSearch = $('#studentSearch');
    if (!list || !table) return;

    var classes = [];
    var students = [];
    var currentId = null;
    var classKeyword = '';
    var studentKeyword = '';

    function hintRow(text) {
      return '<tr><td colspan="4" style="padding:34px 8px;text-align:center;color:var(--muted)">' +
        esc(text) + '</td></tr>';
    }

    function hintList(text) {
      return '<div style="padding:22px 8px;text-align:center;color:var(--muted);font-size:12px">' +
        esc(text) + '</div>';
    }

    function current() {
      return classes.filter(function (c) { return c.id === currentId; })[0] || null;
    }

    var params = new URLSearchParams(location.search);
    var coursePicker = $('#directoryCourse');
    var workspace = $('#enterWorkspace');
    var course = null;
    var rosterRequest = 0;

    function paintClasses() {
      var shown = classes.filter(function (c) {
        return !classKeyword || c.name.toLowerCase().indexOf(classKeyword) >= 0;
      });

      if (!classes.length) {
        list.innerHTML = hintList(course ? '本课程还没有教学班' : '还没有班级，请先新建班级');
      } else if (!shown.length) {
        list.innerHTML = hintList('没有匹配「' + classKeyword + '」的班级');
        addClearFilter(list, classSearch);
      } else {
        list.innerHTML = filled(shown, function (c) {
          var active = c.id === currentId;
          var actions = course ? '' :
            '<span class="ci-actions">' +
              '<button type="button" class="ci-act" data-edit-class="' + c.id + '" title="修正班级名称" aria-label="修改' + esc(c.name) + '名称">' + ICON.pencil + '</button>' +
              '<button type="button" class="ci-act" data-del-class="' + c.id + '" title="删除班级" aria-label="删除' + esc(c.name) + '">' + ICON.trash + '</button>' +
            '</span>';
          return '<div class="class-item' + (active ? ' is-active' : '') + '" data-id="' + c.id + '">' +
            '<button type="button" class="ci-select" aria-pressed="' + active + '">' +
            '<span class="ci-ico">' + ICON.folder + '</span>' +
            '<span class="ci-name">' + esc(c.name) + '</span>' +
            '<span class="ci-count">' + c.studentCount + ' 人</span></button>' + actions + '</div>';
        });
      }
      countEl.textContent = '共 ' + classes.length + ' 个';
      classSearch.hidden = !!course && classes.length <= 5;
      var selected = list.querySelector('.is-active');
      if (selected && document.activeElement !== classSearch) {
        var box = selected.getBoundingClientRect(), bounds = list.getBoundingClientRect();
        if (box.right > bounds.right || box.left < bounds.left) list.scrollLeft += box.left - bounds.left;
        if (box.bottom > bounds.bottom || box.top < bounds.top) list.scrollTop += box.top - bounds.top;
      }
    }

    var pagerHost = $('.pager');
    var studentPager = createPager(pagerHost, paintStudents);
    function paintStudents() {
      var c = current();
      var shown = students.filter(function (s) {
        var no = (s.studentNo || '').toLowerCase();
        var name = (s.displayName || '').toLowerCase();
        return !studentKeyword || no.indexOf(studentKeyword) >= 0 || name.indexOf(studentKeyword) >= 0;
      });
      var pageRows = studentPager.slice(shown);
      pagerHost.hidden = !pagerHost.querySelector('button:not(:disabled)');
      if (!c) {
        table.innerHTML = hintRow(course ? '请在课程工作台添加成员' : '选择一个班级后显示该班学生');
      } else if (!students.length) {
        table.innerHTML = hintRow(course ? '本班暂无课程成员' : '本班还没有学生，点击「添加学生」录入第一名学生');
      } else if (!shown.length) {
        table.innerHTML = hintRow('没有匹配「' + studentKeyword + '」的学生');
        addClearFilter(table.querySelector('td'), studentSearch);
      } else {
        table.innerHTML = filled(pageRows, function (s) {
          var action = course
            ? '<button type="button" data-grade-student="' + s.studentId + '">查看成绩 ›</button>'
            : '<a href="#" data-view-student="' + s.accountId + '">资料</a>' +
              '<a href="#" data-edit-student="' + s.accountId + '">修改</a>' +
              '<a class="link-danger" href="#" data-del-student="' + s.accountId + '">删除</a>';
          return '<tr><td>' + esc(s.studentNo) + '</td><td>' + esc(s.displayName) +
            '</td><td>' + esc(course ? c.name : s.className) + '</td><td>' + action + '</td></tr>';
        });
      }
      footTotal.textContent = '共 ' + shown.length + ' 人';
    }

    function showGrade(student) {
      var group = current().sheet;
      var score = fmtScore(student.score);
      var exam = student.examSource ? '<p>教务核定　' +
        esc(ExamAssessments.display(student.examScore, student.examSource)) + '</p>' : '';
      showModal({
        title: student.displayName + ' · ' + student.studentNo,
        sub: course.name + ' · ' + group.className,
        body: '<div class="directory-score">总评<strong>' + esc(score || '未录入') + '</strong>' +
          exam + '<p>成绩单状态　' + esc(sheetLabel(group)) + '</p></div>',
        buttons: [{ text: '关闭' }, { text: '进入本班工作台', primary: true,
          onClick: function () { location.assign(workspace.href); } }]
      });
    }

    function loadStudents() {
      var request = ++rosterRequest;
      var c = current();
      studentPager.reset();
      students = [];
      title.textContent = c ? c.name : '学生名单';
      sub.textContent = c ? c.studentCount + (course ? ' 名成员' : ' 名学生') : '';
      studentSearch.disabled = !c;
      $('#btnAddStudent').disabled = !c;
      if (course) {
        workspace.href = 'workspace.html?course=' + course.id + (c ? '&group=' + c.id : '');
        workspace.textContent = c ? '进入本班工作台' : '进入课程工作台';
        if (c) {
          history.replaceState(null, '', 'classes.html?course=' + course.id + '&group=' + c.id);
          students = c.sheet.rows || [];
        }
        paintStudents();
        return;
      }
      if (!c) {
        paintStudents();
        return;
      }
      studentSearch.disabled = true;
      pagerHost.hidden = true;
      footTotal.textContent = '';
      table.innerHTML = hintRow('正在加载学生…');
      API.get('classes/' + c.id + '/students').then(function (rows) {
        if (request !== rosterRequest) return;
        students = rows || [];
        studentSearch.disabled = false;
        paintStudents();
      }).catch(function (err) {
        if (request !== rosterRequest) return;
        table.innerHTML = hintRow('学生名单加载失败：' + err.message);
      });
    }

    /*
       新建 / 修正班级名称（S04 / S05）。

       原型没有单独画这两个弹窗，只有 S03 目录里那两个图标。因此沿用 S12 建课弹窗的骨架：
       单个字段、错误落在框下、底部取消 + 主按钮。为没有原型的动作另造一套视觉，
       会让同一个人在两页看到两种表单，反而更乱。
    */
    var classDraft = { name: '' };

    function openClassForm(mode, draft, error, classId) {
      classDraft = draft;
      var isEdit = mode === 'edit';

      showModal({
        title: isEdit ? '修正班级名称' : '新建班级',
        cls: 'modal-course',
        body:
          '<div class="nc-form">' +
            formRow('clName', '班级名称', draft.name, '例如 软工2501班',
              ' maxlength="50"', error ? error.text : '') +
            // 手动断行：519 宽的弹窗内这行字会折出孤零零几个字在第二行，
            // 断在这里两句长度接近，读起来是两句话而不是一句被截断
            '<p class="nc-hint">名称在共享目录内唯一，其他教师刷新后同样可见；<br>' +
              '改名不影响学生归属、课程分组与已有成绩。</p>' +
          '</div>',
        buttons: [
          { text: '取消' },
          {
            text: isEdit ? '保存' : '创建', primary: true,
            onClick: function () { submitClass(mode, draft, classId); }
          }
        ]
      });

      bindDraft(['clName'], draft, ['name']);

      var first = document.getElementById('clName');
      if (first) first.focus();
    }

    function submitClass(mode, draft, classId) {
      var name = String(draft.name || '').trim();
      var isEdit = mode === 'edit';

      // 与服务端同一套规则；服务端仍会再判一次，前端校验只是让反馈快一步
      if (!name) {
        return openClassForm(mode, draft, { text: '请填写班级名称' }, classId);
      }
      if (name.length > 50) {
        return openClassForm(mode, draft, { text: '班级名称不能超过 50 个字符' }, classId);
      }

      var sent = isEdit
        ? API.put('classes/' + classId, { name: name })
        : API.post('classes', { name: name });

      sent.then(function (saved) {
        toast(isEdit ? '已改名为「' + saved.name + '」' : '已新建班级「' + saved.name + '」');
        // 新建后选中项直接切到新班，否则教师还得在列表里自己找一次
        reload(isEdit ? classId : saved.id);
      }).catch(function (err) {
        if (err.code === 'UNAUTHORIZED' || err.code === 'PWD_CHANGE_REQUIRED') return;
        // 名称冲突要写在名称那一格，不能只弹一句笼统的失败
        if (err.code === 'CLASS_NAME_TAKEN') {
          return openClassForm(mode, draft, { text: err.message }, classId);
        }
        toast(err.message, 'error');
        reload();
      });
    }

    /*
       删除班级（S06）：班里有学生时前端就能判定，先把话说清楚；
       被课程分组或成绩单引用只有服务端知道，因此 0 人也还要再问一次服务端。
    */
    function askDeleteClass(c) {
      if (c.studentCount > 0) {
        showModal({
          title: '暂不能删除',
          sub: c.name + ' · 当前 ' + c.studentCount + ' 名学生',
          body: '<div class="m-box m-warn">该班级还有 ' + c.studentCount +
            ' 名学生。请先把学生转到其他班级，或逐个删除后再删班级（S06）。</div>',
          buttons: [{ text: '知道了', primary: true }]
        });
        return;
      }

      showModal({
        title: '删除班级确认',
        sub: c.name + ' · 当前 0 名学生',
        wide: true,
        body:
          '<div class="m-box m-warn">删除后该班级从共享目录消失，所有教师都看不到，不可恢复。</div>' +
          '<div class="m-box m-info">删除班级不涉及学生档案与成绩：它只清理一个当前归属选项。' +
            '若该班级仍被课程分组或成绩单引用，服务端会拒绝并说明原因。</div>' +
          '<p class="m-foot">这是不可逆操作，请确认班级名称无误。</p>',
        buttons: [
          { text: '取消' },
          { text: '确认删除', primary: true, danger: true, onClick: function () { sendDeleteClass(c); } }
        ]
      });
    }

    function sendDeleteClass(c) {
      API.del('classes/' + c.id).then(function () {
        toast('已删除班级「' + c.name + '」');
        // 删掉的正是当前选中项时，reload 会自己退到第一个班，这里不用先改 currentId
        reload();
      }).catch(function (err) {
        if (err.code === 'UNAUTHORIZED' || err.code === 'PWD_CHANGE_REQUIRED') return;
        if (err.code === 'CLASS_IN_USE') {
          showModal({
            title: '暂不能删除',
            sub: c.name,
            body: '<div class="m-box m-warn">' + esc(err.message) + '</div>',
            buttons: [{ text: '知道了', primary: true }]
          });
          return;
        }
        toast(err.message, 'error');
        reload();
      });
    }

    /*
       添加学生（S07）：账号与档案由服务端一笔事务建好后，把"最终登录名 + 初始口令"
       回给教师。初始口令只在这一次拿得到，页面必须当场展示，不能只弹一句"添加成功"。
    */
    var stuDraft = { studentNo: '', name: '' };

    function reload(afterId) {
      return API.get('classes').then(function (rows) {
        classes = rows || [];
        if (afterId !== undefined && classes.some(function (c) { return c.id === afterId; })) {
          if (currentId !== afterId) studentKeyword = studentSearch.value = '';
          classKeyword = classSearch.value = '';
          currentId = afterId;
        }
        // 删班或建班之后，原来的选中项可能已经不在了：不能继续指着旧 id 查学生，
        // 否则会拿到 404，看着像名单加载失败
        if (!classes.some(function (c) { return c.id === currentId; })) {
          currentId = classes.length ? classes[0].id : null;
          studentKeyword = '';
          if (studentSearch) studentSearch.value = '';
        }
        paintClasses();
        loadStudents();
      }).catch(function (err) {
        if (countEl) countEl.textContent = '— 个';
        toast('名单刷新失败：' + err.message);
      });
    }

    function openAddStudent(draft, error) {
      stuDraft = draft;

      showModal({
        title: '添加学生',
        cls: 'modal-course',
        body:
          '<div class="nc-form">' +
            formRow('stNo', '学号', draft.studentNo, '例如 2026010108',
              ' maxlength="20" spellcheck="false"',
              error && error.field === 'studentNo' ? error.text : '') +
            formRow('stName', '姓名', draft.name, '请输入姓名', ' maxlength="50"',
              error && error.field === 'name' ? error.text : '') +
            '<p class="nc-hint">登录名默认取学号，被占用时系统会追加后缀并在此告知；' +
              '初始口令由系统生成，只在创建后显示一次。</p>' +
          '</div>',
        buttons: [
          { text: '取消' },
          { text: '添加', primary: true, onClick: submitAddStudent }
        ]
      });

      bindDraft(['stNo', 'stName'], draft, ['studentNo', 'name']);

      var first = document.getElementById('stNo');
      if (first) first.focus();
    }

    function submitAddStudent() {
      var draft = {
        studentNo: String(stuDraft.studentNo || '').trim(),
        name: String(stuDraft.name || '').trim()
      };

      // 与后端同一套规则，先说清楚再发请求；服务端仍会再判一次，前端校验不算数
      if (!draft.studentNo) {
        return openAddStudent(draft, { field: 'studentNo', text: '请填写学号' });
      }
      if (draft.studentNo.length > 20) {
        return openAddStudent(draft, { field: 'studentNo', text: '学号不能超过 20 个字符' });
      }
      if (/\s/.test(draft.studentNo)) {
        return openAddStudent(draft, { field: 'studentNo', text: '学号中不能包含空格' });
      }
      if (!draft.name) {
        return openAddStudent(draft, { field: 'name', text: '请填写姓名' });
      }
      if (draft.name.length > 50) {
        return openAddStudent(draft, { field: 'name', text: '姓名不能超过 50 个字符' });
      }

      if (currentId === null) {
        toast('请先在左侧选择一个班级');
        return;
      }

      var classId = currentId;
      API.post('classes/' + classId + '/students', draft).then(function (created) {
        openStudentResult(created);
        // 名单与左侧人数都要变，重新取一次；失败了不影响已成的事实，只是列表旧一会儿
        reload(classId);
      }).catch(function (err) {
        if (err.code === 'UNAUTHORIZED' || err.code === 'PWD_CHANGE_REQUIRED') return;
        if (err.code === 'STUDENT_NO_TAKEN') {
          return openAddStudent(draft, { field: 'studentNo', text: err.message });
        }
        // 剩下的多是班级已不存在之类的整体性失败，落在某一格上会误导
        toast(err.message, 'error');
        reload();
      });
    }

    function openStudentResult(created) {
      showModal({
        title: '添加学生成功',
        sub: '登录信息仅本次显示，请提醒学生妥善保存',
        icon: ICON.check,
        cls: 'modal-student',
        body:
          '<div class="stu-cred">' +
            '<p class="cred-label">登录名</p>' +
            '<p class="cred-value">' + esc(created.loginName) + '</p>' +
            '<div class="cred-line"></div>' +
            '<p class="cred-label">初始口令</p>' +
            '<p class="cred-value">' + esc(created.initialPassword) + '</p>' +
          '</div>',
        buttons: [{ text: '完成', primary: true }]
      });
    }

    /*
       修正学生资料（S09）。

       原型 S03 学生行画的入口叫「转班」，但 S09 允许改的是学号、姓名、当前班级三样。
       按您的决定，入口文字改成「修改」，点开是三格表单——文字要说得清它能做什么，
       否则教师想改姓名时根本找不到地方。

       登录名不在可改之列（BR03）：弹窗里把它写成一句说明，而不是一个灰掉的输入框，
       免得看起来像"只是暂时不能改"。
    */
    function showStudentDetails(id) {
      API.get('students/'+id).then(function(student){
        if (student.classId !== currentId) {
          classKeyword = classSearch.value = '';
          selectClass(student.classId);
        }
        var fields=[['姓名',student.displayName],['性别',student.gender],['学号',student.studentNo],['当前班级',student.className],['登录账号',student.loginName],['联系电话',student.phone],['电子邮箱',student.email],['联系方式更新时间',student.contactUpdatedAt]];
        showModal({title:'学生资料',wide:true,cls:'student-profile-dialog',body:'<dl class="student-detail-grid">'+fields.map(function(row){return '<div><dt>'+esc(row[0])+'</dt><dd>'+esc(row[1]||'未填写')+'</dd></div>';}).join('')+'</dl>',buttons:[{text:'关闭'},{text:'修改档案',primary:true,onClick:function(){openEditStudent(student,{studentNo:student.studentNo,name:student.displayName,classId:student.classId,gender:student.gender||''},null);}}]});
      }).catch(function(err){showModal({title:'学生资料读取失败',body:'<p class="message-text">'+esc(err.message)+'</p>',buttons:[{text:'关闭'},{text:'重试',primary:true,onClick:function(){showStudentDetails(id);}}]});});
    }
    var stuEditDraft = { studentNo: '', name: '', classId: null, gender:'' };

    function openEditStudent(s, draft, error) {
      stuEditDraft = draft;

      var options = filled(classes, function (c) {
        return '<option value="' + c.id + '"' +
          (Number(draft.classId) === c.id ? ' selected' : '') + '>' +
          esc(c.name) + '</option>';
      });

      showModal({
        title: '修正学生资料',
        cls: 'modal-course stu-form',
        body:
          '<div class="nc-form">' +
            formRow('seNo', '学号', draft.studentNo, '例如 2026010108',
              ' maxlength="20" spellcheck="false"',
              error && error.field === 'studentNo' ? error.text : '') +
            formRow('seName', '姓名', draft.name, '请输入姓名', ' maxlength="50"',
              error && error.field === 'name' ? error.text : '') +
            '<div class="field' + (error && error.field === 'classId' ? ' is-err' : '') + '">' +
              '<label for="seClass">当前班级</label>' +
              '<select class="input" id="seClass">' + options + '</select>' +
              (error && error.field === 'classId'
                ? '<p class="field-err">' + esc(error.text) + '</p>' : '') +
            '</div>' +
            '<div class="field"><label for="seGender">性别</label><select class="input" id="seGender">'+['','男','女'].map(function(g){return '<option value="'+g+'"'+(g===(draft.gender||'')?' selected':'')+'>'+esc(g||'未填写')+'</option>';}).join('')+'</select></div>' +
            '<p class="nc-hint">登录名创建后不再改变，改学号后学生仍用「' +
              esc(s.loginName || s.studentNo) + '」登录；<br>' +
              '转班只改当前归属，已加入课程的分组与既有成绩不变（BR05）。</p>' +
          '</div>',
        buttons: [
          { text: '取消' },
          {
            text: '保存', primary: true,
            onClick: function () { submitEditStudent(s, draft); }
          }
        ]
      });

      bindDraft(['seNo', 'seName'], draft, ['studentNo', 'name']);
      $('#seGender').addEventListener('change',function(){draft.gender=this.value;});

      // 下拉框不触发 input 事件，单独听 change；否则班级那一格永远是打开时的值
      var select = document.getElementById('seClass');
      if (select) {
        draft.classId = Number(select.value);
        select.addEventListener('change', function () {
          draft.classId = Number(select.value);
        });
      }

      var first = document.getElementById('seNo');
      if (first) first.focus();
    }

    function submitEditStudent(s, draft) {
      var data = {
        gender: draft.gender || '',
        studentNo: String(draft.studentNo || '').trim(),
        name: String(draft.name || '').trim(),
        classId: draft.classId === null || draft.classId === undefined
          ? null : Number(draft.classId)
      };

      // 与服务端同一套规则，先说清楚再发请求
      if (!data.studentNo) {
        return openEditStudent(s, draft, { field: 'studentNo', text: '请填写学号' });
      }
      if (data.studentNo.length > 20) {
        return openEditStudent(s, draft, { field: 'studentNo', text: '学号不能超过 20 个字符' });
      }
      if (/\s/.test(data.studentNo)) {
        return openEditStudent(s, draft, { field: 'studentNo', text: '学号中不能包含空格' });
      }
      if (!data.name) {
        return openEditStudent(s, draft, { field: 'name', text: '请填写姓名' });
      }
      if (data.name.length > 50) {
        return openEditStudent(s, draft, { field: 'name', text: '姓名不能超过 50 个字符' });
      }
      if (!data.classId) {
        return openEditStudent(s, draft, { field: 'classId', text: '请选择当前班级' });
      }

      API.put('students/' + s.accountId, data).then(function (saved) {
        toast(saved.previousClassName && saved.className !== saved.previousClassName
          ? '已更新「' + saved.displayName + '」并转入 ' + saved.className
          : '已更新「' + saved.displayName + '」的资料');
        // 转班后这个人已不在当前班的名单里，跟随到新班，否则表格里他突然消失，看着像被删了
        reload(saved.classId);
      }).catch(function (err) {
        if (err.code === 'UNAUTHORIZED' || err.code === 'PWD_CHANGE_REQUIRED') return;
        if (err.code === 'STUDENT_NO_TAKEN') {
          return openEditStudent(s, draft, { field: 'studentNo', text: err.message });
        }
        if (err.code === 'CLASS_NOT_FOUND' || err.code === 'CLASS_REQUIRED') {
          return openEditStudent(s, draft, { field: 'classId', text: err.message });
        }
        toast(err.message, 'error');
        reload(currentId);
      });
    }

    /*
       删除学生（S10）：本页能判断的只有"这个人在哪个班"，判断不了课程与成绩关联，
       所以不做前置拦截，直接问一次服务端；被拒时把它给的具体原因原样展示。
    */
    function askDeleteStudent(s) {
      showModal({
        title: '删除学生确认',
        sub: s.displayName + ' · ' + s.studentNo + ' · ' + s.className,
        wide: true,
        body:
          '<div class="m-box m-warn">删除后该学生从目录消失，账号同时失效，不能再登录，且不可恢复。</div>' +
          '<div class="m-box m-info">只有未加入任何课程、也没有成绩记录的学生可以删除；' +
            '若仍在课程中或留有成绩，服务端会拒绝并说明是哪一类、多少条（S10）。</div>' +
          '<p class="m-foot">这是不可逆操作，请确认学号与姓名无误。</p>',
        buttons: [
          { text: '取消' },
          { text: '确认删除', primary: true, danger: true, onClick: function () { sendDeleteStudent(s); } }
        ]
      });
    }

    function sendDeleteStudent(s) {
      API.del('students/' + s.accountId).then(function () {
        toast('已删除学生 ' + s.displayName + '（' + s.studentNo + '）');
        reload(currentId);
      }).catch(function (err) {
        if (err.code === 'UNAUTHORIZED' || err.code === 'PWD_CHANGE_REQUIRED') return;
        if (err.code === 'STUDENT_IN_USE') {
          showModal({
            title: '暂不能删除',
            sub: s.displayName + ' · ' + s.studentNo,
            body: '<div class="m-box m-warn">' + esc(err.message) + '</div>',
            buttons: [{ text: '知道了', primary: true }]
          });
          return;
        }
        toast(err.message, 'error');
        reload(currentId);
      });
    }

    function findStudent(accountId) {
      return students.filter(function (s) { return s.accountId === accountId; })[0] || null;
    }

    function selectClass(id) {
      if (id === currentId) return;
      currentId = id;              // 先改选中态再发请求，点击反馈才不会滞后
      studentKeyword = '';         // 换班后旧的搜索词会把新班的人全过滤掉，看起来像加载失败
      if (studentSearch) studentSearch.value = '';
      paintClasses();
      loadStudents();
    }

    function findClass(id) {
      return classes.filter(function (c) { return c.id === id; })[0] || null;
    }

    list.addEventListener('click', function (e) {
      // 图标在条目内部，点它不能顺带切换选中班级：改名与删除的目标由图标自己带，
      // 与当前选中哪个班无关
      var edit = e.target.closest('[data-edit-class]');
      if (edit) {
        e.preventDefault();
        var target = findClass(Number(edit.dataset.editClass));
        if (target) openClassForm('edit', { name: target.name }, null, target.id);
        return;
      }

      var del = e.target.closest('[data-del-class]');
      if (del) {
        e.preventDefault();
        var doomed = findClass(Number(del.dataset.delClass));
        if (doomed) askDeleteClass(doomed);
        return;
      }

      var item = e.target.closest('.class-item');
      if (item) {
        selectClass(Number(item.dataset.id));
        list.querySelector('.is-active .ci-select').focus({ preventScroll: true });
      }
    });

    // 表格重绘后继续通过委托处理成绩查看和档案操作。
    table.addEventListener('click', function (e) {
      var grade = e.target.closest('[data-grade-student]');
      if (grade && course) {
        var row = students.find(function (s) { return s.studentId === Number(grade.dataset.gradeStudent); });
        if (row) showGrade(row);
        return;
      }
      var view=e.target.closest('[data-view-student]');if(view){e.preventDefault();showStudentDetails(Number(view.dataset.viewStudent));return;}
      var edit = e.target.closest('[data-edit-student]');
      if (edit) {
        e.preventDefault();
        var target = findStudent(Number(edit.dataset.editStudent));
        if (target) {
          openEditStudent(target, {
            studentNo: target.studentNo,
            name: target.displayName,
            classId: target.classId,gender:target.gender||''
          }, null);
        }
        return;
      }

      var del = e.target.closest('[data-del-student]');
      if (del) {
        e.preventDefault();
        var doomed = findStudent(Number(del.dataset.delStudent));
        if (doomed) askDeleteStudent(doomed);
      }
    });

    var newClassBtn = $('#btnNewClass');
    if (newClassBtn) {
      newClassBtn.addEventListener('click', function () {
        openClassForm('create', { name: '' }, null);
      });
    }

    var addBtn = $('#btnAddStudent');
    if (addBtn) {
      addBtn.addEventListener('click', function () {
        if (currentId === null) {
          toast(classes.length === 0 ? '还没有班级，请先新建班级' : '请先在左侧选择一个班级');
          return;
        }
        openAddStudent({ studentNo: '', name: '' }, null);
      });
    }

    if (classSearch) {
      classSearch.addEventListener('input', function () {
        classKeyword = this.value.trim().toLowerCase();
        paintClasses();
      });
    }

    if (studentSearch) {
      studentSearch.addEventListener('input', function () {
        studentKeyword = this.value.trim().toLowerCase();
        studentPager.reset();
        paintStudents();
      });
    }

    function setMode(managing) {
      $('.directory-classes').classList.toggle('is-managing', managing);
      $('.directory-roster').classList.toggle('is-managing', managing);
      $('#directoryLabel').textContent = managing ? '行政班档案' : '教学班';
      $('#classColumn').textContent = managing ? '当前班级' : '加入时班级';
      $('#directoryHint').textContent = managing ? '按学生当前班级管理' : '按加入课程时的班级查看';
      $('#recordsLink').hidden = workspace.hidden = managing;
      $('#recordsHint').hidden = newClassBtn.hidden = addBtn.hidden = !managing;
    }

    function loadRecords() {
      coursePicker.value = '';
      setMode(true);
      return API.get('classes').then(function (rows) {
        classes = rows || [];
        currentId = classes.length ? classes[0].id : null;
        paintClasses();
        loadStudents();
        var requested = params.get('studentId');
        if (requested && /^[1-9][0-9]*$/.test(requested)) showStudentDetails(requested);
      }).catch(function (err) {
        list.innerHTML = hintList('班级加载失败：' + err.message);
        table.innerHTML = hintRow('数据加载失败，请刷新页面重试');
      });
    }

    function loadCourse(id) {
      coursePicker.value = String(id);
      coursePicker.title = coursePicker.selectedOptions[0].text;
      $('#recordsLink').hidden = false;
      return API.get('courses/' + id).then(function (data) {
        course = data;
        // 成绩归属以课程分组为准，学生转班后也不能改用当前档案的班级。
        classes = (course.sheets || []).map(function (sheet) {
          return { id: sheet.classId, name: sheet.className, studentCount: (sheet.rows || []).length, sheet: sheet };
        });
        var selected = findClass(Number(params.get('group'))) || classes[0];
        currentId = selected ? selected.id : null;
        setMode(false);
        paintClasses();
        loadStudents();
      }).catch(function (err) {
        $('#directoryHint').textContent = '课程读取失败';
        list.innerHTML = hintList('暂无可用分组');
        table.innerHTML = hintRow(err.message + '，请刷新重试或切换课程');
      });
    }

    coursePicker.addEventListener('change', function () {
      location.assign(this.value ? 'classes.html?course=' + this.value : 'classes.html?view=records');
    });
    list.innerHTML = hintList('正在加载班级…');
    var managing = params.get('view') === 'records' || params.has('studentId');
    if (managing) loadRecords();
    API.get('courses').then(function (rows) {
      var courses = rows || [];
      var labels = courses.map(function (item) {
        return item.name + ' · ' + AcademicTerm.label(item.termCode);
      });
      var duplicates = new Set(labels.filter(function (label, i) { return labels.indexOf(label) !== i; }));
      courses.forEach(function (item, i) {
        var label = labels[i];
        if (duplicates.has(label)) label = item.code + ' · ' + label;
        coursePicker.add(new Option(label, item.id));
      });
      coursePicker.disabled = !courses.length;
      if (managing) return;
      if (!courses.length) return loadRecords();
      var preferred = params.get('course');
      if (!preferred) {
        try { preferred = localStorage.getItem('gk:last-course:' + courses[0].teacherId); } catch (e) {}
      }
      var match = courses.find(function (item) { return String(item.id) === preferred; });
      if (!match && params.has('course')) {
        toast('该课程不在你的课程列表中，已打开班级档案');
        return loadRecords();
      }
      return loadCourse((match || courses[0]).id);
    }, function () {
      toast('课程列表读取失败，仍可管理班级档案');
      if (!managing) loadRecords();
    });
  }

  /* ------------------------------------------------------- 我的课程 */

  var subjects = [
    [/数据结构/, 'layers', '<svg viewBox="0 0 24 24"><path d="M9 3h6v5H9zM3 16h6v5H3zM15 16h6v5h-6zM12 8v4M6 16v-4h12v4"/></svg>'],
    [/操作系统/, 'network', '<svg viewBox="0 0 24 24"><rect x="2" y="3" width="20" height="14" rx="2"/><path d="M12 17v4m-5 0h10"/></svg>'],
    [/数据库|SQL|\bDB\b/i, 'db', ICON.db],
    [/软件工程|系统架构|\bSE\b/i, 'layers', '<svg viewBox="0 0 24 24"><path d="m2 8 10-5 10 5-10 5zM2 12l10 5 10-5M2 16l10 5 10-5"/></svg>'],
    [/网络|通信|物联网|network/i, 'network', '<svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><ellipse cx="12" cy="12" rx="4" ry="9"/><path d="M3 12h18"/></svg>'],
    [/统计|分析|数学|大数据|概率/i, 'stats', ICON.bars],
    [/程序|开发|算法|编程|语言|数据结构|java|web|python|C\+\+/i, 'code', '<svg viewBox="0 0 24 24"><path d="m7 6-5 6 5 6m10-12 5 6-5 6M14 3l-4 18"/></svg>']
  ];

  function subjectIcon(course) {
    var match = subjects.find(function (item) { return item[0].test(course.name + ' ' + course.code); });
    return '<span aria-hidden="true" class="subject-icon subject-' + (match ? match[1] : 'book') + '">' +
      (match ? match[2] : ICON.book) + '</span>';
  }

  function renderMyCourses(session) {
    var rows = $('#courseRows');
    if (!rows) return;

    var catalog = $('.catalog');
    var message = $('#catalogMessage');
    var total = $('#courseTotal');
    var search = $('#courseSearch');
    var termFilter = $('#courseTermFilter');
    var pager = $('.pager');
    var courses = [];
    var keyword = '';
    var coursePager = createPager(pager, paint);
    var viewKey = null;
    var chosenView = null;

    function setView(mode) {
      catalog.dataset.mode = mode;
      document.querySelectorAll('.catalog-switch button').forEach(function (button) {
        button.setAttribute('aria-pressed', String(button.dataset.view === mode));
      });
    }

    function rememberView() {
      if (!viewKey) return;
      try { localStorage.setItem(viewKey, chosenView); } catch (e) { /* 禁用存储时仍可切换 */ }
    }

    // 复用外壳的会话请求，教师还没有课程时也能保存偏好。
    session.then(function (user) {
      if (!user || user.role !== 'TEACHER' || !user.accountId) return;
      viewKey = 'gk:course-view:' + user.accountId;
      if (chosenView) return rememberView();
      try {
        if (localStorage.getItem(viewKey) === 'list') setView('list');
      } catch (e) { /* 首次访问或无法读取偏好时使用卡片 */ }
    });
    $('.catalog-switch').addEventListener('click', function (event) {
      var button = event.target.closest('button');
      if (!button) return;
      chosenView = button.dataset.view;
      setView(chosenView);
      rememberView();
    });

    function courseRow(c) {
      var groups = c.sheets || [];
      var count = Number(c.memberCount);
      var entered = groups.reduce(function (sum, group) { return sum + Number(group.enteredCount || 0); }, 0);
      var done = count > 0 && entered === count;
      var percent = done ? 100 : count ? Math.min(99, Math.round(entered * 100 / count)) : 0;
      var url = 'workspace.html?course=' + c.id;
      function groupLink(group) {
        var label = sheetLabel(group);
        var state = group.status === 'confirmed' ? 'confirmed' : !group.sheetId ? 'empty' :
          group.confirmedAt ? 'correcting' : !group.enteredCount ? 'missing' : 'draft';
        return `<a class="course-group" href="${url}&amp;group=${group.classId}">
          <b>${esc(group.className || '未记录班级')}</b>
          <span>${group.enteredCount} / ${group.memberCount}</span>
          <span class="course-state is-${state}">${label}</span>
          <span aria-hidden="true">${ICON.chevron}</span>
        </a>`;
      }
      var links = filled(groups.slice(0, 3), groupLink);
      if (groups.length > 3) {
        links += '<details><summary>更多教学班（' + (groups.length - 3) + '）</summary>' +
          filled(groups.slice(3), groupLink) + '</details>';
      }
      return `<tr>
        <th scope="row"><div class="subject-title">${subjectIcon(c)}
          <div><strong>${esc(c.name)}</strong><small>${esc(c.code)}</small></div>
        </div></th>
        <td class="course-term">${AcademicTerm.label(c.termCode)}</td>
        <td class="course-size">${count} 人</td>
        <td class="course-progress${done ? ' is-complete' : ''}">
          <div><span>已录入</span><strong>${entered} / ${count}</strong><b>${percent}%</b></div>
          <progress value="${entered}" max="${count || 1}" aria-label="录分进度"></progress>
        </td>
        <td class="course-groups">${links || '<span>暂无教学班，可在工作台添加成员</span>'}</td>
        <td class="course-controls">
          <a class="btn btn-soft" href="${url}">进入工作台</a>
          <button type="button" data-renew-course="${c.id}" title="在其他学期续开此课程">续开</button>
          <button type="button" data-edit-course="${c.id}">编辑</button>
          <button type="button" data-del-course="${c.id}">删除</button>
        </td>
      </tr>`;
    }

    function paint() {
      var shown = courses.filter(function (c) {
        return AcademicTerm.includes(c, termFilter.value) &&
          (!keyword || (c.code + ' ' + c.name).toLowerCase().includes(keyword));
      });
      var groupCount = shown.reduce(function (n, c) { return n + (c.sheets || []).length; }, 0);
      var members = shown.reduce(function (n, c) { return n + Number(c.memberCount); }, 0);
      $('#courseSub').textContent = '共 ' + shown.length + ' 门课程 · ' + groupCount + ' 个教学班 · ' + members + ' 人次';
      rows.innerHTML = filled(coursePager.slice(shown), courseRow);
      pager.hidden = !pager.querySelector('button:enabled');
      catalog.hidden = !shown.length;
      message.hidden = !!shown.length;
      if (!shown.length) {
        message.textContent = courses.length ? '没有符合条件的课程，请调整学期或搜索词。' :
          '还没有课程，点击「新建课程」创建第一门课。';
        if (courses.length) addClearFilter(message, search, function () { termFilter.value = 'all'; });
      }
      total.textContent = (shown.length === courses.length ? '共 ' : '显示 ' + shown.length + ' / ') +
        courses.length + ' 门课程';
    }

    search.addEventListener('input', function () {
      keyword = this.value.trim().toLowerCase();
      coursePager.reset();
      paint();
    });
    termFilter.addEventListener('change', function () {
      coursePager.reset();
      paint();
    });

    var catalogTicket = 0;
    function load(preferredTerm) {
      var ticket = ++catalogTicket;
      message.hidden = false;
      message.textContent = '正在加载课程…';
      message.dataset.state = 'loading';
      message.setAttribute('aria-busy', 'true');
      search.disabled = termFilter.disabled = btnSettings.disabled = true;
      return API.get('courses').then(function (list) {
        if (ticket !== catalogTicket) return;
        message.removeAttribute('aria-busy');
        message.dataset.state = 'empty';
        courses = list || [];
        AcademicTerm.fillFilter(termFilter, courses, preferredTerm);
        paint();
        search.disabled = termFilter.disabled = btnSettings.disabled = false;
      }).catch(function (err) {
        if (ticket !== catalogTicket) return;
        message.removeAttribute('aria-busy');
        message.dataset.state = 'error';
        $('#courseSub').textContent = '';
        pager.hidden = catalog.hidden = true;
        total.textContent = '';
        message.hidden = false;
        message.textContent = '课程加载失败：' + err.message;
        var retry = document.createElement('button');
        retry.className = 'btn btn-ghost';
        retry.textContent = '重试';
        retry.onclick = function () { retry.disabled = true; load(preferredTerm); };
        message.appendChild(retry);
      });
    }

    /* ------------------------------------------- 录分设置（原型 S33） */

    /*
       新课程使用全局默认值。课程设置各自保存。
       默认编辑所选课程；仅显式选择全部课程并再次确认时执行批量更新。
    */
    var draft = null;

    function currentSettings(courseId) {
      var first = courses.find(function (c) { return String(c.id) === String(courseId); }) || courses[0] || {};
      var mixed = false;
      for (var i = 1; i < courses.length; i++) {
        if (fmtScore(courses[i].maxScore) !== fmtScore(first.maxScore) ||
            Number(courses[i].decimalPlaces) !== Number(first.decimalPlaces) ||
            fmtScore(courses[i].passScore) !== fmtScore(first.passScore)) {
          mixed = true;
          break;
        }
      }
      return {
        max: fmtScore(first.maxScore),
        dec: String(first.decimalPlaces),
        pass: fmtScore(first.passScore),
        mixed: mixed,
        courseId: courseId === 'all' ? 'all' : String(first.id)
      };
    }

    function fieldRow(id, label, value, hint) {
      return '<div class="field">' +
        '<label for="' + id + '">' + esc(label) + '</label>' +
        '<input class="input" id="' + id + '" inputmode="decimal" value="' + esc(value) + '">' +
        '<div class="hint">' + esc(hint) + '</div>' +
        '</div>';
    }

    function openSettings(values, notice) {
      draft = values;

      showModal({
        title: '录分设置',
        sub: '批量设置覆盖本人所有学期的课程，不受目录筛选影响',
        body:
          '<div class="set-form">' +
          (notice ? '<div class="m-box m-warn">' + esc(notice) + '</div>' : '') +
          '<div class="field"><label for="setCourse">应用范围</label><select class="input" id="setCourse">' +
            courses.map(function (c) {
              return '<option value="' + c.id + '"' + (String(c.id) === values.courseId ? ' selected' : '') + '>' + esc(AcademicTerm.offeringName(c)) + '</option>';
            }).join('') +
            '<option value="all"' + (values.courseId === 'all' ? ' selected' : '') + '>批量修改全部 ' + courses.length + ' 门课程</option></select></div>' +
          (values.courseId === 'all' && values.mixed
            ? '<div class="m-box m-warn">当前 ' + courses.length +
              ' 门课程的录分口径不一致，保存后将统一为下列取值。</div>'
            : '') +
          fieldRow('setMax', '分数上限', values.max, '分数取值范围 0 到上限，默认上限 100') +
          fieldRow('setDec', '小数位数', values.dec, '最多几位小数，默认 1 位') +
          fieldRow('setPass', '及格线', values.pass, '低于该分数计不及格，默认 60；不能超出分数范围') +
          '<div class="m-box m-info">' +
            (values.courseId === 'all' ? '将修改：' + esc(courses.map(function (c) { return AcademicTerm.offeringName(c); }).join('、')) + '。' : '仅修改所选课程。') +
            '已录入分数保持原值；只有新增或修改的分数按新精度校验。修改记录可在工作台变更历史查看。</div>' +
          '</div>',
        buttons: [
          { text: '取消' },
          { text: '保存设置', primary: true, onClick: submitSettings }
        ]
      });

      /*
        弹窗按钮是"先关再执行"，回调触发时输入框已经从文档里摘掉了，
        读 DOM 只能拿到 null。所以在插入之后立刻绑 input，
        把用户每次改动同步进 draft，提交时读这份副本。
      */
      $('#setCourse').addEventListener('change', function () {
        openSettings(currentSettings(this.value), '');
      });
      ['setMax', 'setDec', 'setPass'].forEach(function (id) {
        var el = document.getElementById(id);
        if (!el) return;
        el.addEventListener('input', function () {
          if (id === 'setMax') draft.max = el.value;
          else if (id === 'setDec') draft.dec = el.value;
          else draft.pass = el.value;
        });
      });
    }

    function submitSettings(batchConfirmed) {
      var maxText = String(draft.max == null ? '' : draft.max).trim();
      var decText = String(draft.dec == null ? '' : draft.dec).trim();
      var passText = String(draft.pass == null ? '' : draft.pass).trim();

      var max = Number(maxText);
      var pass = Number(passText);

      // 本地先过一遍，能当场说清楚就不必跑一趟请求；服务端仍会再校验一次
      if (!maxText || isNaN(max) || max <= 0) {
        return openSettings(draft, '分数上限必须是一个大于 0 的数字');
      }
      if (decText !== '0' && decText !== '1' && decText !== '2') {
        return openSettings(draft, '小数位数只能填 0、1 或 2');
      }
      if (!passText || isNaN(pass) || pass < 0) {
        return openSettings(draft, '及格线必须是一个不小于 0 的数字');
      }
      if (pass > max) {
        return openSettings(draft, '及格线不能高于分数上限');
      }

      if (draft.courseId === 'all' && batchConfirmed !== true) {
        showModal({
          title: '确认批量修改录分设置',
          body: '<div class="m-box m-warn">将修改 ' + courses.length + ' 门课程：' +
            esc(courses.map(function (c) { return AcademicTerm.offeringName(c); }).join('、')) + '</div>',
          buttons: [
            { text: '返回设置', onClick: function () { openSettings(draft, ''); } },
            { text: '确认修改全部课程', primary: true, onClick: function () { submitSettings(true); } }
          ]
        });
        return;
      }
      var settingsPath = draft.courseId === 'all' ? 'courses/settings' : 'courses/' + draft.courseId + '/settings';
      btnSettings.disabled = true;
      API.put(settingsPath, {
        maxScore: maxText,
        decimalPlaces: Number(decText),
        passScore: passText
      }).then(function (res) {
        toast(res.updated > 0
          ? '已更新 ' + res.updated + ' 门课程的录分口径'
          : '录分口径与原来一致，没有改动');
        return load();
      }).catch(function (err) {
        if (err.code === 'UNAUTHORIZED' || err.code === 'PWD_CHANGE_REQUIRED') return;
        // 服务端拒绝（例如上限低于已录最高分）时把输入带回去，不要让教师重填
        btnSettings.disabled = false;
        openSettings(draft, err.message);
      });
    }

    var btnSettings = $('#btnSettings');
    if (btnSettings) {
      btnSettings.addEventListener('click', function () {
        if (!courses.length) {
          toast('还没有课程，没有可设置的录分口径');
          return;
        }
        openSettings(currentSettings(), '');
      });
    }

    /* ------------------------ 建课 / 改名 / 删除（原型 S12、S13、S14） */

    /*
       错误落在出问题的那一格下面，不是顶部一条琥珀提示：
       原型 S12 画的就是代码框红边 + 紧贴其下的红字，
       教师在填第二格时还能看见第一格的冲突原因。

       新建、编辑和续开共用表单及字段校验。
    */
    function openCourseForm(mode, draft, error, courseId) {
      var isEdit = mode === 'edit', isRenew = mode === 'renew';
      var hint = isRenew ? '新学期开课从空白名单和成绩单开始。' :
        isEdit ? '历史课程可补填学期，原有成员和成绩会随课程保留。' :
        '同一课程代码可在不同学期开课。创建后可在工作台添加学生和录入成绩。';

      showModal({
        title: isRenew ? '续开课程' : isEdit ? '编辑课程' : '新建课程',
        sub: isRenew ? '原课程所属学期 · ' + AcademicTerm.label(draft.sourceTerm) : '',
        cls: 'modal-course',
        body:
          '<div class="nc-form">' +
            formRow('ncCode', '课程代码', draft.code, '',
              ' maxlength="20" spellcheck="false"' + (isRenew ? ' readonly' : ''),
              error && error.field === 'code' ? error.text : '') +
            formRow('ncName', '课程名称', draft.name, '请输入课程名称', ' maxlength="100"',
              error && error.field === 'name' ? error.text : '') +
            '<div class="term-fields">' +
              formRow('ncYear', '学年起始年份', draft.year, '例如 2026', ' inputmode="numeric" maxlength="4"',
                error && error.field === 'term' ? error.text : '') +
              '<div class="field"><label for="ncSemester">学期</label><select class="input" id="ncSemester">' +
                '<option value="1"' + (draft.semester === '1' ? ' selected' : '') + '>第一学期</option>' +
                '<option value="2"' + (draft.semester === '2' ? ' selected' : '') + '>第二学期</option>' +
              '</select></div>' +
            '</div>' +
            '<p class="nc-hint">' + esc(hint) + '</p>' +
          '</div>',
        buttons: [
          { text: '取消' },
          {
            text: isRenew ? '确认续开' : isEdit ? '保存' : '创建', primary: true,
            keepOpen: true, onClick: function () { submitCourse(mode, draft, courseId); }
          }
        ]
      });

      bindDraft(['ncCode', 'ncName', 'ncYear'], draft, ['code', 'name', 'year']);
      $('#ncSemester').addEventListener('change', function () { draft.semester = this.value; });

      var focusField = error ? { code: '#ncCode', name: '#ncName', term: '#ncYear' }[error.field] :
        isRenew ? '#ncYear' : '#ncCode';
      $(focusField).focus();
    }

    function submitCourse(mode, draft, courseId) {
      var data = {
        code: String(draft.code || '').trim(),
        name: String(draft.name || '').trim()
      };

      // 本地先按 BR03 过一遍，能当场说清的不必跑一趟请求
      if (!data.code) {
        return openCourseForm(mode, draft, { field: 'code', text: '请填写课程代码' }, courseId);
      }
      if (!/^[A-Z0-9-]{2,20}$/.test(data.code)) {
        return openCourseForm(mode, draft,
          { field: 'code', text: '课程代码只能是 2–20 位大写字母、数字或连字符' }, courseId);
      }
      if (!data.name) {
        return openCourseForm(mode, draft, { field: 'name', text: '请填写课程名称' }, courseId);
      }
      if (data.name.length > 100) {
        return openCourseForm(mode, draft,
          { field: 'name', text: '课程名称不能超过 100 个字符' }, courseId);
      }

      var year = draft.year.trim();
      if ((year || mode !== 'edit' || draft.originalTerm) &&
          (!/^[1-9][0-9]{3}$/.test(year) || Number(year) === 9999)) {
        return openCourseForm(mode, draft, { field: 'term', text: '请输入有效的四位学年起始年份' }, courseId);
      }
      var termCode = year ? year + '-' + (Number(year) + 1) + '-' + draft.semester : '';
      if (mode === 'renew' && termCode === draft.sourceTerm) {
        return openCourseForm(mode, draft, { field: 'term', text: '请选择与原课程不同的学期' }, courseId);
      }
      if (mode !== 'edit' || draft.originalTerm !== termCode) data.termCode = termCode;

      var pending = modalHost;
      pending.setAttribute('aria-busy', 'true');
      pending.querySelectorAll('button,input,select').forEach(function (el) { el.disabled = true; });
      pending.querySelector('.nc-hint').textContent = '正在保存课程…';
      var request = mode === 'edit'
        ? API.put('courses/' + courseId, data)
        : API.post('courses', data);

      request.then(function (saved) {
        if (modalHost === pending) closeModal();
        if (mode === 'renew') {
          window.location.href = 'workspace.html?course=' + saved.id;
          return;
        }
        toast(mode === 'edit'
          ? '已保存「' + saved.code + '」'
          : '已创建课程 ' + saved.code);
        if (keyword && !(saved.code + ' ' + saved.name).toLowerCase().includes(keyword)) {
          keyword = search.value = '';
        }
        var selected = termFilter.value === 'all' ? 'all' : (saved.termCode || '');
        coursePager.reset();
        return load(selected);
      }).catch(function (err) {
        if (err.code === 'UNAUTHORIZED' || err.code === 'PWD_CHANGE_REQUIRED') return;
        openCourseForm(mode, draft, { field: mode === 'renew' ? 'term' : 'code', text: err.message }, courseId);
      });
    }

    /* --------------------------------------- 删除课程（原型 S13） */

    /*
       成员数不为 0 时先说明为什么不能删，而不是让人走完确认再吃一个报错：
       点下去才发现不行，只会以为按钮坏了。
    */
    function askDeleteCourse(c) {
      if (c.memberCount > 0) {
        showModal({
          title: '暂不能删除课程',
          sub: AcademicTerm.offeringName(c),
          body: '<div class="m-box m-warn">该课程还有 ' + c.memberCount +
            ' 名成员。请先在课程工作台移除全部成员，成员数为 0 后才能删除。</div>',
          buttons: [{ text: '知道了', primary: true }]
        });
        return;
      }

      showModal({
        title: '删除课程确认',
        sub: AcademicTerm.offeringName(c) + ' · 当前 0 名成员',
        // 两段说明都是长句，窄弹窗会挤成二十来字一行，放宽到与解锁确认、历史弹窗一致
        wide: true,
        body:
          '<div class="m-box m-warn">删除后该课程从本人课程列表消失，不可恢复；' +
            '此学期的课程代码随之释放。</div>' +
          '<div class="m-box m-info">变更历史保留，不随课程删除。</div>' +
          '<p class="m-foot">这是不可逆操作，请确认课程代码与名称无误。</p>',
        buttons: [
          { text: '取消' },
          { text: '确认删除', primary: true, danger: true, onClick: function () { sendDeleteCourse(c); } }
        ]
      });
    }

    function sendDeleteCourse(c) {
      API.del('courses/' + c.id).then(function () {
        toast('已删除课程 ' + c.code);
        return load();
      }).catch(function (err) {
        if (err.code === 'UNAUTHORIZED' || err.code === 'PWD_CHANGE_REQUIRED') return;
        showModal({
          title: '删除未成功',
          body: '<div class="m-box m-warn">' + esc(err.message) + '</div>',
          // 别人在这段时间加了成员，列表上的人数已经旧了，顺手刷一遍
          buttons: [{ text: '知道了', primary: true, onClick: function () { load(); } }]
        });
      });
    }

    function renewCourse(course) {
      var sourceTerm = course.termCode || '';
      var occupied = new Set(courses.filter(function (item) {
        return item.code === course.code;
      }).map(function (item) { return item.termCode; }));
      var term = AcademicTerm.suggested();
      if (sourceTerm && term <= sourceTerm) term = AcademicTerm.following(sourceTerm);
      while (term && occupied.has(term)) term = AcademicTerm.following(term);

      var parts = term.split('-');
      openCourseForm('renew', {
        code: course.code, name: course.name, sourceTerm: sourceTerm,
        year: parts[0], semester: parts[2] || '1'
      });
    }

    function findCourse(id) {
      for (var i = 0; i < courses.length; i++) {
        if (courses[i].id === id) return courses[i];
      }
      return null;
    }

    /*
       委托在 tbody 上而不是逐行绑定：表格每次重新渲染都会换掉整批节点，
       逐行绑的监听随之失效，表现是"第一次能点，刷新后再点没反应"。
    */
    rows.addEventListener('click', function (e) {
      if (!e.target.closest) return;

      var renew = e.target.closest('[data-renew-course]');
      if (renew) {
        e.preventDefault();
        var source = findCourse(Number(renew.dataset.renewCourse));
        if (source) renewCourse(source);
        return;
      }

      var edit = e.target.closest('[data-edit-course]');
      if (edit) {
        e.preventDefault();
        var course = findCourse(Number(edit.getAttribute('data-edit-course')));
        if (course) {
          var termCode = course.termCode || '';
          var parts = termCode.split('-');
          openCourseForm('edit', {
            code: course.code, name: course.name, originalTerm: termCode,
            year: parts[0], semester: parts[2] || '1'
          }, null, course.id);
        }
        return;
      }

      var del = e.target.closest('[data-del-course]');
      if (del) {
        e.preventDefault();
        var victim = findCourse(Number(del.getAttribute('data-del-course')));
        if (victim) askDeleteCourse(victim);
      }
    });

    var btnNewCourse = $('#btnNewCourse');
    if (btnNewCourse) {
      btnNewCourse.addEventListener('click', function () {
        var parts = termFilter.value && termFilter.value !== 'all'
          ? termFilter.value.split('-') : AcademicTerm.suggested().split('-');
        openCourseForm('create', { code: '', name: '', year: parts[0], semester: parts[2] }, null, null);
      });
    }

    load();
    if (new URLSearchParams(location.search).get('new') === '1') btnNewCourse.click();
  }

  /* --------------------------------------------------- 课程工作台 */

  function renderWorkspace() {
    var codeTag = $('#courseCode');
    var nameTag = $('#courseName');
    var termTag = $('#courseTerm');
    var entryState = $('#courseEntryState');
    var memberList = $('#memberList');
    var groupLabel = $('#groupLabel');
    var sheetTitle = $('#sheetTitle');
    var sheetStatus = $('#sheetStatus');
    var sheetContext = $('#sheetContext');
    var classPicker = $('#workspaceClassPicker');
    var classSelect = $('#workspaceClassSelect');
    var gradePane = $('#workspaceGrades');
    var memberPane = $('#workspaceMembers');
    var showGrades = $('#workspaceShowGrades');
    var showMembers = $('#workspaceShowMembers');
    var scoreHead = $('#scoreHead');
    var gradeRows = $('#gradeRows');
    var gradeTotal = $('#gradeTotal');
    var groupTabs = $('#groupTabs');
    var gradeSearch = $('#gradeSearch');
    var btnSave = $('#btnSave');
    var btnConfirm = $('#btnConfirm');
    var btnImport = $('#btnGradeImport');
    var btnTrial = $('#btnGradeTrial');
    var wsBody = $('#wsBody');
    var wsEmpty = $('#wsEmpty');
    var wsFail = $('#wsFail');
    var wsFailSub = $('#wsFailSub');
    if (!memberList || !gradeRows) return;
    var addMemberButtons = document.querySelectorAll('[data-workspace-add-member]');
    var archiveHints = document.querySelectorAll('[data-workspace-archive-hint]');

    var params = new URLSearchParams(window.location.search);
    var courseId = params.get('course');
    var wantGroup = params.get('group');

    var course = null;
    var groups = [];
    var currentClassId = null;
    var keyword = '';

    var schemeButton = $('#openGradeScheme');
    if (schemeButton && window.GradeScheme) {
      GradeScheme.mount(schemeButton, {
        current: function () { return course; },
        canOpen: function () {
          if (!course || busy) return false;
          if (course.archivedAt) { toast('课程已归档，请联系教务。'); return false; }
          if (!isDirty()) return true;
          toast('请先暂存当前录分，再调整课程分项方案。');
          return false;
        }
      });
    }
    var analysisButton = $('#openGradeAnalysis');
    var analysisDialog = $('#gradeAnalysisDialog');
    if (analysisButton && analysisDialog && window.GradeAnalysis) {
      var openAnalysis = GradeAnalysis.bind(analysisDialog);
      analysisButton.addEventListener('click', function () {
        if (course && !busy) openAnalysis(course.id, currentClassId);
      });
    }

    function setWorkspaceView(members) {
      gradePane.hidden = members;
      memberPane.hidden = !members;
      showGrades.setAttribute('aria-pressed', String(!members));
      showMembers.setAttribute('aria-pressed', String(members));
    }

    showGrades.addEventListener('click', function () { setWorkspaceView(false); });
    showMembers.addEventListener('click', function () { setWorkspaceView(true); });

    function openCourseSwitcher() {
      if (busy) return;
      showModal({
        title: '切换课程',
        body: '<div class="pick-list" id="workspaceCourseChoices" aria-label="我的课程">' +
          memberHint('正在读取课程…') + '</div>',
        buttons: [{ text: '取消' }]
      });
      var choices = $('#workspaceCourseChoices');
      API.get('courses').then(function (list) {
        if (!choices.isConnected) return;
        choices.innerHTML = (list || []).map(function (item) {
          var active = String(item.id) === String(courseId);
          return '<button type="button" class="pick-row workspace-course-choice" data-course-id="' + esc(item.id) + '"' +
            (active ? ' disabled' : '') + '><span class="pick-main">' + esc(AcademicTerm.offeringName(item)) +
            '</span>' + (active ? '<span class="cell-sub">当前课程</span>' : '') + '</button>';
        }).join('') || memberHint('暂无课程');
      }).catch(function (err) {
        if (!choices.isConnected || err.code === 'UNAUTHORIZED' || err.code === 'PWD_CHANGE_REQUIRED') return;
        choices.innerHTML = memberHint('课程读取失败：' + err.message) +
          '<button type="button" class="btn btn-ghost btn-sm" data-course-retry>重试</button>';
      });
      choices.addEventListener('click', function (event) {
        var button = event.target.closest('button');
        if (!button) return;
        if (button.hasAttribute('data-course-retry')) { openCourseSwitcher(); return; }
        guardChanges(function () {
          window.location.href = 'workspace.html?course=' + encodeURIComponent(button.dataset.courseId);
        });
      });
    }

    $('#workspaceCourseSwitch').addEventListener('click', openCourseSwitcher);
    var openPublications = window.SheetPublications && SheetPublications.bind($('#sheetPublicationsDialog'));
    var exportButton = $('#openClassReport');
    var exportDialog = $('#classReportPicker');

    if (exportButton && exportDialog) {
      var exportList = $('#classReportGroups');
      var exportAll = $('#classReportSelectAll');
      var exportCount = $('#classReportSelection');
      var exportPreview = $('#classReportPreview');

      function exportChoices() {
        return Array.from(exportList.querySelectorAll('input:not(:disabled)'));
      }

      function updateExportSelection() {
        var choices = exportChoices();
        var checked = choices.filter(function (input) { return input.checked; });
        exportAll.disabled = !choices.length;
        exportAll.checked = choices.length > 0 && checked.length === choices.length;
        exportAll.indeterminate = checked.length > 0 && checked.length < choices.length;
        exportPreview.disabled = !checked.length;
        exportCount.textContent = choices.length
          ? '已选 ' + checked.length + ' 个班级'
          : '本课程暂无已确认的班级成绩单。';
        choices.forEach(function (input) {
          input.closest('.pick-row').classList.toggle('is-on', input.checked);
        });
      }

      exportButton.addEventListener('click', function () {
        if (!course || busy) return;
        exportList.innerHTML = filled(groups, function (group) {
          var canExport = group.sheetId > 0 && group.status === 'confirmed';
          return '<label class="pick-row' + (canExport ? '' : ' is-unavailable') + '">' +
            '<input type="checkbox" value="' + esc(group.classId) + '"' +
            (canExport ? (group.classId === currentClassId ? ' checked' : '') : ' disabled') + '>' +
            '<span class="pick-main"><span class="pick-name">' + esc(group.className) +
            '</span><span class="pick-sub">' + esc(group.memberCount) + ' 人' +
            (canExport ? '' : ' · 最终确认后可导出') + '</span></span>' +
            chip(group.status, sheetLabel(group)) + '</label>';
        });
        updateExportSelection();
        exportDialog.showModal();
      });

      exportAll.addEventListener('change', function () {
        exportChoices().forEach(function (input) { input.checked = exportAll.checked; });
        updateExportSelection();
      });
      exportList.addEventListener('change', updateExportSelection);
      $('#classReportCancel').addEventListener('click', function () { exportDialog.close(); });

      exportPreview.addEventListener('click', function () {
        var selected = exportChoices().filter(function (input) { return input.checked; });
        if (!selected.length) return;
        var reportParams = new URLSearchParams({ course: course.id });
        if (currentClassId) reportParams.set('returnGroup', currentClassId);
        selected.forEach(function (input) { reportParams.append('group', input.value); });
        window.open('class-grade-report.html?' + reportParams.toString(), '_blank', 'noopener');
        exportDialog.close();
      });
    }

    /* ------------------------------------------- 三种整页形态（S27） */

    // 有成员：正常的左右两栏；无成员：原型 S27 的空态；读不出来：失败态 + 重试。
    // 后两种都整页替掉两栏，不能只在成员表里写一行字——那样看着像"加载了一半"。
    function showBody() {
      if (analysisButton) analysisButton.hidden = !course || !openAnalysis;
      if (exportButton) exportButton.hidden = !course;
      if (wsBody) wsBody.hidden = false;
      if (wsEmpty) wsEmpty.hidden = true;
      if (wsFail) wsFail.hidden = true;
    }

    function showEmpty() {
      if (analysisButton) analysisButton.hidden = !course || !openAnalysis;
      if (exportButton) exportButton.hidden = !course;
      if (wsBody) wsBody.hidden = true;
      if (wsEmpty) wsEmpty.hidden = false;
      if (wsFail) wsFail.hidden = true;
    }

    function showFail(err) {
      if (analysisButton) analysisButton.hidden = true;
      if (exportButton) exportButton.hidden = true;
      if (wsBody) wsBody.hidden = true;
      if (wsEmpty) wsEmpty.hidden = true;
      if (wsFail) wsFail.hidden = false;
      if (wsFailSub) {
        wsFailSub.textContent = '课程信息没有读到（' + ((err && err.message) || '请求失败') +
          '）。重试不会改动任何成绩；仍失败时回「我的课程」重新进入。';
      }
      // 课程名都读不到，就别把页面里写死的示例课程名当成真课程
      if (codeTag) { codeTag.textContent = ''; codeTag.hidden = true; }
      breadcrumbs();
      if (nameTag) nameTag.textContent = '课程信息读取失败';
      termTag.hidden = true;
    }

    function memberHint(text) {
      return '<div style="padding:18px 4px;color:var(--muted);font-size:12px">' + esc(text) + '</div>';
    }

    function rowHint(text) {
      return '<tr><td colspan="4" style="padding:30px 8px;text-align:center;color:var(--muted)">' +
        esc(text) + '</td></tr>';
    }

    /* --------------------------------------------------------- 成员区 */

    var memberQuery = $('#memberQuery');
    var memberPages = $('#memberPages');
    var rosterPager = createPager(memberPages, paintMembers);
    var rosterClass;
    memberQuery.addEventListener('input', function () {
      rosterPager.reset();
      paintMembers();
    });

    function paintMembers() {
      var g = currentGroup();
      if (rosterClass !== currentClassId) {
        rosterClass = currentClassId;
        memberQuery.value = '';
        rosterPager.reset();
      }
      var query = memberQuery.value.trim().toLowerCase();
      var rows = (g?.rows || []).filter(function (member) {
        return (member.studentNo + ' ' + member.displayName).toLowerCase().includes(query);
      });
      $('#memberMatches').textContent = (query ? '匹配 ' : '共 ') + rows.length + ' 人';
      memberList.scrollTop = 0;
      memberList.innerHTML = filled(rosterPager.slice(rows), function (member) {
        return '<div class="member-row">' +
          '<span class="m-no mono">' + esc(member.studentNo) + '</span>' +
          '<span class="m-name">' + esc(member.displayName) + '</span>' +
          (g.status === 'confirmed'
            ? '<span class="cell-sub" title="需先解锁成绩单才能调整成员">已锁定</span>'
            : '<a class="link-danger" href="#" data-remove-member="' + esc(member.studentId) + '">移除</a>') +
          '</div>';
      }) || memberHint(query ? '未找到匹配的成员' : '本班暂无成员');
      memberPages.hidden = !memberPages.querySelector('button:enabled');
      if (!rows.length && query) addClearFilter(memberList, memberQuery);
    }

    /* ------------------------------------------------ 移出成员（S17） */

    // 委托挂在容器上：成员行每次都是整段 innerHTML 重绘，
    // 逐行绑事件会绑到马上被丢弃的节点上
    memberList.addEventListener('click', function (e) {
      var link = e.target.closest ? e.target.closest('[data-remove-member]') : null;
      if (!link) return;
      e.preventDefault();
      var found = findMember(Number(link.getAttribute('data-remove-member')));
      if (found) guardChanges(function () {
        var latest = findMember(found.row.studentId);
        if (latest) askRemoveMember(latest.row, latest.group);
      });
    });

    function findMember(studentId) {
      for (var i = 0; i < groups.length; i++) {
        var list = groups[i].rows || [];
        for (var j = 0; j < list.length; j++) {
          if (list[j].studentId === studentId) {
            return { row: list[j], group: groups[i] };
          }
        }
      }
      return null;
    }

    function askRemoveMember(m, g) {
      var who = m.displayName + ' · ' + m.studentNo + (g ? ' · ' + g.className : '');

      // 判定顺序与服务端保持一致：先锁定、再成绩。
      // 已确认的班上分数是冻结的，若先报"请先清空并暂存"，教师照做会发现
      // 暂存按钮是灰的、分数也改不动——这条提示本身就把人指错了方向。
      if (g && g.status === 'confirmed') {
        showModal({
          title: '无法移出该学生',
          sub: who,
          body: '<div class="m-box m-warn">' + esc(g.className) +
            ' 的成绩单已最终确认，成员不能再变动。若要调整名单，需先解锁该成绩单' +
            '（解锁后进入更正中状态，已公布分数保留）。</div>',
          buttons: [{ text: '知道了', primary: true }]
        });
        return;
      }

      // 已有成绩时先把话说明白。原文的验收是"移除时提示先清空并暂存"，
      // 让他点完"确认移出"再被服务端打回，等于让人白点一次
      if (m.score !== null && m.score !== undefined && m.score !== '') {
        showModal({
          title: '无法移出该学生',
          sub: who,
          body: '<div class="m-box m-warn">' + esc(m.displayName) + ' 已有成绩（' +
            fmtScore(m.score) + ' 分），请先在成绩单中清空并暂存，再移出课程（S17）。</div>',
          buttons: [{ text: '知道了', primary: true }]
        });
        return;
      }

      showModal({
        title: '移出课程确认',
        sub: who,
        body:
          '<div class="m-box m-warn">移出后该学生不再出现在本课程名单中；' +
            '学生账号与当前班级保留，不受影响。</div>' +
          '<div class="m-box m-info">该班成绩单已最终确认时不能移出；' +
            '移出本组最后一名成员后，这个空分组连同它的成绩单一起清掉。</div>',
        buttons: [
          { text: '取消' },
          { text: '确认移出', danger: true, primary: true, onClick: function () { sendRemoveMember(m); } }
        ]
      });
    }

    function sendRemoveMember(m) {
      if (!course) return;
      API.del('courses/' + course.id + '/members/' + m.studentId).then(function (res) {
        toast('已移出 ' + (res && res.displayName ? res.displayName : m.displayName));
        reloadGroup(currentClassId);
      }).catch(function (err) {
        if (err.code === 'UNAUTHORIZED' || err.code === 'PWD_CHANGE_REQUIRED') return;
        showModal({
          title: '移出未成功',
          sub: m.displayName + ' · ' + m.studentNo,
          body: '<div class="m-box m-warn">' + esc(err.message) + '</div>',
          // 拒的理由可能来自另一个窗口刚做过的事，顺手把名单刷成最新的
          buttons: [{ text: '知道了', primary: true, onClick: function () { reloadGroup(currentClassId); } }]
        });
      });
    }

    /* ------------------------------------------- 按班批量加入（S15） */

    var btnAddBatch = $('#btnAddBatch');

    // 勾选状态存在独立的 picked 里：弹窗一关，里面的 checkbox 就没了，
    // 若在点击回调里再去读 DOM，读到的会是已经移除的节点
    var picked = {};
    var classesCache = null;

    function openBatchJoin() {
      if (!course || course.archivedAt) return;

      picked = {};
      showModal({
        title: '按班批量加入',
        // 原型没有这一屏，标题与副标题沿用 S16 单独加入弹窗的写法，
        // 只把"一名学生"换成"一个班"，两处入口读起来是同一套语言
        sub: '勾选班级，把该班当前学生加入本课程',
        wide: true,
        body: '<div class="pick-list" id="pickList">' + memberHint('正在读取班级…') + '</div>' +
          '<p class="m-foot">成员按加入时的班级分组；已在课程中的学生跳过，人数不重复增加。</p>',
        buttons: [
          { text: '取消' },
          { text: '加入本课程', primary: true, onClick: sendBatchJoin }
        ]
      });

      // 一个班都没勾就提交等于发一次空请求，直接把按钮按住不让点
      var go = modalHost ? modalHost.querySelector('.modal-foot .btn-primary') : null;
      if (go) go.disabled = true;

      if (classesCache) {
        paintPickList(classesCache);
        return;
      }
      API.get('classes').then(function (list) {
        classesCache = list || [];
        paintPickList(classesCache);
      }).catch(function (err) {
        if (err.code === 'UNAUTHORIZED' || err.code === 'PWD_CHANGE_REQUIRED') return;
        var box = document.querySelector('#pickList');
        if (box) box.innerHTML = memberHint('班级读取失败：' + err.message);
      });
    }

    function paintPickList(classes) {
      var box = document.querySelector('#pickList');
      if (!box) return;

      if (!classes.length) {
        box.innerHTML = memberHint('还没有班级。请先到「班级目录」建班并添加学生。');
        return;
      }

      // 课程下的分组状态：只有已经有人加入的班才有分组，其余按"未加入"呈现
      var groupOf = {};
      (course.sheets || []).forEach(function (g) { groupOf[g.classId] = g; });

      box.innerHTML = classes.map(function (c) {
        var g = groupOf[c.id];
        var state;
        if (!g) {
          state = '<span class="chip chip-plain">未加入</span>';
        } else if (g.sheetId === 0) {
          state = '<span class="chip chip-plain">未建单</span>';
        } else {
          state = chip(g.status, sheetLabel(g));
        }
        var sub = c.studentCount + ' 名学生' + (g ? ' · 已在课程 ' + g.memberCount + ' 人' : '');
        return '<label class="pick-row" data-class-id="' + c.id + '">' +
          '<input type="checkbox" value="' + c.id + '" data-pick-id="' + c.id + '">' +
          '<span class="pick-main">' +
            '<span class="pick-name">' + esc(c.name) + '</span>' +
            '<span class="pick-sub">' + esc(sub) + '</span>' +
          '</span>' + state +
          '</label>';
      }).join('');

      box.addEventListener('change', onPickChange);
    }

    function onPickChange(e) {
      var box = e.target;
      if (!box || !box.getAttribute || !box.getAttribute('data-pick-id')) return;

      var row = box.closest ? box.closest('.pick-row') : null;
      var id = Number(box.getAttribute('data-pick-id'));
      if (box.checked) {
        picked[id] = true;
        if (row) row.classList.add('is-on');
      } else {
        delete picked[id];
        if (row) row.classList.remove('is-on');
      }

      if (modalHost) {
        var go = modalHost.querySelector('.modal-foot .btn-primary');
        if (go) go.disabled = Object.keys(picked).length === 0;
      }
    }

    function sendBatchJoin() {
      var ids = Object.keys(picked).map(Number);
      if (!ids.length || busy) return;
      busy = true;

      // 只传班级 id：名单由服务端按"此刻该班的学生"现取，
      // 前端手里的名单可能是几分钟前的，中途转班的人会被记错分组
      API.post('courses/' + course.id + '/members', { classIds: ids })
        .then(function (res) {
          showJoinResult(res);
        })
        .catch(function (err) {
          if (err.code === 'UNAUTHORIZED' || err.code === 'PWD_CHANGE_REQUIRED') return;
          showModal({
            title: '加入未成功',
            body: '<div class="m-box m-warn">' + esc(err.message) + '</div>',
            buttons: [{
              text: '知道了', primary: true,
              onClick: function () { reloadGroup(currentClassId); }
            }]
          });
        })
        .then(function () { busy = false; });
    }

    /** 按班给出新增与跳过两列数字，已确认的班在行内说明原因（S15 验收第 3 条） */
    function showJoinResult(res) {
      var results = res.results || [];
      var rows = results.map(function (r) {
        var head = '<div class="join-row">' +
          '<div class="join-head"><span class="pick-name">' + esc(r.className) + '</span>' +
          (r.locked ? chip('confirmed', '已确认') : '') + '</div>' +
          '<div class="pick-sub">新增 ' + r.added + ' 人 · 跳过 ' + r.skipped + ' 人' +
          (r.reason ? '　' + esc(r.reason) : '') + '</div>' +
          '</div>';
        return head;
      }).join('');

      showModal({
        title: '按班批量加入结果',
        sub: '共 ' + results.length + ' 个班：新增 ' + res.added + ' 人 · 跳过 ' +
          res.skipped + ' 人 · 课程现有 ' + res.memberCount + ' 人',
        wide: true,
        body: rows +
          '<p class="m-foot">已确认的分组不写入任何成员；' +
          '批量加入之后该班再新增的学生不会自动进入本课程，需要时再批量加入一次。</p>',
        buttons: [{
          text: '知道了', primary: true,
          onClick: function () { reloadGroup(currentClassId); }
        }]
      });
    }

    /* ------------------------------------------- 单独加入（S16） */

    var btnAddOne = $('#btnAddOne');

    // 与批量的 picked 同样的道理：弹窗一关，里面选中的行就没了，
    // 提交发生在"先关弹窗、再执行回调"之后，只能把选中的学生存在外面
    var oneHits = [];
    var onePicked = null;
    var oneTimer = null;

    function oneHitOf(studentId) {
      for (var i = 0; i < oneHits.length; i++) {
        if (oneHits[i].accountId === studentId) return oneHits[i];
      }
      return null;
    }

    function openOneJoin() {
      if (!course || course.archivedAt) return;

      oneHits = [];
      onePicked = null;
      window.clearTimeout(oneTimer);

      showModal({
        title: '单独加入',
        cls: 'modal-one',
        body:
          '<div class="one-search">' +
            '<svg viewBox="0 0 24 24"><circle cx="11" cy="11" r="6"/><path d="M15.5 15.5 20 20"/></svg>' +
            '<input id="oneSearch" type="text" autocomplete="off" placeholder="搜索学号或姓名">' +
          '</div>' +
          '<p class="one-count" id="oneCount">输入学号或姓名开始搜索</p>' +
          '<div class="one-list" id="oneList"></div>' +
          '<p class="one-tip" id="oneTip">加入后按加入时的班级进入对应分组。<br>' +
          '学生已在本课 → 提示重复且不增加成员；该班成绩单已确认 → 拒绝加入。</p>',
        buttons: [
          { text: '取消' },
          { text: '加入本课程', primary: true, onClick: sendOneJoin }
        ]
      });

      // 一个人都没选就提交，等于发一次注定 404 的请求
      var go = modalHost ? modalHost.querySelector('.modal-foot .btn-primary') : null;
      if (go) go.disabled = true;

      var input = document.querySelector('#oneSearch');
      if (input) {
        input.addEventListener('input', onOneInput);
        input.focus();
      }

      var list = document.querySelector('#oneList');
      if (list) list.addEventListener('click', onOneRowClick);

      paintOneTip();
    }

    function onOneInput() {
      var input = document.querySelector('#oneSearch');
      var keyword = input ? input.value.trim() : '';

      window.clearTimeout(oneTimer);
      onePicked = null;
      oneHits = [];
      syncOneButton();

      if (!keyword) {
        paintOneList('输入学号或姓名开始搜索');
        return;
      }

      // 每敲一个字就发一次请求，输入快时打出去七八个，回来的顺序还不保证；
      // 停手 220ms 再搜，只留最后一次
      paintOneList('正在搜索…');
      oneTimer = window.setTimeout(function () { runOneSearch(keyword); }, 220);
    }

    function runOneSearch(keyword) {
      API.get('students', { courseId: course.id, keyword: keyword })
        .then(function (list) {
          // 请求回来时输入框可能已经改了：这次结果对不上就丢掉，
          // 否则会出现"搜郑宇轩，列表里却是上一个词的结果"
          var input = document.querySelector('#oneSearch');
          if (!input || input.value.trim() !== keyword) return;
          oneHits = list || [];
          paintOneList();
        })
        .catch(function (err) {
          if (err.code === 'UNAUTHORIZED' || err.code === 'PWD_CHANGE_REQUIRED') return;
          paintOneList('搜索失败：' + err.message);
        });
    }

    function paintOneList(hintText) {
      var list = document.querySelector('#oneList');
      var count = document.querySelector('#oneCount');
      if (!list) return;

      if (hintText) {
        if (count) count.textContent = hintText;
        list.innerHTML = '';
        return;
      }

      var free = 0;
      oneHits.forEach(function (h) { if (!h.inCourse) free++; });

      if (count) {
        if (!oneHits.length) {
          count.textContent = '没有找到匹配的学生，换个学号或姓名再试';
        } else if (free === oneHits.length) {
          count.textContent = '找到 ' + oneHits.length + ' 名学生（未加入本课程）';
        } else if (free === 0) {
          // "其中 0 名未加入"读着绕，全都在课程里时直接说清楚
          count.textContent = '找到 ' + oneHits.length + ' 名学生（都已加入本课程）';
        } else {
          count.textContent = '找到 ' + oneHits.length + ' 名学生（其中 ' + free + ' 名未加入本课程）';
        }
      }

      list.innerHTML = oneHits.map(function (h) {
        var on = onePicked === h.accountId;
        return '<div class="one-row' + (on ? ' is-on' : '') + '" data-sid="' + h.accountId + '" role="button" tabindex="0">' +
          '<div class="one-main">' +
            '<div class="one-line">' +
              '<span class="one-no">' + esc(h.studentNo) + '</span>' +
              '<span class="one-name">' + esc(h.displayName) + '</span>' +
              (h.inCourse ? '<span class="chip chip-plain">已在课程</span>' : '') +
            '</div>' +
            '<div class="one-class">当前班级：' + esc(h.className) + '</div>' +
          '</div>' +
          (on ? '<svg class="one-check" viewBox="0 0 24 24"><path d="M5 12.5 10 17.5 19 7"/></svg>' : '') +
          '</div>';
      }).join('');
    }

    function onOneRowClick(e) {
      var row = e.target.closest ? e.target.closest('.one-row') : null;
      if (!row) return;

      var sid = Number(row.getAttribute('data-sid'));
      // 再点一次取消：原型只有一个勾选位，换人就是换勾，不需要额外说明
      onePicked = onePicked === sid ? null : sid;
      paintOneList();
      syncOneButton();
      paintOneTip();

      var go = modalHost ? modalHost.querySelector('.modal-foot .btn-primary') : null;
      if (go) go.focus();
    }

    function syncOneButton() {
      if (!modalHost) return;
      var go = modalHost.querySelector('.modal-foot .btn-primary');
      if (go) go.disabled = !onePicked;
    }

    /** 原型这行文案会点名班级："该生将进入软工2502班" */
    function paintOneTip() {
      var tip = document.querySelector('#oneTip');
      if (!tip) return;
      var hit = onePicked ? oneHitOf(onePicked) : null;
      tip.innerHTML = '加入后按加入时的班级进入对应分组' +
        (hit ? '；该生将进入' + esc(hit.className) + '。' : '。') +
        '<br>学生已在本课 → 提示重复且不增加成员；该班成绩单已确认 → 拒绝加入。';
    }

    function sendOneJoin() {
      if (!onePicked || busy) return;
      var sid = onePicked;
      busy = true;

      API.post('courses/' + course.id + '/members', { studentId: sid })
        .then(function (res) {
          toast('已加入 ' + res.displayName + '（' + res.className + '）');
          reloadGroup(res.classId || currentClassId);
        })
        .catch(function (err) {
          if (err.code === 'UNAUTHORIZED' || err.code === 'PWD_CHANGE_REQUIRED') return;
          showOneFail(err, sid);
        })
        .then(function () { busy = false; });
    }

    /** 三种拒绝各给一个标题：教师一眼就能分清是加错了人，还是这个班已经封了 */
    function showOneFail(err, studentId) {
      var hit = oneHitOf(studentId);
      var who = hit ? hit.displayName + '（' + hit.studentNo + '）' : '该学生';
      var title = '加入未成功';

      if (err.code === 'DUPLICATE_MEMBER') {
        title = '已在本课程中';
      } else if (err.code === 'GROUP_CONFIRMED') {
        title = '该班成绩已确认';
      }

      showModal({
        title: title,
        sub: who,
        body: '<div class="m-box m-warn">' + esc(err.message) + '</div>',
        buttons: [{
          text: '知道了', primary: true,
          onClick: function () { reloadGroup(currentClassId); }
        }]
      });
    }

    /* --------------------------------------------------------- 成绩单 */

    function currentGroup() {
      for (var i = 0; i < groups.length; i++) {
        if (groups[i].classId === currentClassId) return groups[i];
      }
      return null;
    }

    function workspaceBadge(group, label) {
      var tone = !group.sheetId ? 'plain' : group.status === 'confirmed' ? 'done' :
        group.confirmedAt || !group.enteredCount ? 'draft' : 'blue';
      return '<span class="chip chip-' + tone + '">' + esc(label) + '</span>';
    }

    var narrowRoster = window.matchMedia('(max-width:380px)');
    function updateClassPicker() {
      classPicker.hidden = !groups.length || (groups.length <= 4 && !narrowRoster.matches);
      groupTabs.classList.toggle('use-picker', !classPicker.hidden);
    }
    narrowRoster.addEventListener('change', updateClassPicker);

    function paintTabs() {
      var total = groups.reduce(function (sum, group) { return sum + Number(group.memberCount); }, 0);
      groupLabel.textContent = groups.length + ' 个班 · ' + total + ' 人';
      groupTabs.hidden = !groups.length;
      // 窄屏班级过多时改用下拉框，避免把选中的班级挤出屏幕。
      updateClassPicker();
      groupTabs.innerHTML = filled(groups, function (g) {
        var active = g.classId === currentClassId;
        var state = sheetLabel(g);
        var entered = Number(g.enteredCount) || 0;
        var members = Number(g.memberCount) || 0;
        return '<button type="button" class="group-tab' + (active ? ' is-active' : '') +
          '" data-class-id="' + esc(g.classId) + '" aria-pressed="' + active + '">' +
          '<span class="workspace-class-name">' + esc(g.className) + '</span>' +
          '<span class="workspace-class-progress">已录 ' + entered + ' / ' + members + ' 人</span>' +
          '<span class="gt-status">' + workspaceBadge(g, state) + '</span>' +
          '<progress aria-hidden="true" value="' + entered + '" max="' + (members || 1) + '"></progress></button>';
      });
      classSelect.replaceChildren();
      groups.forEach(function (g) {
        classSelect.add(new Option(g.className + ' · ' + sheetLabel(g) + ' · 已录 ' +
          (g.enteredCount || 0) + ' / ' + g.memberCount + ' 人', g.classId));
      });
      classSelect.value = currentClassId == null ? '' : String(currentClassId);
    }

    function paintSheet() {
      stagedComponents.clear();
      stagedWeight = null;
      gradePager.reset();
      var g = currentGroup();
      paintConflictInputs(g);

      if (!g) {
        if (sheetTitle) sheetTitle.textContent = '成绩单';
        if (sheetStatus) sheetStatus.innerHTML = '';
        $('#sheetBadge').replaceChildren();
        $('#gradeRule').textContent = '';
        if (scoreHead) scoreHead.textContent = '分数';
        gradeRows.innerHTML = rowHint('这门课还没有成员，加入成员后才有成绩单');
        if (gradeTotal) gradeTotal.textContent = '共 0 条';
        setEditable(false);
        return;
      }

      var decimals = course.decimalPlaces;
      var max = Number(course.maxScore);

      if (sheetTitle) sheetTitle.textContent = g.className;
      sheetContext.textContent = g.memberCount + ' 名学生 · 按加入时的班级分组';
      if (sheetStatus) {
        // 已确认的单写"只读"两个字，是因为这时输入框还能点但改不了，
        // 不写清楚会让人以为是页面卡住了。
        var state = g.status === 'confirmed' ? '已确认 · 只读' : sheetLabel(g);
        var tools = '', records = '';
        var hasPublication = g.sheetId > 0 && (g.confirmedAt || g.status === 'confirmed');
        // 没建单就没有历史可查，按钮只会打开一个空弹窗
        if (g.sheetId !== 0) {
          if (course.registrarId && window.ExamAssessments) records += '<button type="button" class="btn btn-ghost btn-sm" data-sheet-act="exams">考试记录</button>';
          records += '<button type="button" class="btn btn-ghost btn-sm" data-sheet-act="history">变更历史</button>';
        }
        if (g.sheetId !== 0 && g.status === 'confirmed' && !course.archivedAt) {
          tools += '<button type="button" class="btn btn-ghost btn-sm" data-sheet-act="unlock">解锁改分</button>';
        }
        if (hasPublication) {
          if (course.registrarId) records += '<button type="button" class="btn btn-ghost btn-sm" data-sheet-act="corrections">更正审批进度</button>';
          if (openPublications) {
            records += '<button type="button" class="btn btn-ghost btn-sm" data-sheet-act="publications" aria-haspopup="dialog">公布记录</button>';
          }
          records += '<button type="button" class="btn btn-ghost btn-sm" data-sheet-act="leaderboard">' +
            leaderboardButtonText(g) + '</button>';
        }
        // 还没建单的分组原先整块只有只读，没有任何出口，教师只能干看着
        if (g.sheetId === 0) {
          tools += '<button type="button" class="btn btn-primary btn-sm" data-sheet-act="create">建立成绩单</button>';
        }
        if (records && (hasPublication || course.registrarId)) {
          var menuTitle = hasPublication ? '公布与更正记录' : '考试与变更记录';
          records = '<details class="workspace-records"><summary class="btn btn-ghost btn-sm">' + menuTitle + '</summary>' +
            '<div class="workspace-record-options">' + records + '</div></details>';
        }
        $('#sheetBadge').innerHTML = workspaceBadge(g, state);
        sheetStatus.innerHTML = tools + records;
      }
      if (scoreHead) {
        $('#gradeRule').textContent = '总评 0–' + max + ' 分，' +
          (decimals === 0 ? '仅限整数' : '最多 ' + decimals + ' 位小数') + '。';
        scoreHead.textContent = '总评 / ' + max;
        scoreHead.parentElement.title = '可录入 0—' + max + ' 分，' +
          (decimals === 0 ? '只能填整数' : '最多 ' + decimals + ' 位小数');
      }

      var rows = g.rows || [];
      if (rows.length === 0) {
        gradeRows.innerHTML = rowHint('这个分组还没有成员');
      } else {
        // 已确认只读；还没建单的分组也先只读——没有单子就没有可保存的目标
        var readOnly = g.status === 'confirmed' || g.sheetId === 0;
        gradeRows.innerHTML = filled(rows, function (r) {
          var has = r.score !== null && r.score !== undefined;
          return '<tr data-no="' + esc(r.studentNo) + '" data-name="' + esc(r.displayName) +
            '" data-exam-source="' + esc(r.examSource || '') + '">' +
            '<td class="mono">' + esc(r.studentNo) + '</td>' +
            '<td style="font-weight:600">' + esc(r.displayName) + '</td>' +
            '<td><input class="input" value="' + (has ? esc(fmtScore(r.score)) : '') + '"' +
            ' placeholder="未录入" aria-label="' + esc(r.displayName + ' 的总评') +
            '" data-student-id="' + esc(r.studentId) + '" inputmode="decimal" maxlength="7"' +
            (readOnly ? ' readonly' : '') + '>' +
            (r.examSource ? '<div class="cell-sub">教务确认 ' + esc(ExamAssessments.display(r.examScore,r.examSource)) + '</div>' : '') +
            '</td><td class="workspace-row-status"></td>' +
            '</tr>';
        });
      }

      // 未建单的分组（刚加入成员还没进过工作台）按草稿呈现，但不能当成已有成绩单来编辑
      setEditable(g.sheetId !== 0 && g.status !== 'confirmed');
      if (course.registrarId && g.confirmedAt && g.status !== 'confirmed' && !g.correctionsLoaded) {
        API.get('sheets/' + g.sheetId + '/correction-requests').then(function (items) {
          updateCorrectionStatus(g, items);
        }).catch(function () { /* 审批状态可从更正审批入口重试。 */ });
      }
      applyFilter();
    }

    function setEditable(enabled) {
      var g = currentGroup();
      var deadlinePassed = course?.entryDeadline && !g?.confirmedAt &&
        Date.now() >= Date.parse(course.entryDeadline.replace(' ', 'T') + '+08:00');
      enabled = enabled && !busy && !g?.correctionPending && !course?.archivedAt && !deadlinePassed;
      gradeEditable = Boolean(enabled);
      gradePane.classList.toggle('is-editable', gradeEditable);
      if (btnConfirm) btnConfirm.textContent = g?.correctionPending ? '更正审批中' :
        (course?.registrarId && g?.confirmedAt && g.status !== 'confirmed' ? '提交更正审批' : '最终确认');
      if (btnImport) btnImport.disabled = !enabled || !window.GradeImport;
      if (btnTrial) {
        var group = currentGroup();
        var hasDetails = group && group.status === 'confirmed' && (group.rows || []).some(function (row) { return row.components; });
        btnTrial.textContent = hasDetails ? '分项明细' : '分项试算';
        btnTrial.disabled = busy || (!enabled && !hasDetails) || !window.GradeTrial;
      }
      if (btnSave) {
        btnSave.disabled = !enabled;
        btnSave.title = enabled ? '暂存：保存已填内容，允许还有未录入项' : '已确认的成绩单需先解锁才能修改';
      }
      if (gradeSearch) gradeSearch.disabled = false;
      Array.prototype.forEach.call(gradeRows.querySelectorAll('input[data-student-id]'), function (input) {
        input.readOnly = !enabled;
      });
      updateSaveStatus();
    }

    var gradeMode = $('#workspaceGradeFilter');
    var requestedFilter = params.get('filter');
    if (requestedFilter === 'missing' || requestedFilter === 'failed') gradeMode.value = requestedFilter;
    var gradePagerHost = document.createElement('div');
    gradePagerHost.className = 'pager';
    gradeTotal.parentNode.appendChild(gradePagerHost);
    // Keep the filtered order while paging through edits so completed rows do not shift the next page.
    var gradePager = createPager(gradePagerHost, showGradePage);
    var filteredGradeRows = [];
    gradeMode.addEventListener('change', function () {
      gradePager.reset();
      applyFilter();
      updateSaveStatus();
    });
    function visibleEditableScores() {
      return Array.from(gradeRows.querySelectorAll('input[data-student-id]:not([readonly]):enabled')).filter(function (input) {
        return input.closest('tr').style.display !== 'none';
      });
    }

    gradeRows.addEventListener('keydown', function (e) {
      if (e.key !== 'Enter' || e.isComposing || e.keyCode === 229 ||
          !e.target.matches('input[data-student-id]:not([readonly]):enabled')) return;
      e.preventDefault();
      var direction = e.shiftKey ? -1 : 1;
      var visible = visibleEditableScores();
      var next = visible[visible.indexOf(e.target) + direction];
      if (!next) {
        if (!gradePager.move(direction)) return;
        visible = visibleEditableScores();
        next = visible[direction > 0 ? 0 : visible.length - 1];
        if (!next) {
          gradePager.move(-direction);
          e.target.focus();
          return;
        }
      }
      next.focus({ preventScroll: true });
      next.scrollIntoView({ block: 'nearest', inline: 'nearest' });
      next.select();
    });

    var gradeSortKey = 'no', gradeSortDirection = 1;
    var gradeSortButtons = gradeRows.closest('table').querySelectorAll('[data-grade-sort]');
    var studentNumberOrder = new Intl.Collator('zh-CN', { numeric: true });
    var studentNameOrder = new Intl.Collator('zh-CN');
    gradeSortButtons.forEach(function (button) {
      button.addEventListener('click', function () {
        var key = button.dataset.gradeSort;
        gradeSortDirection = key === gradeSortKey ? -gradeSortDirection : (key === 'score' ? -1 : 1);
        gradeSortKey = key;
        gradeSortButtons.forEach(function (control) {
          var heading = control.closest('th');
          if (control === button) heading.setAttribute('aria-sort', gradeSortDirection > 0 ? 'ascending' : 'descending');
          else heading.removeAttribute('aria-sort');
        });
        gradePager.reset();
        applyFilter();
      });
    });

    function applyFilter() {
      var trs = gradeRows.querySelectorAll('tr[data-no]');
      var entries = Array.from(trs, function (row) {
        var value = $('input', row).value.trim();
        var numeric = Number(value);
        return {
          row: row,
          no: row.dataset.no,
          name: row.dataset.name,
          examSource: row.dataset.examSource,
          value: value,
          score: value && Number.isFinite(numeric) ? numeric : null
        };
      });

      entries.sort(function (a, b) {
        var byNumber = studentNumberOrder.compare(a.no, b.no) || (a.no < b.no ? -1 : Number(a.no > b.no));
        if (gradeSortKey === 'no') return byNumber * gradeSortDirection;
        if (gradeSortKey === 'name') {
          return studentNameOrder.compare(a.name, b.name) * gradeSortDirection || byNumber;
        }
        if (a.score === null || b.score === null) {
          // Keep missing scores below recorded scores in both directions; zero is a recorded score.
          return Number(a.score === null) - Number(b.score === null) || byNumber;
        }
        return (a.score - b.score) * gradeSortDirection || byNumber;
      });

      if (entries.some(function (entry, i) { return entry.row !== trs[i]; })) {
        var sorted = document.createDocumentFragment();
        entries.forEach(function (entry) { sorted.appendChild(entry.row); });
        gradeRows.appendChild(sorted);
      }

      filteredGradeRows = entries.filter(function (entry) {
        var hit = !keyword || entry.no.toLowerCase().includes(keyword) || entry.name.toLowerCase().includes(keyword);
        if (gradeMode.value === 'missing') return hit && isMissingScore(entry);
        if (gradeMode.value === 'failed') return hit && entry.score !== null && entry.score < Number(course.passScore);
        return hit;
      }).map(function (entry) { return entry.row; });
      var shown = filteredGradeRows.length;
      showGradePage();
      renderGradeFilterResult(entries, shown);

      if (gradeTotal) {
        gradeTotal.textContent = keyword || gradeMode.value !== 'all'
          ? '共 ' + shown + ' / ' + trs.length + ' 条'
          : '共 ' + trs.length + ' 条';
      }
    }

    function showGradePage() {
      var scroller = gradeRows.closest('.table-scroll');
      if (scroller) scroller.scrollTop = 0;
      gradeRows.querySelectorAll('tr[data-no]').forEach(function (row) { row.style.display = 'none'; });
      gradePager.slice(filteredGradeRows).forEach(function (row) { row.style.display = ''; });
      gradePagerHost.hidden = !gradePagerHost.querySelector('button:enabled');
      gradeTotal.parentElement.hidden = gradePagerHost.hidden && !keyword && gradeMode.value === 'all';
    }

    function renderGradeFilterResult(entries, shown) {
      var noHit = $('#gradeNoHit');
      if (!entries.length || shown || (!keyword && gradeMode.value === 'all')) {
        if (noHit) noHit.remove();
        return;
      }

      var message = '没有符合条件的学生，请调整搜索或筛选';
      var complete = false;
      if (!keyword && gradeMode.value === 'missing') {
        if (isDirty()) {
          message = '还有修改未暂存';
        } else {
          var group = currentGroup();
          var saved = group?.rows || [];
          complete = !!group?.sheetId && saved.length === Number(group.memberCount) &&
            saved.length === entries.length && !saved.some(function (row) {
              return isMissingScore({ value: fmtScore(row.score), examSource: row.examSource });
            });
          if (complete) message = '本班已全部录入';
        }
      }

      if (!noHit) {
        noHit = document.createElement('tr');
        noHit.id = 'gradeNoHit';
        gradeRows.appendChild(noHit);
      }
      noHit.innerHTML = '<td class="workspace-filter-result" colspan="4"><div role="status">' + esc(message) + '</div>' +
        (complete ? '<button class="btn btn-ghost btn-sm" type="button" data-show-all-grades>查看全部学生</button>' : '') + '</td>';
    }

    gradeRows.addEventListener('click', function (event) {
      if (!event.target.closest('[data-show-all-grades]')) return;
      gradeSearch.value = '';
      keyword = '';
      gradeMode.value = 'all';
      gradeMode.dispatchEvent(new Event('change'));
      gradeMode.focus();
    });

    /* --------------------------------------------- 录入：暂存与最终确认 */

    var busy = false;
    var stagedComponents = new Map();
    var stagedWeight = null;
    var lastSaved = '';
    var gradeEditable = false;
    var saveStatus = $('#workspaceSaveStatus');
    var conflictInputsBySheet = new Map();
    var conflictPanel = $('#workspaceConflictInputs');
    var conflictTable = $('#workspaceConflictTable');
    var conflictTitle = $('#workspaceConflictTitle');
    var dismissConflict = $('#dismissWorkspaceConflict');
    dismissConflict.addEventListener('click', function () {
      conflictInputsBySheet.delete(currentGroup()?.sheetId);
      paintConflictInputs(currentGroup());
      gradeSearch.focus();
    });
    var missingLink = $('#workspaceMissing');
    var confirmHint = $('#workspaceConfirmHint');

    function isMissingScore(row) {
      return row.value === '' && !row.examSource;
    }

    function isDirty(rows) {
      var g = currentGroup();
      if (!g || !g.sheetId || g.status === 'confirmed') return false;
      if (stagedComponents.size) return true;
      var saved = {};
      (g.rows || []).forEach(function (r) { saved[r.studentId] = fmtScore(r.score); });
      return (rows || collectRows()).some(function (r) { return r.value !== saved[r.studentId]; });
    }

    function updateGradeProgress(rows, g) {
      var saved = new Map((g?.rows || []).map(function (row) { return [row.studentId, fmtScore(row.score)]; }));
      var errors = new Map(gradeEditable ? localErrors(rows).map(function (error) { return [error.no, error.reason]; }) : []);
      var missing = rows.filter(isMissingScore).length;
      var tableRows = gradeRows.querySelectorAll('tr[data-no]');
      rows.forEach(function (row, index) {
        var tr = tableRows[index];
        var input = $('input', tr);
        var status = $('.workspace-row-status', tr);
        var error = errors.get(row.no);
        var state = error ? 'invalid' : isMissingScore(row) ? 'missing' :
          (row.value !== saved.get(row.studentId) || stagedComponents.has(row.studentId)) ? 'pending' :
          row.examSource ? 'exam' : 'entered';
        tr.dataset.entryState = state;
        status.textContent = ({invalid:'格式错误', missing:'未录入', pending:'待暂存', exam:'教务已核定', entered:g.status === 'confirmed' ? '已公布' : '已暂存'})[state];
        status.title = error || '';
        if (error) input.setAttribute('aria-invalid', 'true');
        else input.removeAttribute('aria-invalid');
      });
      missingLink.hidden = !g?.sheetId || !missing;
      missingLink.title = '定位 ' + missing + ' 名未录入学生';
      missingLink.disabled = busy;
      btnConfirm.disabled = !gradeEditable || !!missing;
      btnConfirm.title = gradeEditable && missing ? confirmHint.textContent : '';
      if (btnConfirm.title) btnConfirm.setAttribute('aria-describedby', confirmHint.id);
      else btnConfirm.removeAttribute('aria-describedby');
      return missing;
    }

    function updateSaveStatus() {
      var g = currentGroup();
      var rows = collectRows();
      var dirty = isDirty(rows);
      var missing = updateGradeProgress(rows, g);
      btnSave.disabled = !gradeEditable || !dirty;
      var feedback = busy ? '正在保存…' : dirty ? '有修改未暂存' :
        course?.archivedAt ? '课程已归档' : g?.correctionPending ? '等待教务审批' :
        g?.status === 'confirmed' ? '已公布 · 只读' : !g?.sheetId ? '尚未建单' :
        !gradeEditable ? '已截止 · 只读' : lastSaved ? '已暂存 ' + lastSaved : '';
      if (missing && g?.sheetId && !busy) {
        feedback = (feedback ? feedback + ' · ' : '') + '还有 ' + missing + ' 人未录入';
      }
      saveStatus.textContent = feedback || '已全部录入';
      saveStatus.classList.toggle('is-dirty', dirty);
    }

    missingLink.addEventListener('click', function () {
      setWorkspaceView(false);
      gradeSearch.value = '';
      keyword = '';
      gradeMode.value = 'missing';
      gradePager.reset();
      applyFilter();
      var first = Array.from(gradeRows.querySelectorAll('tr[data-entry-state="missing"]')).find(function (row) {
        return row.style.display !== 'none';
      });
      if (first) $('input', first).focus();
    });

    function guardChanges(next) {
      if (busy) { toast('正在保存，请稍候', 'warning'); return; }
      if (!isDirty()) { next(); return; }
      showModal({
        title: '当前成绩尚未保存',
        sub: '继续操作前，请选择如何处理本班的修改。',
        buttons: [
          { text: '取消' },
          { text: '放弃修改', danger: true, onClick: function () { paintSheet(); next(); } },
          { text: '保存后继续', primary: true, onClick: function () {
            var rows = collectRows();
            if (localErrors(rows).length) { submit('save'); return; }
            sendWrite('save', currentGroup(), rows, next);
          } }
        ]
      });
    }

    gradeRows.addEventListener('input', function (event) {
      var id = Number(event.target.dataset.studentId);
      var pending = stagedComponents.get(id);
      if (pending && event.target.value.trim() !== pending.value) {
        stagedComponents.delete(id);
        if (!Array.from(stagedComponents.values()).some(function (row) { return row.components.usualWeight === stagedWeight; })) {
          stagedWeight = null;
        }
      }
      updateSaveStatus();
    });
    window.addEventListener('beforeunload', function (e) {
      if (isDirty() || busy) { e.preventDefault(); e.returnValue = ''; }
    });
    document.addEventListener('click', function (e) {
      var link = e.target.closest ? e.target.closest('a[href]') : null;
      if (!link || link.getAttribute('href').charAt(0) === '#' || link.target === '_blank' ||
          e.ctrlKey || e.metaKey || e.shiftKey || e.altKey || (!isDirty() && !busy)) return;
      e.preventDefault();
      e.stopImmediatePropagation();
      guardChanges(function () { link.click(); });
    }, true);

    function collectRows() {
      var inputs = gradeRows.querySelectorAll('input[data-student-id]');
      var rows = [];
      for (var i = 0; i < inputs.length; i++) {
        var el = inputs[i];
        var tr = el.closest ? el.closest('tr') : null;
        rows.push({
          studentId: Number(el.getAttribute('data-student-id')),
          no: tr ? (tr.getAttribute('data-no') || '') : '',
          name: tr ? (tr.getAttribute('data-name') || '') : '',
          examSource: tr?.dataset.examSource,
          value: el.value.trim()
        });
      }
      return rows;
    }

    /**
     * 本地先按同一套口径过一遍，能当场指出来就不必跑一趟请求。
     * 服务端仍会再校验一次——本地校验是体验，不是防线。
     */
    function localErrors(rows) {
      var max = Number(course.maxScore);
      var decimals = course.decimalPlaces;
      var errors = [];
      var group = currentGroup();
      var stored = new Map((group && group.rows || []).map(function (row) {
        return [row.studentId, row.score];
      }));

      rows.forEach(function (r) {
        if (r.value === '') return;   // 未录入是合法状态，暂存允许

        if (/^-/.test(r.value)) {
          errors.push({ name: r.name, no: r.no, value: r.value, reason: '分数不能为负数' });
          return;
        }
        // 先去掉末尾的零，"59.90" 与 "59.9" 应当按同一位小数处理，
        // 否则库里读出来的两位小数会让教师什么都没改也被拒
        var text = r.value.indexOf('.') >= 0 ? r.value.replace(/0+$/, '').replace(/\.$/, '') : r.value;
        if (!/^\d+(\.\d+)?$/.test(text)) {
          errors.push({ name: r.name, no: r.no, value: r.value, reason: '只能填数字' });
          return;
        }
        if (Number(text) > max) {
          errors.push({ name: r.name, no: r.no, value: r.value, reason: '超过 ' + fmtScore(max) + ' 分上限' });
          return;
        }
        var dot = text.indexOf('.');
        var scale = dot < 0 ? 0 : text.length - dot - 1;
        var oldScore = stored.get(r.studentId);
        var unchanged = oldScore != null && text.replace(/^0+(?=\d)/, '') === fmtScore(oldScore);
        if (!unchanged && scale > decimals) {
          errors.push({
            name: r.name, no: r.no, value: r.value,
            reason: decimals === 0 ? '只能填整数' : '最多保留 ' + decimals + ' 位小数'
          });
        }
      });
      return errors;
    }

    function errorItems(errors) {
      return errors.map(function (e) {
        var who = e.displayName || e.name || '';
        var no = e.studentNo || e.no || '';
        var value = e.value;
        return '<div class="m-item"><div class="m-who">' + esc(who) +
          (no ? '（' + esc(no) + '）' : '') +
          (value !== undefined && value !== null && value !== '' ? '　' + esc(value) : '') +
          '</div><div class="m-why">' + esc(e.reason) + '</div></div>';
      }).join('');
    }

    function unsavedConflictInputs(group, rows, submitted) {
      var saved = new Map((group.rows || []).map(function (row) {
        return [row.studentId, fmtScore(row.score)];
      }));
      var pendingParts = new Map(submitted.map(function (row) { return [row.studentId, row.components]; }));
      var changes = [];
      rows.forEach(function (row) {
        var previous = saved.get(row.studentId) ?? '';
        var components = pendingParts.get(row.studentId);
        var changed = row.value !== previous &&
          (row.value === '' || previous === '' || Number(row.value) !== Number(previous));
        if (changed || components) {
          changes.push({ studentId: row.studentId, no: row.no, name: row.name, value: row.value, components: components });
        }
      });
      return changes;
    }

    function renderConflictTable(rows, currentRows) {
      var latest = currentRows && new Map(currentRows.map(function (row) {
        return [row.studentId, fmtScore(row.score)];
      }));
      function componentText(components) {
        if (!components) return '';
        var parts = components.parts || [
          { name: '平时成绩', score: components.usualScore, weight: components.usualWeight },
          { name: '期末成绩', score: components.examScore, weight: 100 - components.usualWeight }
        ];
        return '<div class="cell-sub">' + parts.map(function (part) {
          return esc(part.name + ' ' + (part.score ?? '未录入') + '（' + part.weight + '%）');
        }).join(' · ') + '</div>';
      }
      return '<div class="table-scroll conflict-input-table" role="region" aria-label="未保存的成绩" tabindex="0">' +
        '<table class="table"><thead><tr><th scope="col">学生</th><th scope="col">未保存的输入</th>' +
        (latest ? '<th scope="col">最新已保存成绩</th>' : '') + '</tr></thead><tbody>' +
        rows.map(function (row) {
          var current = latest?.get(row.studentId);
          return '<tr><td>' + esc(row.name) + '<div class="cell-sub">' + esc(row.no) + '</div></td><td>' +
            esc(row.value === '' ? '清空成绩' : row.value) + componentText(row.components) + '</td>' +
            (latest ? '<td>' + esc(current === undefined ? '已不在本班' : current || '未录入') + '</td>' : '') + '</tr>';
        }).join('') + '</tbody></table></div>';
    }

    function paintConflictInputs(group) {
      var rows = conflictInputsBySheet.get(group?.sheetId);
      conflictTable.innerHTML = rows ? renderConflictTable(rows, group.rows || []) : '';
      conflictPanel.hidden = !rows;
    }

    /** 用服务端返回的最新值重绘，输入框里的内容以库里为准 */
    function applyState(g, state) {
      g.status = state.status;
      g.version = state.version;
      g.memberCount = state.memberCount;
      g.enteredCount = state.enteredCount;
      if (Object.prototype.hasOwnProperty.call(state, 'confirmedAt')) g.confirmedAt = state.confirmedAt;
      if (state.usualWeight != null) course.usualWeight = state.usualWeight;
      if (state.rows && state.rows.length) {
        var byId = new Map(state.rows.map(function (row) { return [row.studentId, row]; }));
        (g.rows || []).forEach(function (row) {
          var saved = byId.get(row.studentId);
          if (saved) {
            row.score = saved.score;
            row.components = saved.components;
          }
        });
      }
      // 教学班进度显示服务端返回的已保存人数。
      paintMembers();
      paintTabs();
      paintSheet();
    }

    function reloadGroup(keepClassId, conflict) {
      if (isDirty()) {
        showModal({
          title: '重新读取将覆盖未保存的修改',
          sub: conflict ? '输入框将显示最新成绩，暂存冲突前的输入会留在清单中供核对。' :
            '可取消并先复制当前输入，或放弃修改后读取最新成绩。',
          buttons: [
            { text: '取消' },
            { text: '放弃修改并刷新', danger: true, primary: true, onClick: function () {
              if (!conflict) paintSheet();
              fetchGroup(keepClassId, conflict);
            } }
          ]
        });
        return;
      }
      fetchGroup(keepClassId, conflict);
    }

    function fetchGroup(keepClassId, conflict) {
      if (conflict) {
        busy = true;
        setEditable(false);
        saveStatus.textContent = '正在读取最新成绩…';
      }
      API.get('courses/' + course.id).then(function (data) {
        if (conflict) {
          busy = false;
          conflictInputsBySheet.set(conflict.sheetId, conflict.rows);
        }
        course = data || {};
        groups = course.sheets || [];
        paintCourseAvailability();

        // 移出最后一名成员后，后端会连空分组一起清掉；这时要退回无成员空态，
        // 否则两栏会停在一个没有分组、也没有成绩单的界面上
        if (!groups.length) {
          currentClassId = null;
          showEmpty();
          return;
        }
        showBody();

        var found = null;
        for (var i = 0; i < groups.length; i++) {
          if (groups[i].classId === keepClassId) found = groups[i];
        }
        currentClassId = found ? found.classId : groups[0].classId;
        paintMembers();
        paintTabs();
        paintSheet();
        if (conflict && found?.sheetId === conflict.sheetId) conflictTitle.focus();
      }).catch(function (err) {
        if (!conflict) {
          window.location.reload();
          return;
        }
        busy = false;
        var group = currentGroup();
        setEditable(!!group && group.sheetId !== 0 && group.status !== 'confirmed');
        if (err.code !== 'UNAUTHORIZED' && err.code !== 'PWD_CHANGE_REQUIRED') {
          showModal({
            title: '读取最新成绩失败',
            sub: '当前输入已保留，可以重试读取。',
            buttons: [
              { text: '返回录入' },
              { text: '重试读取', primary: true, onClick: function () { fetchGroup(keepClassId, conflict); } }
            ]
          });
        }
      });
    }

    function submit(action) {
      var g = currentGroup();
      if (!g || g.sheetId === 0 || busy) return;

      var rows = collectRows();
      var errors = localErrors(rows);

      if (errors.length) {
        showModal({
          title: action === 'confirm' ? '无法确认成绩单' : '暂存未成功',
          sub: '以下填写不合法，本笔成绩单未保存其中任何一部分：',
          body: errorItems(errors) +
            '<p class="m-foot">0 与 ' + fmtScore(course.maxScore) + ' 均为合法分数；' +
            '不合法的填写已保留在输入框内，请修正后重新' +
            (action === 'confirm' ? '确认' : '暂存') + '。</p>',
          buttons: [{ text: '知道了', primary: true }]
        });
        return;
      }

      if (action === 'confirm') {
        var missing = rows.filter(isMissingScore);
        if (missing.length) {
          showModal({
            title: '无法确认成绩单',
            sub: g.className + ' · ' + (course.name || '') + ' 校验未通过：',
            body: errorItems(missing.map(function (r) {
              return { name: r.name, no: r.no, reason: '成绩未录入，不能确认' };
            })) +
              '<p class="m-foot">存在未录入或非法的成绩，本班不公布；请补齐或修正后重新发起确认。' +
              '同一课程其他班不受本次拒绝影响，可单独确认。</p>',
            buttons: [{ text: '知道了', primary: true }]
          });
          return;
        }
        if (course.registrarId && g.confirmedAt) showCorrectionPreview(g, rows);
        else showConfirmDialog(g, rows);
        return;
      }

      sendWrite('save', g, rows);
    }

    function showConfirmDialog(g, rows) {
      var publicationNote = g.publicationNote || '';
      var total = rows.length;
      var decimals = course.decimalPlaces;
      showModal({
        title: '最终确认成绩单',
        sub: AcademicTerm.offeringName(course) + ' · ' + g.className + ' · 共 ' + total + ' 人',
        body:
          '<div class="m-box m-ok">已通过校验：' + total + ' / ' + total + ' 人成绩合法齐备<br>' +
            '0 与 ' + fmtScore(course.maxScore) + ' 均为合法分数；' +
            (decimals === 0 ? '只能填整数' : '小数不超过 ' + decimals + ' 位') + '</div>' +
          '<div class="m-box m-warn">将保存当前填写并公布本班成绩，确认后成绩单锁定；如需改分须先解锁并重新确认。' +
            '本班学生刷新后将看到本人的最终分数。请再次确认。' +
            '同一课程其他班保持原有状态。</div>' +
          '<div class="publication-note-field"><label for="publicationNote">面向学生的公布说明</label>' +
          '<textarea class="input" id="publicationNote" maxlength="500" rows="3" placeholder="重新公布涉及改分时必填，请说明更正原因">' + esc(publicationNote) + '</textarea>' +
          '<p class="insight-note">本班学生可见，请勿填写他人的成绩或个人信息。最多 500 字。</p></div>' +
          '<p class="m-foot">确认动作按成绩单整体生效，只锁本班，不锁其他班。</p>',
        buttons: [
          { text: '取消' },
          { text: '确认公布', danger: true, primary: true, onClick: function () { sendWrite('confirm', g, rows, null, publicationNote); } }
        ]
      });
      $('#publicationNote').addEventListener('input', function () { publicationNote = this.value; g.publicationNote = this.value; });
    }

    function gradePayload(g, rows) {
      var payload = rows.map(function (row) {
        var item = { studentId: row.studentId, score: row.value };
        var pending = stagedComponents.get(row.studentId);
        if (pending && pending.value === row.value) item.components = pending.components;
        return item;
      });
      var body = { version: g.version, rows: payload };
      if (stagedWeight !== null && payload.some(function (row) {
        return row.components && row.components.usualWeight === stagedWeight;
      })) body.usualWeight = stagedWeight;

      return body;
    }

    function sendWrite(action, g, rows, afterSave, publicationNote) {
      busy = true;
      updateSaveStatus();
      setEditable(false);
      var trigger = action === 'confirm' ? btnConfirm : btnSave;
      trigger.setAttribute('aria-busy', 'true');
      var body = gradePayload(g, rows);
      var path = 'sheets/' + g.sheetId;
      if (action === 'confirm') body.publicationNote = publicationNote || '';
      var req = action === 'confirm' ? API.post(path + '/confirm', body) : API.put(path, body);

      var succeeded = false;
      return req.finally(function () { trigger.removeAttribute('aria-busy'); }).then(function (state) {
        succeeded = true;
        if (action === 'confirm') g.publicationNote = '';
        lastSaved = new Date().toLocaleTimeString('zh-CN', { hour12: false });
        applyState(g, state);
        toast(action === 'confirm'
          ? '已最终确认 · 本班学生现在可以看到自己的分数'
          : '已暂存 · ' + state.enteredCount + ' / ' + state.memberCount + ' 人');
      }).catch(function (err) {
        if (err.code === 'UNAUTHORIZED' || err.code === 'PWD_CHANGE_REQUIRED') return;
        var unsaved = action === 'save' && err.code === 'VERSION_CONFLICT' ?
          unsavedConflictInputs(g, rows, body.rows) : [];
        handleWriteError(err, action, g, unsaved);
      }).then(function () {
        busy = false;
        var cur = currentGroup();
        setEditable(!!cur && cur.sheetId !== 0 && cur.status !== 'confirmed');
        updateSaveStatus();
        if (succeeded && afterSave) afterSave();
      });
    }

    function updateCorrectionStatus(g, items) {
      g.correctionsLoaded = true;
      g.correctionPending = items.some(function (item) { return item.status === 'pending'; });
      if (currentGroup() === g && !busy) setEditable(g.sheetId !== 0 && g.status !== 'confirmed');
    }

    function openCorrections(g) {
      API.get('sheets/' + g.sheetId + '/correction-requests').then(function (items) {
        updateCorrectionStatus(g, items);
        var labels = {pending:'待审批', approved:'已批准并公布', rejected:'已驳回'};
        showModal({
          title: '更正审批进度',
          sub: AcademicTerm.offeringName(course) + ' · ' + g.className,
          body: items.map(function (item) {
            return '<div class="m-box"><strong>' + esc(labels[item.status]) + '</strong> · ' + esc(item.submittedAt) +
              '<p>' + esc(item.reason) + '</p>' + (item.reviewNote ? '<p>审批意见：' + esc(item.reviewNote) + '</p>' : '') +
              '</div>';
          }).join('') || '<p class="m-foot">本班暂无更正申请。</p>',
          buttons: [{text:'关闭',primary:true}]
        });
      }).catch(function (err) { toast(err.message, 'error'); });
    }

    function changeSummary(item) {
      var delta = Number(item.after) - Number(item.before);
      var change = item.before == null || item.after == null || !Number.isFinite(delta)
        ? '总评变更' : delta === 0 ? '总评不变' :
          (delta > 0 ? '提高 ' : '降低 ') + Math.abs(delta).toFixed(course.decimalPlaces) + ' 分';
      return '<article class="change-summary"><header><strong>' + esc(item.name) + '</strong> ' +
        esc(item.studentNo) + '<b>' + change + '</b></header><div>' +
        '<section>原正式成绩<strong>' + esc(item.before ?? '—') + '</strong>' + esc(item.beforeParts || '') +
        '</section><span aria-hidden="true">→</span><section>申请更正<strong>' +
        esc(item.after ?? '—') + '</strong>' + esc(item.afterParts || '') + '</section></div></article>';
    }

    function showCorrectionPreview(g, rows) {
      var body = gradePayload(g, rows);
      var path = 'sheets/' + g.sheetId;
      busy = true;
      setEditable(false);
      API.post(path + '/correction-preview', body).then(function (changes) {
        if (!changes.length) { toast('与上次公布的成绩及分项一致。'); return; }
        var note = g.publicationNote || '';
        showModal({
          title: '提交成绩更正审批',
          sub: AcademicTerm.offeringName(course) + ' · ' + g.className + ' · ' + changes.length + ' 条待提交',
          cls: 'correction-preview',
          body: '<div class="change-list">' + changes.map(changeSummary).join('') +
            '</div><label class="publication-note-field" for="correctionNote">更正原因（供教务审批）</label>' +
            '<textarea class="input" id="correctionNote" maxlength="500" rows="3">' + esc(note) + '</textarea>' +
            '<p class="m-foot">审批期间学生仍看到原正式成绩。教务批准后公布更正。学生可见说明由教务单独填写。</p>',
          buttons: [
            {text:'取消'},
            {text:'提交教务审批', danger: true,primary:true,onClick:function () {
              body.publicationNote = note.trim();
              if (!body.publicationNote) {
                showModal({title:'请填写更正原因',buttons:[{text:'返回',onClick:function () { showCorrectionPreview(g, rows); }}]});
                return;
              }
              busy = true;
              setEditable(false);
              API.post(path + '/correction-requests', body).then(function () {
                g.correctionsLoaded = true;
                g.correctionPending = true;
                g.publicationNote = '';
                busy = false;
                paintSheet();
                toast('已提交教务审批，可查看更正审批进度。');
              }).catch(function (err) { handleWriteError(err, 'confirm', g); }).then(function () {
                busy = false;
                setEditable(g.sheetId !== 0 && g.status !== 'confirmed');
              });
            }}
          ]
        });
        $('#correctionNote').addEventListener('input', function () { note = this.value; g.publicationNote = note; });
      }).catch(function (err) { handleWriteError(err, 'confirm', g); }).then(function () {
        busy = false;
        setEditable(g.sheetId !== 0 && g.status !== 'confirmed');
      });
    }

    function handleWriteError(err, action, g, unsaved) {
      var verb = action === 'confirm' ? '确认' : '暂存';

      if (err.code === 'INVALID_SCORES') {
        var errors = (err.data && err.data.errors) || [];
        showModal({
          title: action === 'confirm' ? '无法确认成绩单' : '暂存未成功',
          sub: '以下填写不合法，本笔成绩单未保存其中任何一部分：',
          body: errorItems(errors) +
            '<p class="m-foot">0 与 ' + fmtScore(course.maxScore) + ' 均为合法分数；' +
            '不合法的填写已保留在输入框内，请修正后重新' + verb + '。</p>',
          buttons: [{ text: '知道了', primary: true }]
        });
        return;
      }

      if (err.code === 'INCOMPLETE_SHEET') {
        var missing = (err.data && err.data.missing) || [];
        showModal({
          title: '无法确认成绩单',
          sub: g.className + ' · ' + (course.name || '') + ' 校验未通过：',
          body: errorItems(missing.map(function (name) {
            return { name: name, reason: '成绩未录入，不能确认' };
          })) +
            '<p class="m-foot">存在未录入或非法的成绩，本班不公布；请补齐或修正后重新发起确认。' +
            '同一课程其他班不受本次拒绝影响，可单独确认。</p>',
          buttons: [{ text: '知道了', primary: true }]
        });
        return;
      }

      if (err.code === 'VERSION_CONFLICT') {
        var conflict = unsaved?.length ? { sheetId: g.sheetId, rows: unsaved } : null;
        showModal({
          title: '保存未成功：数据已有更新',
          wide: !!conflict,
          body:
            '<div class="m-box m-warn">本成绩单已被其他窗口更新，为避免覆盖他人已保存的结果，' +
              '本次按旧版本的' + verb + '被拒绝，没有保存任何内容。' +
              '您刚填的内容保留在输入框内，不会被清除。</div>' +
            (conflict ? renderConflictTable(conflict.rows) +
              '<p class="m-foot">读取最新成绩后，清单会留在本班成绩单上供核对。</p>' :
              '<p class="m-foot">可查看最新值，核对后自行决定是否重新' + verb + '；' +
              '不自动合并，也不自动覆盖。若该成绩单已被其他窗口最终确认，再次暂存或确认均会被拒绝。</p>'),
          buttons: [
            { text: '知道了' },
            { text: '查看最新值', primary: true, onClick: function () { reloadGroup(g.classId, conflict); } }
          ]
        });
        return;
      }

      if (err.code === 'SHEET_LOCKED') {
        showModal({
          title: '无法保存：成绩单已确认',
          body: '<div class="m-box m-warn">该成绩单已被最终确认，处于只读状态，' +
            '需要修改请先解锁。本次操作没有保存任何内容。</div>',
          buttons: [{ text: '知道了', primary: true, onClick: function () { reloadGroup(g.classId); } }]
        });
        return;
      }

      showModal({
        title: verb + '未成功',
        body: '<div class="m-box m-warn">' + esc(err.message) + '</div>',
        buttons: [{ text: '知道了', primary: true }]
      });
    }

    /* ------------------------------------------- 变更历史与解锁（S31 / S32） */

    // 动作是服务端存的事实，"录分/修改/清空"这类中文只放在界面：
    // 改文案不必回头动服务端，也不会让日志表里的枚举跟着漂。
    var ACTION_LABEL = {
      stage: '录分', update: '修改', clear: '清空',
      confirm: '最终确认', unlock: '解锁', setting: '改口径'
    };
    var STATE_LABEL = { draft: '未确认', confirmed: '已确认' };

    /** 整单级动作比的是状态，学生级动作比的是分数——两者都要显示成"旧 → 新" */
    function isStateAction(action) {
      return action === 'confirm' || action === 'unlock';
    }

    function changeText(e) {
      if (e.action === 'unlock') return '已确认 → 更正中';
      if (e.action === 'confirm') return '待确认 → 已确认';
      if (e.action === 'setting') return (e.oldValue || '—') + ' → ' + (e.newValue || '—');
      if (isStateAction(e.action)) {
        return (STATE_LABEL[e.oldValue] || e.oldValue || '—') + ' → ' +
          (STATE_LABEL[e.newValue] || e.newValue || '—');
      }
      // 未录入在库里是 NULL，直接留白会被当成"记录坏了"
      var before = e.oldValue === null || e.oldValue === undefined ? '未录入' : fmtScore(e.oldValue);
      var after = e.newValue === null || e.newValue === undefined ? '未录入' : fmtScore(e.newValue);
      return (e.studentName ? e.studentName + '：' : '') + before + ' → ' + after;
    }

    var HISTORY_NOTE =
      '<div class="m-box m-info">录分、修改、清空、解锁改分、最终确认与改口径均记录操作人、时间、动作、旧值新值；' +
      '历史全量保留，本期不做清理；学生与其他教师不可见（BR17、BR18）。</div>' +
      '<p class="m-foot">按时间倒序排列，最新变更在最上方。</p>';

    function openHistory(g) {
      showModal({
        title: '成绩变更历史',
        sub: g.className + ' · ' + (course.name || '') + ' · 按时间倒序 · 仅教师本人可查',
        wide: true,
        body: '<div id="historyBody">' + memberHint('正在读取变更记录…') + '</div>',
        buttons: [{ text: '关闭', primary: true }]
      });

      var box = document.querySelector('#historyBody');
      var pages = [];

      function renderPage(index) {
        var page = pages[index];
        var entries = page.items;
        var table = entries.length ? '<div class="table-scroll"><table class="h-table"><thead><tr>' +
          '<th>时间</th><th>操作人</th><th>动作</th><th>变更（旧值 → 新值）</th>' +
          '</tr></thead><tbody>' + entries.map(function (e) {
            return '<tr><td class="h-time mono">' + esc(e.createdAt) + '</td>' +
              '<td>' + esc(e.operatorName) + '</td>' +
              '<td><span class="h-act">' + esc(ACTION_LABEL[e.action] || e.action) + '</span></td>' +
              '<td>' + esc(changeText(e)) +
                (e.reason ? '<div class="cell-sub">' + esc(e.reason) + '</div>' : '') + '</td></tr>';
          }).join('') + '</tbody></table></div>' : memberHint('这张成绩单还没有变更记录。');

        box.innerHTML = table + (entries.length ? '<div class="t-foot">' +
          '<span role="status">第 ' + (index + 1) + ' 页 · 本页 ' + entries.length + ' 条</span>' +
          '<div class="pager">' + pageButton(index - 1, '上一页', index === 0) +
          pageButton(index + 1, '下一页', !page.nextBefore) + '</div></div>' : '') + HISTORY_NOTE;
      }

      function pageButton(index, label, disabled) {
        return '<button type="button" class="btn btn-ghost btn-sm" data-history-page="' + index +
          '"' + (disabled ? ' disabled' : '') + '>' + label + '</button>';
      }

      function loadPage(index) {
        if (pages[index]) { renderPage(index); return; }
        box.innerHTML = memberHint('正在读取变更记录…');
        var before = index ? pages[index - 1].nextBefore : null;
        API.get('sheets/' + g.sheetId + '/history', { limit: 25, before: before }).then(function (page) {
          if (!box.isConnected) return;
          pages[index] = page;
          renderPage(index);
        }).catch(function (err) {
          if (!box.isConnected || err.code === 'UNAUTHORIZED' || err.code === 'PWD_CHANGE_REQUIRED') return;
          box.innerHTML = memberHint('变更历史读取失败：' + err.message) + '<div class="pager">' +
            (index ? pageButton(index - 1, '上一页', false) : '') + pageButton(index, '重试', false) + '</div>';
        });
      }

      box.addEventListener('click', function (e) {
        var button = e.target.closest('[data-history-page]');
        if (button) loadPage(Number(button.dataset.historyPage));
      });
      loadPage(0);
    }

    function openCreate(g) {
      showModal({
        title: '建立成绩单',
        sub: g.className + ' · ' + (course.name || '') + ' · 共 ' + g.memberCount + ' 人',
        // 与变更历史、解锁两个弹窗同宽，这组弹窗的文字量都在两三行，400px 下断句太碎
        wide: true,
        body:
          '<div class="m-box m-info">建立后按本班当前 ' + g.memberCount + ' 名成员生成空白成绩，' +
            '全部显示为未录入，随后可逐条录入并暂存。建单本身不改动任何分数，也不计入变更历史。</div>' +
          '<p class="m-foot">一个分组只能有一张成绩单；同一课程的其他班各自独立建单，互不影响。</p>',
        buttons: [
          { text: '取消' },
          { text: '建立成绩单', primary: true, onClick: function () { sendCreate(g); } }
        ]
      });
    }

    function sendCreate(g) {
      busy = true;

      API.post('courses/' + course.id + '/sheets', { classId: g.classId })
        .then(function () {
          // 建单后分组本身变了（sheetId 从 0 变成真实 id，状态区按钮也要换一套），
          // 所以整份课程重取一次，不做局部拼接
          reloadGroup(g.classId);
          toast('已建立成绩单 · 可以开始录分');
        })
        .catch(function (err) {
          if (err.code === 'UNAUTHORIZED' || err.code === 'PWD_CHANGE_REQUIRED') return;

          // 已有单（多半是另一个窗口刚建过）要把最新状态取回来，否则页面还停在"未建单"
          var refresh = err.code === 'SHEET_EXISTS';
          showModal({
            title: '建立成绩单未成功',
            body: '<div class="m-box m-warn">' + esc(err.message) + '</div>',
            buttons: [{
              text: '知道了', primary: true,
              onClick: refresh ? function () { reloadGroup(g.classId); } : null
            }]
          });
        })
        .then(function () { busy = false; });
    }

    function openUnlock(g) {
      var when = g.confirmedAt ? g.confirmedAt + ' 已确认' : '当前已确认';
      showModal({
        title: '解锁改分确认',
        sub: g.className + ' · ' + (course.name || '') + ' · 共 ' + g.memberCount + ' 人 · ' + when,
        // 两段说明都是长句，400px 下会挤成二十来字一行，放宽到与历史弹窗一致
        wide: true,
        body:
          '<div class="m-box m-warn">解锁后本班成绩单恢复可编辑，可重新录分、暂存，并再次最终确认；' +
            '重新确认前，学生端仍显示原最终分数，不提前泄露新值；' +
            '解锁不是取消确认，只是把本单转为更正中状态，由本人发起并二次确认。</div>' +
          '<div class="m-box m-info">解锁与后续每次成绩变更都记录操作人、时间、动作、旧值新值；' +
            '仅教师本人可在变更历史查看，学生与其他教师不可见（BR17、BR18、BR19）。</div>' +
          '<p class="m-foot">确认动作只影响本班；同一课程其他班仍按原状态，不受本次解锁影响。</p>',
        buttons: [
          { text: '取消' },
          { text: '确认解锁', danger: true, primary: true, onClick: function () { sendUnlock(g); } }
        ]
      });
    }

    function sendUnlock(g) {
      busy = true;

      API.post('sheets/' + g.sheetId + '/unlock', { version: g.version })
        .then(function (state) {
          applyState(g, state);
          toast('已解锁 · 可重新录分；重新确认前学生仍看到原分数');
        })
        .catch(function (err) {
          if (err.code === 'UNAUTHORIZED' || err.code === 'PWD_CHANGE_REQUIRED') return;

          // 版本冲突与"已经解锁过了"都要把最新状态取回来，
          // 否则按钮和状态标签还停在旧样子，看着像没反应
          var refresh = err.code === 'VERSION_CONFLICT' || err.code === 'SHEET_NOT_LOCKED';
          showModal({
            title: '解锁未成功',
            body: '<div class="m-box m-warn">' + esc(err.message) + '</div>',
            buttons: [{
              text: '知道了', primary: true,
              onClick: refresh ? function () { reloadGroup(g.classId); } : null
            }]
          });
        })
        .then(function () {
          busy = false;
          var cur = currentGroup();
          setEditable(!!cur && cur.sheetId !== 0 && cur.status !== 'confirmed');
        });
    }

    var leaderboardBusy = false;

    function leaderboardButtonText(group) {
      return group.leaderboardVisible ? '成绩榜 · 已开放' : '成绩榜 · 已关闭';
    }

    function openLeaderboardSetting(group) {
      if (leaderboardBusy) return;
      var opening = !group.leaderboardVisible;
      showModal({
        title: opening ? '开放班级实名成绩榜' : '关闭班级实名成绩榜',
        sub: group.className + ' · ' + course.name,
        body: '<div class="m-box m-info">' + (opening
          ? '本班已公布成绩的选课学生可看到榜上的姓名、成绩和名次。开放前请先向本班学生说明。'
          : '关闭后本班学生只能查看自己的名次。') + '</div>',
        buttons: [
          { text: '取消' },
          { text: opening ? '确认开放' : '确认关闭', primary: true, onClick: function () {
            leaderboardBusy = true;
            API.put('sheets/' + group.sheetId + '/leaderboard', { visible: opening }).then(function (state) {
              var latest = groups.find(function (item) { return item.sheetId === group.sheetId; });
              if (latest) latest.leaderboardVisible = state.visible;
              var button = sheetStatus.querySelector('[data-sheet-act="leaderboard"]');
              if (button && latest && latest === currentGroup()) button.textContent = leaderboardButtonText(latest);
              toast(state.visible ? '已开放本班成绩榜' : '已关闭本班成绩榜');
            }).catch(function (err) {
              if (err.code !== 'UNAUTHORIZED' && err.code !== 'PWD_CHANGE_REQUIRED') toast(err.message, 'error');
            }).finally(function () { leaderboardBusy = false; });
          } }
        ]
      });
    }

    if (sheetStatus) {
      function closeRecords(event) {
        var menu = sheetStatus.querySelector('details[open]');
        if (!menu) return;
        if (event.key === 'Escape') {
          menu.open = false;
          menu.querySelector('summary').focus();
        } else if (event.type === 'click' && !menu.contains(event.target)) {
          menu.open = false;
        }
      }
      document.addEventListener('click', closeRecords);
      document.addEventListener('keydown', closeRecords);
      // 状态区每次重绘都会换掉里面的按钮，所以用委托绑定一次，
      // 不必在每次 paintSheet 之后重新挂监听（那样很容易漏掉某条路径）
      sheetStatus.addEventListener('click', function (e) {
        var btn = e.target.closest ? e.target.closest('[data-sheet-act]') : null;
        if (!btn) return;
        var g = currentGroup();
        if (!g || busy) return;
        var act = btn.getAttribute('data-sheet-act');
        var records = btn.closest('.workspace-records');
        if (records) records.open = false;
        // 建单是唯一一个"还没有成绩单"时也要能点的动作，所以不能先挡 sheetId === 0
        if (act === 'create') {
          openCreate(g);
          return;
        }
        if (g.sheetId === 0) return;
        if (act === 'history') openHistory(g);
        if (act === 'corrections') openCorrections(g);
        if (act === 'exams') ExamAssessments.open({sheetId:g.sheetId,title:g.className + ' · 考试记录',office:false});
        if (act === 'publications' && openPublications) openPublications(g);
        if (act === 'leaderboard') openLeaderboardSetting(g);
        if (act === 'unlock') openUnlock(g);
      });
    }

    if (btnSave) {
      btnSave.addEventListener('click', function () { submit('save'); });
    }
    if (btnConfirm) {
      btnConfirm.addEventListener('click', function () { submit('confirm'); });
    }
    if (btnAddBatch) {
      btnAddBatch.addEventListener('click', function () {
        if (busy) return;
        guardChanges(openBatchJoin);
      });
    }

    if (btnAddOne) {
      btnAddOne.addEventListener('click', function () {
        if (busy) return;
        guardChanges(openOneJoin);
      });
    }
    document.addEventListener('keydown', function (e) {
      if (e.key === 'Escape') closeModal();
    });


    function selectGroup(classId) {
      guardChanges(function () { switchGroup(classId); });
    }

    function switchGroup(classId) {
      currentClassId = classId;
      lastSaved = '';
      paintMembers();
      paintTabs();
      paintSheet();

      // 把当前分组记到地址栏，刷新后还停在同一个班；用 replaceState 不制造历史记录，
      // 否则点几个班之后"后退"要按好几次才回得去课程列表。
      if (window.history && window.history.replaceState) {
        var q = '?course=' + course.id + '&group=' + classId;
        window.history.replaceState(null, '', 'workspace.html' + q);
      }
    }

    if (groupTabs) {
      groupTabs.addEventListener('click', function (e) {
        var btn = e.target.closest ? e.target.closest('.group-tab') : null;
        if (!btn) return;
        var id = Number(btn.getAttribute('data-class-id'));
        if (id && id !== currentClassId) selectGroup(id);
      });
    }

    classSelect.addEventListener('change', function () {
      var id = Number(classSelect.value);
      classSelect.value = String(currentClassId);
      if (id && id !== currentClassId) selectGroup(id);
    });

    if (gradeSearch) {
      gradeSearch.addEventListener('input', function () {
        keyword = this.value.trim().toLowerCase();
        gradePager.reset();
        applyFilter();
      });
    }

    /* ------------------------------------------------------------- 启动 */

    function showNoCourse() {
      nameTag.textContent = '课程工作台';
      $('#workspaceCourseSwitch').hidden = true;
      wsBody.hidden = true;
      wsFail.hidden = true;
      $('#wsNoCourse').hidden = false;
    }

    function paintCourseAvailability() {
      var archived = Boolean(course.archivedAt);
      addMemberButtons.forEach(function (button) { button.disabled = archived; });
      archiveHints.forEach(function (hint) {
        hint.textContent = archived ? '课程已归档，教务解除归档后可调整成员。' : '';
        hint.hidden = !archived;
      });
      if (entryState) {
        entryState.textContent = archived ? '已归档' :
          (course.entryDeadline ? '录分截止 ' + course.entryDeadline : '');
        entryState.hidden = !entryState.textContent;
      }
    }

    function loadCourse() {
      memberList.innerHTML = memberHint('正在加载课程…');
      gradeRows.innerHTML = rowHint('正在加载成绩单…');

      API.get('courses/' + courseId).then(function (data) {
        course = data || {};
        groups = course.sheets || [];
        paintCourseAvailability();

        // 记下这门课，侧栏「课程工作台」下次直接回到这里。
        // 放在请求成功之后写，避免把不存在或无权限的 id 记下来，越点越错。
        try { window.localStorage.setItem('gk:last-course:' + course.teacherId, String(courseId)); } catch (e) { /* 隐私模式下忽略 */ }

        if (codeTag) { codeTag.textContent = course.code || ''; codeTag.hidden = !course.code; }
        if (nameTag) nameTag.title = nameTag.textContent = course.name || '';
        breadcrumbs(course.name);
        termTag.textContent = AcademicTerm.label(course.termCode);
        termTag.hidden = false;
        if (schemeButton && window.GradeScheme) schemeButton.hidden = false;

        // 一门课刚建好、还没加人时走原型 S27 的整页空态：
        // 此时成员区与成绩区都是空的，留着只会让人以为界面没加载完
        if (!groups.length) {
          showEmpty();
          return;
        }

        showBody();

        var wanted = wantGroup ? Number(wantGroup) : null;
        var found = null;
        for (var i = 0; i < groups.length; i++) {
          if (groups[i].classId === wanted) found = groups[i];
        }
        currentClassId = found ? found.classId : groups[0].classId;

        paintMembers();
        paintTabs();
        paintSheet();
      }).catch(function (err) {
        if (err.code === 'UNAUTHORIZED' || err.code === 'PWD_CHANGE_REQUIRED') return;
        // 读不到 ≠ 没有成员：这里必须给失败态和重试，不能落成空态（S27 第 2 条）
        showFail(err);
      });
    }

    if (wsRetry) {
      wsRetry.addEventListener('click', function () {
        wsFail.hidden = true;
        breadcrumbs();
        nameTag.textContent = '正在读取…';
        openWorkspace();
      });
    }
    if (wsBack) {
      wsBack.addEventListener('click', function () {
        window.location.href = 'courses.html';
      });
    }

    // 空态里的两个入口和右上角那两个按钮是同一套逻辑，只是位置不同
    if (wsEmpty) {
      wsEmpty.addEventListener('click', function (e) {
        var hit = e.target.closest ? e.target.closest('[data-empty-add]') : null;
        if (!hit || busy) return;
        if (hit.getAttribute('data-empty-add') === 'batch') {
          openBatchJoin();
        } else {
          openOneJoin();
        }
      });
    }

    if (btnTrial && window.GradeTrial) {
      GradeTrial.mount({
        button: btnTrial,
        course: function () { return course; },
        currentGroup: currentGroup,
        rows: function (group) {
          var saved = new Map(group.rows.map(function (row) { return [row.studentId, row]; }));
          return collectRows().map(function (row) {
            var pending = stagedComponents.get(row.studentId), original = saved.get(row.studentId);
            if (pending && row.value === pending.value) row.components = pending.components;
            else if (original && row.value === fmtScore(original.score)) row.components = original.components;
            return row;
          });
        },
        weight: function () { return stagedWeight ?? course.usualWeight ?? 40; },
        canStart: function (group) { return !busy && group && group.sheetId > 0; },
        apply: function (group, version, changes, weight) {
          if (busy || currentGroup() !== group || group.version !== version || group.status === 'confirmed') {
            return '本班的成绩单状态已变化，请关闭后重新试算。';
          }
          var inputs = new Map(Array.from(gradeRows.querySelectorAll('input[data-student-id]'), function (input) {
            return [Number(input.dataset.studentId), input];
          }));
          if (changes.some(function (row) {
            var input = inputs.get(row.studentId);
            return !input || input.readOnly || input.value.trim() !== row.before;
          })) {
            return '录分框的内容已变化，请关闭后重新试算。';
          }
          var errors = localErrors(changes);
          if (errors.length) return errors[0].reason;
          changes.forEach(function (row) {
            inputs.get(row.studentId).value = row.value;
            stagedComponents.set(row.studentId, row);
          });
          if (weight !== null) stagedWeight = weight;
          applyFilter();
          updateSaveStatus();
          toast('已带入 ' + changes.length + ' 项总评，请核对后暂存');
          return '';
        }
      });
    }

    if (btnImport && window.GradeImport) {
      GradeImport.mount({
        button: btnImport,
        course: function () { return course; },
        currentGroup: currentGroup,
        canStart: function (group) {
          if (busy || !group.sheetId || group.status === 'confirmed') return false;
          if (!isDirty()) return true;
          toast('请先暂存本班已填写的成绩，再导入文件。');
          return false;
        },
        validate: localErrors,
        canSave: function (group, version) {
          return !busy && currentGroup() === group && group.version === version &&
            group.status !== 'confirmed' && !isDirty();
        },
        save: function (group, changes) {
          var changedScores = new Map(changes.map(function (row) {
            if (row.components) stagedComponents.set(row.studentId, row);
            return [String(row.studentId), row.value];
          }));
          gradeRows.querySelectorAll('input[data-student-id]').forEach(function (input) {
            var id = input.getAttribute('data-student-id');
            if (changedScores.has(id)) input.value = changedScores.get(id);
          });
          applyFilter();
          sendWrite('save', group, changes);
        }
      });
    }

    function openWorkspace() {
      if (courseId) {
        // 地址栏显式指定的课程仍由服务端校验；无权限时明确显示错误。
        loadCourse();
      } else {
        API.get('courses').then(function (courses) {
          courses = courses || [];
          if (!courses.length) { showNoCourse(); return; }
          var remembered = null;
          try { remembered = window.localStorage.getItem('gk:last-course:' + courses[0].teacherId); } catch (e) {}
          var selected = courses.find(function (c) { return String(c.id) === remembered; }) || courses[0];
          courseId = String(selected.id);
          window.history.replaceState(null, '', 'workspace.html?course=' + encodeURIComponent(courseId));
          loadCourse();
        }).catch(function (err) {
          if (err.code !== 'UNAUTHORIZED' && err.code !== 'PWD_CHANGE_REQUIRED') showFail(err);
        });
      }
    }
    openWorkspace();
  }

  /* ------------------------------------------------------------- 启动 */

  document.addEventListener('DOMContentLoaded', function () {
    var page = document.body.dataset.nav;
    if (!page) return;

    Array.prototype.forEach.call(document.querySelectorAll('.main table.table'), function (table) {
      var wrap = document.createElement('div');
      wrap.className = 'table-scroll';
      wrap.tabIndex = 0;
      wrap.setAttribute('role', 'region');
      wrap.setAttribute('aria-label', '数据表格，可横向滚动');
      table.parentNode.insertBefore(wrap, table);
      wrap.appendChild(table);
    });
    if (SHARED_PAGES.includes(page)) {
      var savedRole = '';
      try { savedRole = window.sessionStorage.getItem(NAV_ROLE_KEY); } catch (e) {}
      // 首次直达且身份未知时保留中性外壳，避免先显示学生菜单。
      document.body.dataset.role = Object.hasOwn(NAV, savedRole) ? savedRole : '';
    }
    if (!$('link[rel=icon]')) {
      var icon = document.createElement('link');
      icon.rel = 'icon';
      icon.href = 'assets/logo.svg';
      document.head.appendChild(icon);
    }
    mountShell();
    var session = syncSession();

    ({
      account: function () {
        window.initAccount(session, endSession);
      },
      classes: renderClasses,
      courses: function () { renderMyCourses(session); },
      workspace: renderWorkspace
    }[page] || function () {})();
  });

  window.APP = { breadcrumbs, approvalCount, renderNotices, updateUnread: updateUnread, ICON: ICON, subjectIcon: subjectIcon, esc: esc, chip: chip, sheetLabel: sheetLabel };
})();

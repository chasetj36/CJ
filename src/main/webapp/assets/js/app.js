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
    home: '<svg viewBox="0 0 24 24"><path d="M4 10.5 12 4l8 6.5"/><path d="M6.5 9.5V20h11V9.5"/></svg>',
    folder: '<svg viewBox="0 0 24 24"><path d="M4 7.5A1.5 1.5 0 0 1 5.5 6h4l2 2.5h7A1.5 1.5 0 0 1 20 10v8a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 18V7.5Z"/></svg>',
    book: '<svg viewBox="0 0 24 24"><path d="M5 5.5A1.5 1.5 0 0 1 6.5 4H19v14H6.5A1.5 1.5 0 0 0 5 19.5V5.5Z"/><path d="M5 19.5A1.5 1.5 0 0 1 6.5 18H19v2H6.5"/></svg>',
    layout: '<svg viewBox="0 0 24 24"><rect x="4" y="4.5" width="16" height="15" rx="2"/><path d="M4 9.5h16M10 9.5v10"/></svg>',
    user: '<svg viewBox="0 0 24 24"><circle cx="12" cy="8" r="3"/><path d="M7 19.5a5 5 0 0 1 10 0"/></svg>',
    gear: '<svg viewBox="0 0 24 24"><path d="M4 7h16M4 12h16M4 17h16"/><circle cx="9" cy="7" r="1.9"/><circle cx="15" cy="12" r="1.9"/><circle cx="9" cy="17" r="1.9"/></svg>',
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
    teacher: [
      { key: 'dashboard', href: 'dashboard.html', label: '教师看板', icon: 'home' },
      { key: 'classes', href: 'classes.html', label: '班级目录', icon: 'folder' },
      { key: 'courses', href: 'courses.html', label: '我的课程', icon: 'book' },
      { key: 'workspace', href: 'workspace.html', label: '课程工作台', icon: 'layout' },
      { key: 'affairs', href: 'affairs.html', label: '通知与申请', icon: 'book' },
      { key: 'account', href: 'account.html', label: '账号设置', icon: 'gear' }
    ],
    student: [
      { key: 'my-grades', href: 'my-grades.html', label: '我的课程与成绩', icon: 'book' },
      { key: 'affairs', href: 'affairs.html', label: '通知与申请', icon: 'book' },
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

  function donut(p) {
    var full = p >= 100 ? ' is-full' : '';
    return '<div class="donut' + full + '" style="--p:' + p + '"><span>' + p + '%</span></div>';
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
      modalHost.parentNode.removeChild(modalHost);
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
      return '<button type="button" class="btn ' + (b.primary ? 'btn-primary' : 'btn-ghost') +
        (buttons.length === 1 ? ' btn-single' : '') + '" data-idx="' + i + '">' +
        esc(b.text) + '</button>';
    }).join('');

    var mask = document.createElement('div');
    mask.className = 'modal-mask';
    mask.innerHTML =
      '<div class="modal' + (opts.wide ? ' modal-wide' : '') +
        (opts.cls ? ' ' + opts.cls : '') + '" role="dialog" aria-modal="true">' +
        (opts.icon ? '<div class="modal-ico">' + opts.icon + '</div>' : '') +
        '<h3 class="modal-title">' + esc(opts.title) + '</h3>' +
        (opts.sub ? '<p class="modal-sub">' + esc(opts.sub) + '</p>' : '') +
        (opts.body || '') +
        '<div class="modal-foot">' + foot + '</div>' +
      '</div>';

    mask.addEventListener('click', function (e) {
      var btn = e.target.closest ? e.target.closest('.modal-foot .btn') : null;
      if (!btn) return;
      var def = buttons[Number(btn.getAttribute('data-idx'))];
      if (!def) return;
      // 先关再执行：处理函数可能马上打开下一个弹窗（"查看最新值"就是这种）
      closeModal();
      if (def.onClick) def.onClick();
    });

    document.body.appendChild(mask);
    modalHost = mask;
  }

  function toast(text) {
    var el = document.createElement('div');
    el.className = 'toast';
    el.textContent = text;
    document.body.appendChild(el);
    window.requestAnimationFrame(function () { el.classList.add('is-on'); });
    window.setTimeout(function () {
      el.classList.remove('is-on');
      window.setTimeout(function () {
        if (el.parentNode) el.parentNode.removeChild(el);
      }, 220);
    }, 1900);
  }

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
    var page = 1, size = 20;
    if (host) host.addEventListener('click', function (e) {
      var button = e.target.closest('[data-page]');
      if (!button || button.disabled) return;
      page += Number(button.dataset.page);
      repaint();
    });
    return {
      reset: function () { page = 1; },
      slice: function (items) {
        var pages = Math.max(1, Math.ceil(items.length / size));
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

  function mountShell(user) {
    var shell = $('.shell');
    if (!shell) return;

    var role = document.body.dataset.role;
    var active = document.body.dataset.nav;
    var items = NAV[role] || [];
    var me = user ? { name: user.displayName } : { name: '加载中' };
    var oldSidebar = $('.sidebar', shell);
    // 身份一致时保留菜单节点，后续仅更新姓名和未读数。
    if (oldSidebar && oldSidebar.dataset.role === role) return;
    if (oldSidebar) oldSidebar.remove();

    var navHtml = filled(items, function (it) {
      // 工作台入口由当前教师的课程列表解析，不沿用其他账号的地址或全局缓存。
      var href = it.href;
      return '<a class="nav-item' + (it.key === active ? ' is-active' : '') +
        '" href="' + href + '">' + ICON[it.icon] + '<span>' + it.label + '</span></a>';
    });

    var html =
      '<aside class="sidebar" data-role="' + role + '">' +
        '<div class="side-logo">绩</div>' +
        '<nav class="side-nav">' + navHtml + '</nav>' +
        '<div class="side-foot">' +
          '<div class="side-user">' +
            '<span class="avatar">' + esc(me.name.charAt(0)) + '</span>' +
            '<span><span class="side-user-name">' + esc(me.name) + '</span><br>' +
            '<span class="side-user-role">' + (role === 'teacher' ? '教师' : role === 'student' ? '学生' : '身份确认中') + '</span></span>' +
          '</div>' +
          '<a class="side-exit" href="index.html">' + ICON.exit + '<span>退出</span></a>' +
        '</div>' +
      '</aside>';

    shell.insertAdjacentHTML('afterbegin', html);
    mountMobileNav(shell);
    bindLogout();
  }

  function mountMobileNav(shell) {
    var bar = $('.mobile-bar', shell);
    if (!bar) {
      bar = document.createElement('div');
      bar.className = 'mobile-bar';
      bar.innerHTML = '<strong>绩枢</strong><button type="button" class="btn btn-ghost" aria-controls="appNavigation" aria-expanded="false">菜单</button>';
      shell.insertBefore(bar, shell.firstChild);
      var shade = document.createElement('button');
      shade.className = 'nav-shade';
      shade.type = 'button';
      shade.setAttribute('aria-label', '关闭导航');
      shell.appendChild(shade);
      var trigger = $('button', bar);
      function closeNav() {
        var wasOpen = shell.classList.contains('nav-open');
        shell.classList.remove('nav-open');
        trigger.setAttribute('aria-expanded', 'false');
        if (wasOpen) trigger.focus();
      }
      trigger.addEventListener('click', function () {
        var open = shell.classList.toggle('nav-open');
        trigger.setAttribute('aria-expanded', String(open));
        var firstLink = $('.nav-item', shell);
        if (open && firstLink) firstLink.focus();
      });
      shade.addEventListener('click', closeNav);
      shell.addEventListener('keydown', function (e) {
        if (!shell.classList.contains('nav-open')) return;
        if (e.key === 'Escape') closeNav();
        if (e.key === 'Tab') {
          var links = shell.querySelectorAll('.sidebar a');
          if (e.shiftKey && document.activeElement === links[0]) {
            e.preventDefault(); links[links.length - 1].focus();
          } else if (!e.shiftKey && document.activeElement === links[links.length - 1]) {
            e.preventDefault(); links[0].focus();
          }
        }
      });
    }
    $('.sidebar', shell).id = 'appNavigation';
  }

  /* ------------------------------------------------------------- 会话 */

  /**
   * 退出登录：先让服务端作废会话，再回登录页。
   * 若直接跳转，服务端会话还在，按浏览器后退键又能回到内页，
   * 而且已登录状态访问登录页会被过滤器再送回内页，看起来像"退不出去"。
   *
   * 页面里有两个退出入口（侧栏底部、看板右上角），必须都绑上。
   */
  function bindLogout() {
    var exits = document.querySelectorAll('.side-exit, a[href="index.html"]');
    Array.prototype.forEach.call(exits, function (el) {
      if (el.dataset.logoutBound) return;
      el.dataset.logoutBound = 'true';
      el.addEventListener('click', function (e) {
        e.preventDefault();
        fetch('api/session', { method: 'DELETE' })
          .catch(function () { /* 网络失败也要放行，本地会话已无意义 */ })
          .then(function () {
            rememberNavRole(null);
            window.location.href = 'index.html';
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
    fetch('api/me', { headers: { 'Accept': 'application/json' } })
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
        var actual = user.role === 'TEACHER' ? 'teacher' : 'student';
        var expected = document.body.dataset.role;

        // 账号设置页是两种角色共用的（首次登录强制改密会落到这里），
        // 因此不参与角色归属校验，否则教师改密会被弹回看板、又被拦截回来，来回打转。
        if (expected && expected !== actual && !SHARED_PAGES.includes(document.body.dataset.nav)) {
          window.location.href = actual === 'teacher' ? 'dashboard.html' : 'my-grades.html';
          return;
        }

        rememberNavRole(actual);
        document.body.dataset.role = actual;
        mountShell(user);
        if (!user.mustChangePwd) {
          fetch('api/notifications', { headers: { Accept: 'application/json' } })
            .then(function (r) { return r.json(); }).then(function (result) {
              if (!result.success || !result.data.unread) return;
              var entry = document.querySelector('.side-nav a[href="affairs.html"] span');
              if (entry) entry.textContent = '通知与申请 (' + result.data.unread + ')';
            }).catch(function () {});
        }
        var roleLabel = actual === 'teacher' ? '教师' : '学生';
        fill('[data-me="name"]', user.displayName);
        fill('[data-me="login"]', user.loginName);
        fill('[data-me="role-line"]', roleLabel + ' · ' + user.loginName);

        var nameEl = $('.side-user-name');
        var roleEl = $('.side-user-role');
        var avatarEl = $('.side-user .avatar');
        if (nameEl) nameEl.textContent = user.displayName;
        if (roleEl) roleEl.textContent = roleLabel;
        if (avatarEl) avatarEl.textContent = user.displayName.charAt(0);

        // 看板问候语按原型口径称"姓 + 老师"，取姓名首字，不把全名念一遍
        var greetTitle = $('.greet-title');
        if (greetTitle) {
          greetTitle.textContent = '你好，' + user.displayName.charAt(0) + '老师';
        }
      })
      .catch(function () { /* 请求失败时保留身份占位，各页面显示各自的加载错误 */ });
  }

  function fill(selector, text) {
    Array.prototype.forEach.call(document.querySelectorAll(selector), function (el) {
      el.textContent = text;
    });
  }

  /* ------------------------------------------------------- 教师看板 */

  /**
   * 教师看板（S25、S30）。
   *
   * 数据全部来自 GET /api/dashboard，课程级三项人数与班级级完成情况同源同口径（BR13）。
   * 这里刻意不留 MOCK 兜底：看板上的数字是教师判断"谁还没录"的依据，
   * 接口挂了却显示一组假数字，比明说"加载失败"危险得多。
   */
  function renderDashboard() {
    var stats = $('#stats');
    var rows = $('#courseRows');
    var pendingBox = $('#pendingList');
    var greetSub = $('.greet-sub');
    var dashboardCourses = [];
    var dashSearch = $('.greet-right .search input');
    var dashFilter = document.createElement('select');
    dashFilter.className = 'input dashboard-filter';
    dashFilter.setAttribute('aria-label', '课程处理状态');
    dashFilter.innerHTML = '<option value="all">全部课程</option><option value="pending">待处理</option><option value="done">已完成确认</option>';
    dashSearch.placeholder = '搜索课程代码、名称或班级';
    dashSearch.setAttribute('aria-label', dashSearch.placeholder);
    dashSearch.closest('.greet-right').insertBefore(dashFilter, $('.greet-user'));
    function filterDashboard() {
      var query = dashSearch.value.trim().toLowerCase();
      var shown = dashboardCourses.filter(function (c) {
        var groups = c.sheets || [];
        var pending = groups.some(function (g) { return g.memberCount > 0 && g.status !== 'confirmed'; });
        var text = c.code + ' ' + c.name + ' ' + groups.map(function (g) { return g.className; }).join(' ');
        return (!query || text.toLowerCase().indexOf(query) >= 0) &&
          (dashFilter.value === 'all' || (dashFilter.value === 'pending' ? pending : groups.length > 0 && !pending));
      });
      paintCourses(shown);
      if (!shown.length && dashboardCourses.length) rows.innerHTML = hintRow('没有符合条件的课程，请调整搜索或筛选');
    }
    dashSearch.addEventListener('input', filterDashboard);
    dashFilter.addEventListener('change', filterDashboard);

    function hintRow(text, colspan) {
      return '<tr><td colspan="' + (colspan || 5) + '" ' +
        'style="padding:34px 8px;text-align:center;color:var(--muted)">' +
        esc(text) + '</td></tr>';
    }

    function hintBlock(text) {
      return '<div style="padding:22px 0;text-align:center;color:var(--muted);font-size:12px">' +
        esc(text) + '</div>';
    }

    /**
     * 三张统计卡。数字取自 summary，副标题里带上"另一部分"的实际情况：
     * 只写"已确认成绩单 3"而不说还有几张草稿，教师会以为剩下的都还没建单。
     */
    function paintStats(s) {
      if (!stats) return;
      var cards = [
        {
          icon: s.courseCount, tone: 'blue', label: '本人课程',
          sub: '全部由您创建，其他教师看不到'
        },
        {
          icon: s.pendingCount, tone: 'amber', label: '待处理课程',
          // 口径按课程算，且包含"人都录完、但成绩单还没确认"的课程，只看"未录入"会漏掉它们
          sub: '含未录入或未确认的班级，同课多班计 1 门'
        },
        {
          icon: s.confirmedSheetCount, tone: 'green', label: '已确认成绩单',
          sub: s.draftSheetCount > 0
            ? '另有 ' + s.draftSheetCount + ' 份未确认成绩单'
            : '没有未确认成绩单'
        }
      ];
      stats.innerHTML = filled(cards, function (c) {
        return '<div class="stat">' +
          '<div class="stat-ico ' + c.tone + '">' + esc(String(c.icon)) + '</div>' +
          '<div><div class="stat-label">' + esc(c.label) + '</div>' +
          '<div class="stat-sub">' + esc(c.sub) + '</div></div>' +
          '</div>';
      });
    }

    /** Each class has a distinct row and an explicit destination. */
    function classStates(courseId, sheets) {
      if (!sheets || !sheets.length) {
        return '<span class="cell-sub">暂无班级分组</span>';
      }
      return '<div class="class-state-list">' + filled(sheets, function (g) {
        var members = Number(g.memberCount) || 0;
        var entered = Number(g.enteredCount) || 0;
        var state = sheetLabel(g);
        var tone = state === '已确认' ? 'done' : state === '待确认' ? 'ready' : state === '未建单' ? 'empty' : 'draft';
        var title = g.className + '，' + state + '，已录 ' + entered + ' / ' + members + ' 人，点击查看';
        return '<a class="class-state-row" href="workspace.html?course=' + courseId + '&group=' + g.classId +
          '" aria-label="' + esc(title) + '" title="' + esc(title) + '">' +
          '<span class="class-state-name">' + esc(g.className) + '</span>' +
          '<span class="class-state-meta"><span class="class-state-badge is-' + tone + '">' +
          '<i aria-hidden="true"></i>' + state + '</span>' +
          '<span class="class-state-count"><b>' + entered + '</b><span> / ' + members + '</span></span>' +
          '</span></a>';
      }) + '</div>';
    }

    function paintCourses(list) {
      if (!rows) return;

      if (list.length === 0) {
        rows.innerHTML = hintRow('还没有课程。从左侧「我的课程」建第一门课，建完回来这里就有统计。');
        return;
      }

      rows.innerHTML = filled(list, function (c) {
        // 代码辅助识别；班级信息集中显示在各班状态列。
        var subline = c.code;

        // 进度满 100 也给同一入口：它可能只是分数录完，还没确认
        var action = c.progress >= 100
          ? '<a class="btn btn-ghost btn-sm" href="workspace.html?course=' + c.id + '">查看成绩</a>'
          : '<a class="btn btn-primary btn-sm" href="workspace.html?course=' + c.id + '">去录入</a>';

        return '<tr>' +
          '<td><div class="row"><span class="avatar-sq">' + esc(c.code.slice(0, 2)) + '</span>' +
            '<div class="row-main"><div style="font-weight:600">' + esc(c.name || c.code) + '</div>' +
            '<div class="cell-sub">' + esc(subline) + '</div></div></div></td>' +
          '<td>' + donut(c.progress) + '</td>' +
          '<td><div class="pill-row"><span class="pill">总计 ' + c.memberCount + ' 人</span>' +
            '<span class="pill">未录 ' + c.missingCount + ' 人</span>' +
            '<span class="pill">不及格 ' + c.failedCount + ' 人</span></div></td>' +
          '<td>' + classStates(c.id, c.sheets) + '</td>' +
          '<td>' + action + '</td>' +
          '</tr>';
      });
    }

    /**
     * 待办按班级展开，数据取自 courses[].sheets[]，与左侧"各班状态"同源。
     *
     * 顶上按课程计（一门课两个班待处理仍算 1 门），右侧按班级计（列 2 条）：
     * 两个数字口径不同是刻意的——顶上回答"还有几门课要管"，右侧回答"现在点哪个班"。
     *
     * 已确认的班退出待办；人数为 0 的分组不能标"已录齐"，否则空班看着像录完了。
     */
    function collectTodos(courses) {
      var todos = [];
      (courses || []).forEach(function (c) {
        (c.sheets || []).forEach(function (g) {
          if (g.status === 'confirmed') return;
          if (g.memberCount <= 0) return;
          todos.push({
            courseId: c.id,
            courseName: c.name || c.code,
            classId: g.classId,
            className: g.className || '未记录班级',
            // 0 分是成绩，后端 enteredCount 只数 score 非空的行，这里直接用即可
            missing: g.memberCount - g.enteredCount
          });
        });
      });
      return todos.sort(function (a, b) { return (a.missing > 0) - (b.missing > 0) || b.missing - a.missing; });
    }

    /**
     * 待办区。三种处境必须分开说：
     * 一门课都没有、有课但没有待办、数据没读到。
     * 一句"全部录完了"放在没课程的账号上，会让人以为系统出错了。
     */
    function paintPending(todos, courseCount) {
      if (!pendingBox) return;

      if (courseCount === 0) {
        pendingBox.innerHTML = hintBlock('还没有课程，也就没有待办。');
        return;
      }
      if (todos.length === 0) {
        // 没有待办不等于"都确认了"：建了课还没加人的账号也走这一支，
        // 说成"已确认"与事实不符
        pendingBox.innerHTML = hintBlock('当前没有待处理的成绩单。');
        return;
      }

      pendingBox.innerHTML = filled(todos, function (t) {
        var done = t.missing <= 0;
        // 入口带上 group：工作台按分组页签定位到这一个班，教师仍在那边核对并确认
        var href = 'workspace.html?course=' + t.courseId + '&group=' + t.classId;
        return '<div class="todo-row">' +
          '<div class="todo-main">' +
            '<div class="todo-course">' + esc(t.courseName) + '</div>' +
            '<div class="todo-meta">' + esc(t.className) +
              '<span class="todo-state' + (done ? ' is-done' : '') + '">' +
                (done ? '已录齐，待确认' : '还差 ' + t.missing + ' 人录入') +
              '</span>' +
            '</div>' +
          '</div>' +
          '<a class="link-action todo-go" href="' + href + '">' +
            (done ? '去确认 →' : '去录入 →') +
          '</a>' +
          '</div>';
      });
    }

    function paintGreeting(data) {
      if (!greetSub) return;
      var s = data.summary;

      if (s.courseCount === 0) {
        greetSub.textContent = '从创建第一门课程开始，建立成员和成绩登记范围。';
      } else if (s.pendingCount > 0) {
        greetSub.textContent = '有 ' + s.pendingCount + ' 门课程待处理。';
      } else {
        greetSub.textContent = '当前没有待处理的成绩单。';
      }
    }

    /**
     * 一门课都没有时切到整页空态（原型 S11）。
     *
     * 不能只把表格画成一行提示：三张 0 值统计卡加空表格，看上去像"有课但都还没录"，
     * 与"还没建过课"是两种处境，指引的下一步也不同。
     */
    function showEmptyState() {
      var cols = $('.dashboard-layout');
      var empty = $('#dashEmpty');
      if (stats) stats.style.display = 'none';
      if (cols) cols.style.display = 'none';
      if (empty) empty.hidden = false;
    }

    if (rows) rows.innerHTML = hintRow('正在加载看板…');

    API.get('dashboard').then(function (data) {
      document.dispatchEvent(new CustomEvent('dashboard:data', { detail: data }));
      paintGreeting(data);
      if (data.summary.courseCount === 0) {
        showEmptyState();
        return;
      }
      paintStats(data.summary);
      dashboardCourses = data.courses || [];
      filterDashboard();
      paintPending(collectTodos(data.courses), data.summary.courseCount);
    }).catch(function (err) {
      document.dispatchEvent(new Event('dashboard:error'));
      if (stats) {
        // 撑满三列：只占一格会塌成一条灰色窄块，看着像样式坏了而不是数据没拿到
        stats.innerHTML = '<div class="stat" style="grid-column:1 / -1">' +
          '<div style="padding:8px 0;color:var(--muted);font-size:12px">' +
          '统计加载失败，暂不显示人数与进度。</div></div>';
      }
      if (rows) rows.innerHTML = hintRow('看板加载失败：' + err.message);
      if (pendingBox) pendingBox.innerHTML = hintBlock('看板数据未加载，无法判断今日待办。');
      if (greetSub) greetSub.textContent = '看板数据加载失败，请刷新重试。';
    });
  }

  /* ------------------------------------------------------- 班级目录 */

  /**
   * 班级目录：数据来自 GET /api/classes 与 GET /api/classes/{id}/students。
   *
   * 两个搜索框都做本地过滤：班级数十个、一个班数十人，全量取回再筛比每敲一键发一次请求
   * 更跟手，也省得后端为两个关键词各开一个参数。数据量真上来了再改服务端分页。
   */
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

    function paintClasses() {
      var shown = classes.filter(function (c) {
        return !classKeyword || c.name.toLowerCase().indexOf(classKeyword) >= 0;
      });

      if (classes.length === 0) {
        list.innerHTML = hintList('还没有班级。点下方「新建班级」建第一个。');
      } else if (shown.length === 0) {
        list.innerHTML = hintList('没有匹配「' + classKeyword + '」的班级');
      } else {
        list.innerHTML = filled(shown, function (c) {
          return '<div class="class-item' + (c.id === currentId ? ' is-active' : '') +
            '" data-id="' + c.id + '">' +
            '<span class="ci-ico">' + ICON.folder + '</span>' +
            '<span class="ci-name">' + esc(c.name) + '</span>' +
            '<span class="pill">' + c.studentCount + ' 人</span>' +
            '<span class="ci-actions">' +
              '<a href="#" class="ci-act" data-edit-class="' + c.id + '" title="修正班级名称">' +
                ICON.pencil + '</a>' +
              '<a href="#" class="ci-act" data-del-class="' + c.id + '" title="删除班级">' +
                ICON.trash + '</a>' +
            '</span>' +
            '</div>';
        });
      }

      if (countEl) countEl.textContent = '共 ' + classes.length + ' 个';
    }

    var studentPager = createPager($(".pager"), paintStudents);
    function paintStudents() {
      var c = current();
      if (title) title.textContent = c ? c.name : '班级';
      if (sub) {
        sub.textContent = c
          ? c.studentCount + ' 名学生 · 当前班级据学生档案归属'
          : '请先在左侧选择一个班级';
      }

      var shown = students.filter(function (s) {
        var no = (s.studentNo || '').toLowerCase();
        var name = (s.displayName || '').toLowerCase();
        return !studentKeyword || no.indexOf(studentKeyword) >= 0 || name.indexOf(studentKeyword) >= 0;
      });

      if (!c) {
        table.innerHTML = hintRow('选择一个班级后显示该班学生');
      } else if (students.length === 0) {
        table.innerHTML = hintRow('这个班还没有学生。点右上角「添加学生」录入第一名学生。');
      } else if (shown.length === 0) {
        table.innerHTML = hintRow('没有匹配「' + studentKeyword + '」的学生');
      } else {
        table.innerHTML = filled(studentPager.slice(shown), function (s) {
          return '<tr>' +
            '<td class="mono">' + esc(s.studentNo) + '</td>' +
            '<td style="font-weight:600">' + esc(s.displayName) + '</td>' +
            '<td class="num">' + esc(s.className) + '</td>' +
            '<td><a href="#" data-view-student="'+s.accountId+'">资料</a>&nbsp;&nbsp;&nbsp;<a href="#" style="font-size:12px" data-edit-student="' + s.accountId + '">修改</a>' +
            '&nbsp;&nbsp;&nbsp;<a class="link-danger" href="#" data-del-student="' + s.accountId +
              '">删除</a></td>' +
            '</tr>';
        });
      }

      if (!shown.length) studentPager.slice([]);
      if (footTotal) footTotal.textContent = '共 ' + shown.length + ' 条';
    }

    function loadStudents() {
      studentPager.reset();
      if (currentId === null) {
        students = [];
        paintStudents();
        return;
      }

      // 记下这次请求对应哪个班：连点两个班时，先发的请求可能后返回，
      // 不校验就会用旧班的学生覆盖掉新班的表格。
      var asked = currentId;
      table.innerHTML = hintRow('正在加载学生…');

      API.get('classes/' + asked + '/students').then(function (rows) {
        if (asked !== currentId) return;
        students = rows || [];
        paintStudents();
      }).catch(function (err) {
        if (asked !== currentId) return;
        students = [];
        table.innerHTML = hintRow('学生名单加载失败：' + err.message);
        if (footTotal) footTotal.textContent = '—';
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
        toast(err.message);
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
          { text: '确认删除', primary: true, onClick: function () { sendDeleteClass(c); } }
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
        toast(err.message);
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
        toast(err.message);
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
        currentId=student.classId;paintClasses();loadStudents();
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
        toast(err.message);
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
          { text: '确认删除', primary: true, onClick: function () { sendDeleteStudent(s); } }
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
        toast(err.message);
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
      if (item) selectClass(Number(item.dataset.id));
    });

    // 学生行的两个入口共用一个委托：tbody 会被整段重绘，绑在行上的监听器每次都丢
    table.addEventListener('click', function (e) {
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

    list.innerHTML = hintList('正在加载班级…');
    API.get('classes').then(function (rows) {
      classes = rows || [];
      currentId = classes.length ? classes[0].id : null;
      paintClasses();
      loadStudents();
      var requestedStudent=new URLSearchParams(location.search).get('studentId');
      if(requestedStudent&&/^[1-9][0-9]*$/.test(requestedStudent))showStudentDetails(requestedStudent);
    }).catch(function (err) {
      list.innerHTML = hintList('班级加载失败：' + err.message);
      table.innerHTML = hintRow('数据加载失败，请确认服务可用后刷新页面');
      if (countEl) countEl.textContent = '— 个';
    });
  }

  /* ------------------------------------------------------- 我的课程 */

  function renderMyCourses() {
    var rows = $('#courseRows');
    if (!rows) return;

    var sub = $('#courseSub');
    var total = $('#courseTotal');
    var search = $('#courseSearch');

    var courses = [];
    var keyword = '';

    function hintRow(text) {
      return '<tr><td colspan="4" style="padding:34px 8px;text-align:center;color:var(--muted)">' +
        esc(text) + '</td></tr>';
    }

    /**
     * 成绩单状态标签：一个分组一个，按加入时的班级列出。
     * 没有分组的课程显示一句说明，而不是留空——空单元格看不出是"没建单"还是"没加载出来"。
     */
    function sheetChips(c) {
      if (!c.sheets || c.sheets.length === 0) {
        return '<span class="cell-sub">还没有分班成绩单</span>';
      }
      return filled(c.sheets, function (s) {
        // sheetId 为 0 表示这个班还没建过成绩单：此时说"草稿"会让人以为里面有数据
        var state = sheetLabel(s);
        return chip(s.status, s.className + ' · ' + state) + ' ';
      });
    }

    var coursePager = createPager($(".pager"), paint);
    function paint() {
      var shown = courses.filter(function (c) {
        if (!keyword) return true;
        return (c.code + ' ' + c.name).toLowerCase().indexOf(keyword) >= 0;
      });

      if (courses.length === 0) {
        rows.innerHTML = hintRow('还没有课程。点右上角「新建课程」建第一门课。');
      } else if (shown.length === 0) {
        rows.innerHTML = hintRow('没有匹配「' + keyword + '」的课程');
      } else {
        rows.innerHTML = filled(coursePager.slice(shown), function (c) {
          return '<tr>' +
            '<td><div class="row"><span class="avatar-sq">' + esc(c.code.slice(0, 2)) + '</span>' +
              '<div class="row-main"><div style="font-weight:600">' + esc(c.code) + '</div>' +
              '<div class="cell-sub">' + esc(c.name) + '</div></div></div></td>' +
            '<td><span class="pill">' + c.memberCount + ' 人</span></td>' +
            '<td><div class="stack-2">' + sheetChips(c) + '</div></td>' +
            '<td><div class="row course-ops">' +
              '<a class="btn btn-primary btn-sm" href="workspace.html?course=' + c.id + '">进入课程</a>' +
              '<a class="link-action" href="#" data-edit-course="' + c.id + '">编辑</a>' +
              '<a class="link-danger" href="#" data-del-course="' + c.id + '">删除</a>' +
            '</div></td>' +
            '</tr>';
        });
      }

      if (!shown.length) coursePager.slice([]);
      if (sub) {
        sub.textContent = '共 ' + courses.length + ' 门 · 只显示本人创建的课程（BR15）';
      }
      if (total) {
        total.textContent = keyword
          ? '共 ' + shown.length + ' / ' + courses.length + ' 条'
          : '共 ' + courses.length + ' 条';
      }
    }

    if (search) {
      search.addEventListener('input', function () {
        keyword = this.value.trim().toLowerCase();
        coursePager.reset();
        paint();
      });
    }

    rows.innerHTML = hintRow('正在加载课程…');

    function load() {
      return API.get('courses').then(function (list) {
        courses = list || [];
        paint();
      }).catch(function (err) {
        rows.innerHTML = hintRow('课程加载失败：' + err.message);
        if (sub) sub.textContent = '课程列表';
        if (total) total.textContent = '—';
      });
    }

    /* ------------------------------------------- 录分设置（原型 S33） */

    /*
       口径三项存在 course 表上，一门课一份，没有独立的全局默认值。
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
        sub: '先选择课程，再设置分数范围、小数位数与及格线',
        body:
          '<div class="set-form">' +
          (notice ? '<div class="m-box m-warn">' + esc(notice) + '</div>' : '') +
          '<div class="field"><label for="setCourse">应用范围</label><select class="input" id="setCourse">' +
            courses.map(function (c) {
              return '<option value="' + c.id + '"' + (String(c.id) === values.courseId ? ' selected' : '') + '>' + esc(c.code + ' · ' + c.name) + '</option>';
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
            (values.courseId === 'all' ? '将修改：' + esc(courses.map(function (c) { return c.code; }).join('、')) + '。' : '仅修改所选课程。') +
            '已录入分数保持原值；后续保存和确认按新规则校验。修改记录可在工作台变更历史查看。</div>' +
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
            esc(courses.map(function (c) { return c.code; }).join('、')) + '</div>',
          buttons: [
            { text: '返回设置', onClick: function () { openSettings(draft, ''); } },
            { text: '确认修改全部课程', primary: true, onClick: function () { submitSettings(true); } }
          ]
        });
        return;
      }
      var settingsPath = draft.courseId === 'all' ? 'courses/settings' : 'courses/' + draft.courseId + '/settings';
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

       建课与改名共用同一套表单：字段、校验、错误落格完全一样，
       只有标题、按钮文字和提交地址不同。分成两份，迟早会改漏一处。
    */
    function openCourseForm(mode, draft, error, courseId) {
      var isEdit = mode === 'edit';

      showModal({
        title: isEdit ? '编辑课程' : '新建课程',
        cls: 'modal-course',
        body:
          '<div class="nc-form">' +
            formRow('ncCode', '课程代码', draft.code, '', ' maxlength="20" spellcheck="false"',
              error && error.field === 'code' ? error.text : '') +
            formRow('ncName', '课程名称', draft.name, '请输入课程名称', ' maxlength="100"',
              error && error.field === 'name' ? error.text : '') +
            '<p class="nc-hint">2–20 位，只能使用大写字母、数字或连字符；' +
              '名称将显示在课程列表与工作台。</p>' +
          '</div>',
        buttons: [
          { text: '取消' },
          {
            text: isEdit ? '保存' : '创建', primary: true,
            onClick: function () { submitCourse(mode, draft, courseId); }
          }
        ]
      });

      bindDraft(['ncCode', 'ncName'], draft, ['code', 'name']);

      var first = document.getElementById('ncCode');
      if (first) first.focus();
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

      var request = mode === 'edit'
        ? API.put('courses/' + courseId, data)
        : API.post('courses', data);

      request.then(function (saved) {
        toast(mode === 'edit'
          ? '已保存「' + saved.code + '」'
          : '已创建课程 ' + saved.code);
        return load();
      }).catch(function (err) {
        if (err.code === 'UNAUTHORIZED' || err.code === 'PWD_CHANGE_REQUIRED') return;
        // 代码全局唯一（BR03），冲突要写在代码那一格，而不是笼统说一句"保存失败"
        openCourseForm(mode, draft, { field: 'code', text: err.message }, courseId);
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
          title: '暂不能删除',
          sub: c.code + ' · ' + c.name,
          body: '<div class="m-box m-warn">该课程还有 ' + c.memberCount +
            ' 名成员。请先在课程工作台移除全部成员，成员数为 0 后才能删除（S13）。</div>',
          buttons: [{ text: '知道了', primary: true }]
        });
        return;
      }

      showModal({
        title: '删除课程确认',
        sub: c.code + ' · ' + c.name + ' · 当前 0 名成员',
        // 两段说明都是长句，窄弹窗会挤成二十来字一行，放宽到与解锁确认、历史弹窗一致
        wide: true,
        body:
          '<div class="m-box m-warn">删除后该课程从本人课程列表消失，不可恢复；' +
            '课程代码随之释放，其他课程可以再次使用。</div>' +
          '<div class="m-box m-info">变更历史保留，不随课程删除（BR17）。</div>' +
          '<p class="m-foot">这是不可逆操作，请确认课程代码与名称无误。</p>',
        buttons: [
          { text: '取消' },
          { text: '确认删除', primary: true, onClick: function () { sendDeleteCourse(c); } }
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

      var edit = e.target.closest('[data-edit-course]');
      if (edit) {
        e.preventDefault();
        var course = findCourse(Number(edit.getAttribute('data-edit-course')));
        if (course) {
          openCourseForm('edit', { code: course.code, name: course.name }, null, course.id);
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
        openCourseForm('create', { code: '', name: '' }, null, null);
      });
    }

    load();
  }

  /* --------------------------------------------------- 课程工作台 */

  function renderWorkspace() {
    var codeTag = $('#courseCode');
    var nameTag = $('#courseName');
    var memberList = $('#memberList');
    var groupLabel = $('#groupLabel');
    var sheetTitle = $('#sheetTitle');
    var sheetStatus = $('#sheetStatus');
    var scoreHead = $('#scoreHead');
    var gradeRows = $('#gradeRows');
    var gradeTotal = $('#gradeTotal');
    var groupTabs = $('#groupTabs');
    var gradeSearch = $('#gradeSearch');
    var btnSave = $('#btnSave');
    var btnConfirm = $('#btnConfirm');
    var wsBody = $('#wsBody');
    var wsEmpty = $('#wsEmpty');
    var wsFail = $('#wsFail');
    var wsFailSub = $('#wsFailSub');
    if (!memberList || !gradeRows) return;

    var params = new URLSearchParams(window.location.search);
    var courseId = params.get('course');
    var wantGroup = params.get('group');

    var course = null;
    var groups = [];
    var currentClassId = null;
    var keyword = '';

    /* ------------------------------------------- 三种整页形态（S27） */

    // 有成员：正常的左右两栏；无成员：原型 S27 的空态；读不出来：失败态 + 重试。
    // 后两种都整页替掉两栏，不能只在成员表里写一行字——那样看着像"加载了一半"。
    function showBody() {
      if (wsBody) wsBody.hidden = false;
      if (wsEmpty) wsEmpty.hidden = true;
      if (wsFail) wsFail.hidden = true;
    }

    function showEmpty() {
      if (wsBody) wsBody.hidden = true;
      if (wsEmpty) wsEmpty.hidden = false;
      if (wsFail) wsFail.hidden = true;
    }

    function showFail(err) {
      if (wsBody) wsBody.hidden = true;
      if (wsEmpty) wsEmpty.hidden = true;
      if (wsFail) wsFail.hidden = false;
      if (wsFailSub) {
        wsFailSub.textContent = '课程信息没有读到（' + ((err && err.message) || '请求失败') +
          '）。重试不会改动任何成绩；仍失败时回「我的课程」重新进入。';
      }
      // 课程名都读不到，就别把页面里写死的示例课程名当成真课程
      if (codeTag) { codeTag.textContent = ''; codeTag.hidden = true; }
      if (nameTag) nameTag.textContent = '课程信息读取失败';
    }

    function memberHint(text) {
      return '<div style="padding:18px 4px;color:var(--muted);font-size:12px">' + esc(text) + '</div>';
    }

    function rowHint(text) {
      return '<tr><td colspan="3" style="padding:30px 8px;text-align:center;color:var(--muted)">' +
        esc(text) + '</td></tr>';
    }

    /* --------------------------------------------------------- 成员区 */

    function paintMembers() {
      if (groups.length === 0) {
        groupLabel.textContent = '还没有成员';
        memberList.innerHTML = memberHint('这门课还没有成员。点右上角「按班批量加入」把整个班加进来。');
        return;
      }

      var totalMembers = groups.reduce(function (n, g) { return n + g.memberCount; }, 0);
      groupLabel.textContent = groups.length + ' 个分组 · 共 ' + totalMembers + ' 人';

      // 每个分组都列出来，而不是只显示当前选中那个：
      // 成员区回答的是"这门课有哪些人、各属于哪个班"，切分组只影响右边的成绩单。
      memberList.innerHTML = filled(groups, function (g) {
        var head = '<p class="group-label" style="margin-top:14px">' + esc(g.className) +
          ' · ' + g.memberCount + ' 人' +
          (g.status === 'confirmed' ? ' · 已确认' : '') + '</p>';
        var rows = filled(g.rows || [], function (m) {
          return '<div class="member-row">' +
            '<span class="m-no mono">' + esc(m.studentNo) + '</span>' +
            '<span class="m-name">' + esc(m.displayName) + '</span>' +
            (g.status === 'confirmed'
              ? '<span class="cell-sub" title="需先解锁成绩单才能调整成员">已锁定</span>'
              : '<a class="link-danger" href="#" data-remove-member="' + m.studentId + '">移除</a>') +
            '</div>';
        });
        return head + rows;
      });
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
          { text: '确认移出', primary: true, onClick: function () { sendRemoveMember(m); } }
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
      if (!course) return;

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
      if (!course) return;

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

    function paintTabs() {
      if (!groupTabs) return;
      if (groups.length < 2) {
        groupTabs.hidden = true;
        groupTabs.innerHTML = '';
        return;
      }
      groupTabs.hidden = false;
      groupTabs.innerHTML = filled(groups, function (g) {
        var state = sheetLabel(g);
        return '<button type="button" class="group-tab' + (g.classId === currentClassId ? ' is-active' : '') +
          '" data-class-id="' + g.classId + '">' + esc(g.className) +
          '<span class="gt-status">' + state + '</span></button>';
      });
    }

    function paintSheet() {
      gradePager.reset();
      var g = currentGroup();

      if (!g) {
        if (sheetTitle) sheetTitle.textContent = '成绩单';
        if (sheetStatus) sheetStatus.innerHTML = '';
        if (scoreHead) scoreHead.textContent = '分数';
        gradeRows.innerHTML = rowHint('这门课还没有成员，加入成员后才有成绩单');
        if (gradeTotal) gradeTotal.textContent = '共 0 条';
        setEditable(false);
        return;
      }

      var decimals = course.decimalPlaces;
      var max = Number(course.maxScore);

      if (sheetTitle) sheetTitle.textContent = g.className + ' 成绩单';
      if (sheetStatus) {
        // 已确认的单写"只读"两个字，是因为这时输入框还能点但改不了，
        // 不写清楚会让人以为是页面卡住了。
        var state = g.status === 'confirmed' ? '已确认 · 只读' : sheetLabel(g);
        var tools = '';
        // 没建单就没有历史可查，按钮只会打开一个空弹窗
        if (g.sheetId !== 0) {
          tools += '<button type="button" class="btn btn-ghost btn-sm" data-sheet-act="history">变更历史</button>';
        }
        if (g.sheetId !== 0 && g.status === 'confirmed') {
          tools += '<button type="button" class="btn btn-ghost btn-sm" data-sheet-act="unlock">解锁改分</button>';
        }
        // 还没建单的分组原先整块只有只读，没有任何出口，教师只能干看着
        if (g.sheetId === 0) {
          tools += '<button type="button" class="btn btn-primary btn-sm" data-sheet-act="create">建立成绩单</button>';
        }
        sheetStatus.innerHTML = tools + chip(g.status, state) +
          '<span class="cell-sub" style="margin-left:8px">已录 ' + g.enteredCount +
          ' / ' + g.memberCount + '</span>';
      }
      if (scoreHead) {
        // 中文与数字之间留一个空格，避免"最多1 位小数"这种半截断句
        scoreHead.textContent = '分数（0—' + max + '，' +
          (decimals === 0 ? '只能填整数' : '最多 ' + decimals + ' 位小数') + '）';
      }

      var rows = g.rows || [];
      if (rows.length === 0) {
        gradeRows.innerHTML = rowHint('这个分组还没有成员');
      } else {
        // 已确认只读；还没建单的分组也先只读——没有单子就没有可保存的目标
        var readOnly = g.status === 'confirmed' || g.sheetId === 0;
        gradeRows.innerHTML = filled(rows, function (r) {
          var has = r.score !== null && r.score !== undefined;
          return '<tr data-no="' + esc(r.studentNo) + '" data-name="' + esc(r.displayName) + '">' +
            '<td class="mono">' + esc(r.studentNo) + '</td>' +
            '<td style="font-weight:600">' + esc(r.displayName) + '</td>' +
            '<td><input class="input" value="' + (has ? esc(fmtScore(r.score)) : '') + '"' +
            ' placeholder="未录入" data-student-id="' + r.studentId + '" maxlength="6"' +
            (readOnly ? ' readonly' : '') + ' style="max-width:150px"></td>' +
            '</tr>';
        });
      }

      // 未建单的分组（刚加入成员还没进过工作台）按草稿呈现，但不能当成已有成绩单来编辑
      setEditable(g.sheetId !== 0 && g.status !== 'confirmed');
      applyFilter();
      updateSaveStatus();
    }

    function setEditable(enabled) {
      if (btnSave) {
        btnSave.disabled = !enabled;
        btnSave.title = enabled ? '暂存：保存已填内容，允许还有未录入项' : '已确认的成绩单需先解锁才能修改';
      }
      if (btnConfirm) {
        btnConfirm.disabled = !enabled;
        btnConfirm.title = enabled ? '最终确认：全部成员成绩齐备后锁定本班并公布' : '已确认的成绩单无需重复确认';
      }
      if (gradeSearch) gradeSearch.disabled = false;
      Array.prototype.forEach.call(gradeRows.querySelectorAll('input[data-student-id]'), function (input) {
        input.readOnly = !enabled;
      });
    }

    var gradeMode = document.createElement('select');
    gradeMode.className = 'input grade-mode';
    gradeMode.setAttribute('aria-label', '成绩筛选');
    gradeMode.innerHTML = '<option value="all">全部学生</option><option value="missing">未录入</option><option value="failed">低于及格线</option>';
    var requestedFilter = new URLSearchParams(window.location.search).get('filter');
    if (requestedFilter === 'missing' || requestedFilter === 'failed') gradeMode.value = requestedFilter;
    $('.grade-toolbar').appendChild(gradeMode);
    var gradePagerHost = document.createElement('div');
    gradePagerHost.className = 'pager';
    gradeTotal.parentNode.appendChild(gradePagerHost);
    var gradePager = createPager(gradePagerHost, applyFilter);
    gradeMode.addEventListener('change', function () { gradePager.reset(); applyFilter(); });
    gradeRows.addEventListener('keydown', function (e) {
      if (e.key !== 'Enter' || e.isComposing || !e.target.matches('input[data-student-id]') || e.target.readOnly) return;
      e.preventDefault();
      var visible = Array.prototype.filter.call(gradeRows.querySelectorAll('input[data-student-id]'), function (input) {
        return input.closest('tr').style.display !== 'none';
      });
      var index = visible.indexOf(e.target) + (e.shiftKey ? -1 : 1);
      if (visible[index]) { visible[index].focus(); visible[index].select(); }
    });

    function applyFilter() {
      var trs = gradeRows.querySelectorAll('tr[data-no]');
      var matched = [];
      var shown = 0;
      for (var i = 0; i < trs.length; i++) {
        var no = (trs[i].getAttribute('data-no') || '').toLowerCase();
        var name = (trs[i].getAttribute('data-name') || '').toLowerCase();
        var hit = !keyword || no.indexOf(keyword) >= 0 || name.indexOf(keyword) >= 0;
        var value = $('input', trs[i]).value.trim();
        if (gradeMode.value === 'missing') hit = hit && value === '';
        if (gradeMode.value === 'failed') hit = hit && value !== '' && isFinite(Number(value)) && Number(value) < Number(course.passScore);
        trs[i].style.display = 'none';
        if (hit) { shown++; matched.push(trs[i]); }
      }

      gradePager.slice(matched).forEach(function (row) { row.style.display = ''; });
      // 一条都不匹配时给一句空结果。否则表体被整排 display:none 掉，
      // 屏幕上只剩表头和"共 0 / 7 条"，看着像表格没渲染出来（S18 验收第 3 条）
      var noHit = document.getElementById('gradeNoHit');
      if (shown === 0 && (keyword || gradeMode.value !== 'all')) {
        if (!noHit) {
          noHit = document.createElement('tr');
          noHit.id = 'gradeNoHit';
          noHit.innerHTML = '<td colspan="3" style="padding:30px 8px;text-align:center;' +
            'color:var(--muted)">没有符合条件的学生，请调整搜索或筛选</td>';
          gradeRows.appendChild(noHit);
        }
      } else if (noHit) {
        gradeRows.removeChild(noHit);
      }

      if (gradeTotal) {
        gradeTotal.textContent = keyword || gradeMode.value !== 'all'
          ? '共 ' + shown + ' / ' + trs.length + ' 条'
          : '共 ' + trs.length + ' 条';
      }
    }

    /* --------------------------------------------- 录入：暂存与最终确认 */

    var busy = false;
    var lastSaved = '';
    var saveStatus = document.createElement('p');
    saveStatus.className = 'save-status';
    saveStatus.setAttribute('role', 'status');
    gradeRows.closest('table').insertAdjacentElement('beforebegin', saveStatus);

    function isDirty() {
      var g = currentGroup();
      if (!g || !g.sheetId || g.status === 'confirmed') return false;
      var saved = {};
      (g.rows || []).forEach(function (r) { saved[r.studentId] = fmtScore(r.score); });
      return collectRows().some(function (r) { return r.value !== saved[r.studentId]; });
    }

    function updateSaveStatus() {
      var g = currentGroup();
      saveStatus.textContent = busy ? '正在保存，请稍候…' :
        (isDirty() ? '有未保存的修改' : g && g.status === 'confirmed' ? '已公布 · 只读' : (lastSaved ? '已保存于 ' + lastSaved : '当前没有未保存的修改'));
      saveStatus.classList.toggle('is-dirty', isDirty());
    }

    function guardChanges(next) {
      if (busy) { toast('正在保存，请稍候'); return; }
      if (!isDirty()) { next(); return; }
      showModal({
        title: '当前成绩尚未保存',
        sub: '继续操作前，请选择如何处理本班的修改。',
        buttons: [
          { text: '取消' },
          { text: '放弃修改', onClick: function () { paintSheet(); next(); } },
          { text: '保存后继续', primary: true, onClick: function () {
            var rows = collectRows();
            if (localErrors(rows).length) { submit('save'); return; }
            sendWrite('save', currentGroup(), rows, next);
          } }
        ]
      });
    }

    gradeRows.addEventListener('input', updateSaveStatus);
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
        if (scale > decimals) {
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

    /** 用服务端返回的最新值重绘，输入框里的内容以库里为准 */
    function applyState(g, state) {
      g.status = state.status;
      g.version = state.version;
      g.memberCount = state.memberCount;
      g.enteredCount = state.enteredCount;
      if (Object.prototype.hasOwnProperty.call(state, 'confirmedAt')) g.confirmedAt = state.confirmedAt;
      if (state.rows && state.rows.length) {
        var byId = {};
        state.rows.forEach(function (r) { byId[r.studentId] = r.score; });
        (g.rows || []).forEach(function (r) {
          if (Object.prototype.hasOwnProperty.call(byId, r.studentId)) {
            r.score = byId[r.studentId];
          }
        });
      }
      // 左边的成员分组也带状态（"软工2501班 · 5 人 · 已确认"），
      // 不一起重绘的话，解锁后右边写着草稿、左边还挂着已确认，两处对不上
      paintMembers();
      paintTabs();
      paintSheet();
    }

    function reloadGroup(keepClassId) {
      if (isDirty()) {
        showModal({
          title: '重新读取将覆盖未保存的修改',
          sub: '可取消并先复制当前输入，或放弃修改后读取最新成绩。',
          buttons: [
            { text: '取消' },
            { text: '放弃修改并刷新', primary: true, onClick: function () { paintSheet(); fetchGroup(keepClassId); } }
          ]
        });
        return;
      }
      fetchGroup(keepClassId);
    }

    function fetchGroup(keepClassId) {
      API.get('courses/' + course.id).then(function (data) {
        course = data || {};
        groups = course.sheets || [];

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
      }).catch(function () {
        window.location.reload();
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
        var missing = rows.filter(function (r) { return r.value === ''; });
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
        showConfirmDialog(g, rows);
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
        sub: g.className + ' · ' + (course.name || '') + ' · 共 ' + total + ' 人',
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
          { text: '确认公布', primary: true, onClick: function () { sendWrite('confirm', g, rows, null, publicationNote); } }
        ]
      });
      $('#publicationNote').addEventListener('input', function () { publicationNote = this.value; g.publicationNote = this.value; });
    }

    function sendWrite(action, g, rows, afterSave, publicationNote) {
      busy = true;
      updateSaveStatus();
      setEditable(false);

      // 提交体只带后端认识的字段。本地收集时多带了学号与姓名（弹窗要显示），
      // 这两个字段服务端会忽略，但分数必须叫 score——名字对不上会被当成"未录入"，
      // 结果是版本号加了、分数一个没写。
      var payload = rows.map(function (r) {
        return { studentId: r.studentId, score: r.value };
      });

      var path = 'sheets/' + g.sheetId;
      var req = action === 'confirm'
        ? API.post(path + '/confirm', { version: g.version, rows: payload, publicationNote: publicationNote || '' })
        : API.put(path, { version: g.version, rows: payload });

      var succeeded = false;
      return req.then(function (state) {
        succeeded = true;
        if (action === 'confirm') g.publicationNote = '';
        lastSaved = new Date().toLocaleTimeString('zh-CN', { hour12: false });
        applyState(g, state);
        toast(action === 'confirm'
          ? '已最终确认 · 本班学生现在可以看到自己的分数'
          : '已暂存 · ' + state.enteredCount + ' / ' + state.memberCount + ' 人');
      }).catch(function (err) {
        if (err.code === 'UNAUTHORIZED' || err.code === 'PWD_CHANGE_REQUIRED') return;
        handleWriteError(err, action, g);
      }).then(function () {
        busy = false;
        var cur = currentGroup();
        setEditable(!!cur && cur.sheetId !== 0 && cur.status !== 'confirmed');
        updateSaveStatus();
        if (succeeded && afterSave) afterSave();
      });
    }

    function handleWriteError(err, action, g) {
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
        showModal({
          title: '保存未成功：数据已有更新',
          body:
            '<div class="m-box m-warn">本成绩单已被其他窗口更新，为避免覆盖他人已保存的结果，' +
              '本次按旧版本的' + verb + '被拒绝，没有保存任何内容。' +
              '您刚填的内容保留在输入框内，不会被清除。</div>' +
            '<p class="m-foot">可查看最新值，核对后自行决定是否重新' + verb + '；' +
              '不自动合并，也不自动覆盖。若该成绩单已被其他窗口最终确认，再次暂存或确认均会被拒绝。</p>',
          buttons: [
            { text: '知道了' },
            { text: '查看最新值', primary: true, onClick: function () { reloadGroup(g.classId); } }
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
      return action === 'confirm' || action === 'unlock' || action === 'setting';
    }

    function changeText(e) {
      if (e.action === 'unlock') return '已确认 → 更正中';
      if (e.action === 'confirm') return '待确认 → 已确认';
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
      '<div class="m-box m-info">录分、修改、清空、解锁改分与最终确认均记录操作人、时间、动作、旧值新值；' +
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

      API.get('sheets/' + g.sheetId + '/history').then(function (list) {
        var box = document.querySelector('#historyBody');
        // 弹窗可能已经被关掉，迟到的响应直接丢弃，不要往一个不存在的容器里塞
        if (!box) return;

        var entries = list || [];
        if (entries.length === 0) {
          box.innerHTML = memberHint('这张成绩单还没有变更记录。') + HISTORY_NOTE;
          return;
        }

        var body = '<table class="h-table"><thead><tr>' +
          '<th>时间</th><th>操作人</th><th>动作</th><th>变更（旧值 → 新值）</th>' +
          '</tr></thead><tbody>' +
          entries.map(function (e) {
            return '<tr>' +
              '<td class="h-time mono">' + esc(e.createdAt) + '</td>' +
              '<td>' + esc(e.operatorName) + '</td>' +
              '<td><span class="h-act">' + esc(ACTION_LABEL[e.action] || e.action) + '</span></td>' +
              '<td>' + esc(changeText(e)) + '</td>' +
              '</tr>';
          }).join('') +
          '</tbody></table>' + HISTORY_NOTE;

        // 服务端只回最近 200 条，说清楚这是"截断"而不是"就这么多"
        if (entries.length >= 200) {
          body += '<p class="m-foot">仅显示最近 200 条；更早的记录仍完整保留在库里。</p>';
        }
        box.innerHTML = body;
      }).catch(function (err) {
        var box = document.querySelector('#historyBody');
        if (box) box.innerHTML = memberHint('变更历史读取失败：' + err.message);
      });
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
          { text: '确认解锁', primary: true, onClick: function () { sendUnlock(g); } }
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

    if (sheetStatus) {
      // 状态区每次重绘都会换掉里面的按钮，所以用委托绑定一次，
      // 不必在每次 paintSheet 之后重新挂监听（那样很容易漏掉某条路径）
      sheetStatus.addEventListener('click', function (e) {
        var btn = e.target.closest ? e.target.closest('[data-sheet-act]') : null;
        if (!btn) return;
        var g = currentGroup();
        if (!g || busy) return;
        var act = btn.getAttribute('data-sheet-act');
        // 建单是唯一一个"还没有成绩单"时也要能点的动作，所以不能先挡 sheetId === 0
        if (act === 'create') {
          openCreate(g);
          return;
        }
        if (g.sheetId === 0) return;
        if (act === 'history') {
          openHistory(g);
        } else {
          openUnlock(g);
        }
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

    if (gradeSearch) {
      gradeSearch.addEventListener('input', function () {
        keyword = this.value.trim().toLowerCase();
        gradePager.reset();
        applyFilter();
      });
    }

    /* ------------------------------------------------------------- 启动 */

    function showNoCourse() {
      if (sheetTitle) sheetTitle.textContent = '未选择课程';
      if (codeTag) { codeTag.textContent = ''; codeTag.hidden = true; }
      if (nameTag) nameTag.textContent = '未选择课程';
      memberList.innerHTML = '<div style="padding:16px 4px;color:var(--muted);font-size:12px">' +
        '当前教师还没有课程，请到「我的课程」新建课程。' +
        '<a class="btn btn-primary btn-sm" style="margin-left:10px" href="courses.html">去我的课程</a>' +
        '</div>';
      gradeRows.innerHTML = rowHint('没有指定课程，无法显示成绩单');
      if (groupLabel) groupLabel.textContent = '';
      if (gradeTotal) gradeTotal.textContent = '—';
      setEditable(false);
      // 这里不再自动跳转。用户点了菜单却被页面自己送走，比停在空态更让人困惑；
      // 空态里给了明确出口，由用户决定下一步。
      return;
    }

    function loadCourse() {
      memberList.innerHTML = memberHint('正在加载课程…');
      gradeRows.innerHTML = rowHint('正在加载成绩单…');

      API.get('courses/' + courseId).then(function (data) {
        course = data || {};
        groups = course.sheets || [];

        // 记下这门课，侧栏「课程工作台」下次直接回到这里。
        // 放在请求成功之后写，避免把不存在或无权限的 id 记下来，越点越错。
        try { window.localStorage.setItem('gk:last-course:' + course.teacherId, String(courseId)); } catch (e) { /* 隐私模式下忽略 */ }

        if (codeTag) { codeTag.textContent = course.code || ''; codeTag.hidden = !course.code; }
        if (nameTag) nameTag.textContent = course.name || '';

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
        showBody();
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

  /* --------------------------------------------------- 学生端成绩 */

  /**
   * 「我的课程与成绩」。三种形态都对齐原型：
   *   有课且有公布（S23）、有课但一门都没公布（S24）、一门课都没有（S23 无课程）。
   *
   * 分数与公布状态全部来自接口，前端不再有任何演示数字：
   * 接口只下发 published_score，教师解锁改分但没重新确认时，这里显示的仍是上次公布的分数。
   */
  function renderMyGrades() {
    var card = $('#resultCard'), summary = $('#summaryText'), list = $('#courseList');
    var total = $('#courseTotal'), courseCard = $('#courseCard');
    var studentCourses = [], loading = false, mode = 'overview', selectedId = null;
    var controls = document.createElement('div');
    controls.className = 'student-controls';
    controls.innerHTML = '<div class="grade-view-switch" role="group" aria-label="成绩查看方式">' +
      '<button type="button" class="btn btn-primary" data-grade-view="overview" aria-pressed="true">全部科目成绩</button>' +
      '<button type="button" class="btn btn-ghost" data-grade-view="detail" aria-pressed="false">单科详情</button></div>' +
      '<input class="input" id="myCourseSearch" placeholder="搜索课程代码或名称" aria-label="搜索课程">' +
      '<select class="input" id="myCourseState" aria-label="公布状态"><option value="all">全部课程</option><option value="published">已公布</option><option value="pending">未公布</option></select>' +
      '<button type="button" class="btn btn-ghost" id="myGradeRefresh">刷新成绩</button>';
    courseCard.insertBefore(controls, list);
    card.hidden = true;

    function hint(text) { return '<div class="list-hint">' + esc(text) + '</div>'; }
    function emptyState(title, sub) {
      return '<div class="empty-state"><span class="empty-ico">' + ICON.ban + '</span>' +
        '<div class="empty-title">' + esc(title) + '</div><div class="empty-sub">' + esc(sub) + '</div></div>';
    }

    function resultCard(c) {
      return '<div class="result-card" id="result-course-' + c.courseId + '">' +
        '<span class="avatar-sq">' + esc(c.code.slice(0, 2)) + '</span>' +
        '<div class="row-main">' +
          '<div class="result-head"><span class="result-code">' + esc(c.code) + '</span>' +
          '<span class="result-name">' + esc(c.name) + '</span></div>' +
          '<a class="review-entry" href="affairs.html?tab=reviews&course=' + c.courseId + '">' +
            (c.reviewStatus === 'pending' ? '查看复核进度' : c.reviewStatus === 'replied' ? '查看复核答复' : '申请成绩复核') + '</a>' +
          (c.reviewStatus ? '<span class="chip ' + (c.reviewStatus === 'pending' ? 'chip-draft' : 'chip-blue') + ' review-status-chip">' +
            (c.reviewStatus === 'pending' ? '复核处理中' : '复核已答复') + '</span>' : '') +
          '<div class="result-meta">任课教师：' + esc(c.teacher) + ' · 公布时间：' + esc(c.publishedAt) + '</div>' +
          '<span class="chip chip-done">已公布</span>' +
          '<span class="result-own">仅本人可见</span>' +
        '</div>' +
        '<div class="result-score"><b>' + esc(c.score) + '</b><span>本人最终成绩</span></div>' +
        '</div>' +
        '<details class="publication-history" data-course-id="' + c.courseId + '"><summary>查看正式公布轨迹</summary>' +
        '<p class="insight-note">只展示正式公布结果。启用前仅保留最近结果，更早版本无法还原。</p><div class="publication-list"></div></details>';
    }

    function openDetail(id) {
      selectedId = String(id);
      mode = 'detail';
      paint();
      var target = card.querySelector('.result-card');
      if (target) { target.tabIndex = -1; target.focus({ preventScroll: true }); card.scrollIntoView({ block: 'start', behavior: 'smooth' }); }
    }
    controls.addEventListener('click', function (e) {
      var button = e.target.closest('[data-grade-view]');
      if (!button) return;
      mode = button.dataset.gradeView;
      paint();
    });
    list.addEventListener('click', function (e) {
      var button = e.target.closest('[data-course-detail]');
      if (button) openDetail(button.dataset.courseDetail);
    });
    $('#myCourseSearch').addEventListener('input', paint);
    $('#myCourseState').addEventListener('change', paint);
    $('#myGradeRefresh').addEventListener('click', loadGrades);

    function paint() {
      var query = $('#myCourseSearch').value.trim().toLowerCase(), state = $('#myCourseState').value;
      var shown = studentCourses.filter(function (c) {
        return (!query || (c.code + ' ' + c.name).toLowerCase().indexOf(query) >= 0) &&
          (state === 'all' || (state === 'published' ? c.published : !c.published));
      });
      var publishedCount = studentCourses.filter(function (c) { return c.published; }).length;
      summary.textContent = '共 ' + studentCourses.length + ' 门课程 · 已公布 ' + publishedCount + ' 门 · 未公布 ' + (studentCourses.length - publishedCount) + ' 门';
      total.textContent = shown.length === studentCourses.length ? '共 ' + studentCourses.length + ' 门' : '显示 ' + shown.length + ' / ' + studentCourses.length + ' 门';
      courseCard.querySelector('.card-title').textContent = mode === 'overview' ? '全部科目成绩' : '选择课程查看详情';
      controls.querySelectorAll('[data-grade-view]').forEach(function (b) {
        var active = b.dataset.gradeView === mode;
        b.className = 'btn ' + (active ? 'btn-primary' : 'btn-ghost');
        b.setAttribute('aria-pressed', String(active));
      });
      card.hidden = mode !== 'detail';
      if (!studentCourses.length) {
        list.innerHTML = emptyState('还没有加入任何课程', '加入课程后，可在这里查看各科成绩；课程由教师添加');
        card.innerHTML = '';
        return;
      }
      if (!shown.length) {
        list.innerHTML = hint('没有符合条件的课程，请调整搜索或公布状态');
        card.innerHTML = '<div class="result-empty">' + hint('没有符合条件的课程') + '</div>';
        return;
      }
      list.innerHTML = '<div class="table-scroll grade-overview-scroll" tabindex="0" role="region" aria-label="各科成绩，可横向滚动">' +
        '<table class="table grade-overview-table"><thead><tr><th scope="col">课程</th><th scope="col">任课教师</th><th scope="col">最终成绩</th><th scope="col">公布状态</th><th scope="col">公布时间</th><th scope="col">操作</th></tr></thead><tbody>' +
        shown.map(function (c) {
          return '<tr data-grade-course="' + c.courseId + '"><td><strong>' + esc(c.name) + '</strong><div class="cell-sub">' + esc(c.code) + '</div></td>' +
            '<td>' + esc(c.teacher) + '</td><td>' + (c.published ? '<strong class="overview-score">' + esc(c.score) + '</strong>' : '<span class="overview-pending">未公布</span>') + '</td>' +
            '<td><span class="chip ' + (c.published ? 'chip-done' : 'chip-plain') + '">' + (c.published ? '已公布' : '未公布') + '</span></td>' +
            '<td>' + (c.published ? esc(c.publishedAt) : '—') + '</td><td>' +
            (c.published ? '<button type="button" class="btn btn-ghost btn-sm" data-course-detail="' + c.courseId + '">查看详情</button>' : '<span class="cell-sub">待教师公布</span>') + '</td></tr>';
        }).join('') + '</tbody></table></div>';
      if (mode === 'detail') {
        var published = shown.filter(function (c) { return c.published; });
        var selected = published.find(function (c) { return String(c.courseId) === selectedId; }) || published[0];
        selectedId = selected ? String(selected.courseId) : null;
        card.innerHTML = selected ? resultCard(selected) : '<div class="result-empty">' + emptyState('暂无已公布成绩', '教师最终确认后，可在这里查看单科详情') + '</div>';
      }
    }
    function loadGrades() {
      if (loading) return;
      loading = true;
      $('#myGradeRefresh').disabled = true;
      if (!studentCourses.length) list.innerHTML = hint('正在加载课程与成绩…');
      API.get('my/grades').then(function (rows) {
        studentCourses = rows || [];
        paint();
      }).catch(function (err) {
        if (err.code === 'UNAUTHORIZED' || err.code === 'PWD_CHANGE_REQUIRED') return;
        card.hidden = true;
        list.innerHTML = hint('成绩加载失败：' + err.message);
        summary.textContent = '成绩加载失败，请点击“刷新成绩”重试';
        total.textContent = '—';
      }).then(function () {
        loading = false;
        $('#myGradeRefresh').disabled = false;
      });
    }
    loadGrades();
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
      document.body.dataset.role = savedRole === 'teacher' || savedRole === 'student' ? savedRole : '';
    }
    mountShell();
    syncSession();

    ({
      dashboard: renderDashboard,
      classes: renderClasses,
      courses: renderMyCourses,
      workspace: renderWorkspace,
      'my-grades': renderMyGrades
    }[page] || function () {})();
  });

  window.APP = { ICON: ICON, esc: esc, chip: chip, sheetLabel: sheetLabel };
})();

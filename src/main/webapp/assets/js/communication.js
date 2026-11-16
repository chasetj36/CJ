(function () {
  'use strict';
  var user, reviews = [], notifications = [], page = 1, busy = false, loading = false;
  var $ = function (id) { return document.getElementById(id); };
  var esc = window.APP.esc;
  var courseId = new URLSearchParams(location.search).get('course');
  var draftReplies = {};
  function say(message) { $('communicationMessage').textContent = message; }
  function error(err) { say(err.message || '读取失败，请刷新重试'); }
  function setBusy(value) {
    busy = value;
    document.querySelectorAll('#reviewForm button, #reviewList button, #readAll, #notificationList button').forEach(function (b) { b.disabled = value; });
    syncReviewAvailability();
  }
  function paintNotifications(data) {
    notifications = data.items || [];
    $('unreadCount').textContent = '未读 ' + data.unread + ' 条';
    var nav = document.querySelector('.side-nav a[href="communication.html"] span');
    if (nav) nav.textContent = '通知与成绩复核' + (Number(data.unread) ? ' (' + data.unread + ')' : '');
    $('notificationList').innerHTML = notifications.length ? notifications.map(function (n) {
      var read = n.isRead === true || Number(n.isRead) === 1;
      return '<article class="message-item' + (read ? '' : ' is-unread') + '"><strong>' + esc(n.title) + '</strong>' +
        '<p>' + esc(n.message) + '</p><small>' + esc(n.createdAt) + '</small><div class="message-actions">' +
        '<a href="' + (n.destination === 'grades' ? 'my-grades.html' : n.destination === 'profile' ? 'profile-requests.html' : 'communication.html') + '">查看详情</a>' +
        (read ? '<span>已读</span>' : '<button type="button" class="btn btn-ghost btn-sm" data-read="' + n.id + '">标为已读</button>') +
        '</div></article>';
    }).join('') : '<p class="list-hint">暂无站内通知。后续成绩公布和复核进展会在这里提醒。</p>';
  }
  function syncReviewAvailability() {
    if (!user || user.role !== 'STUDENT') return;
    var pending = reviews.some(function(r) { return r.status === 'pending' && String(r.courseId) === $('reviewCourse').value; });
    var submit = $('reviewForm').querySelector('button[type="submit"]');
    submit.disabled = busy || pending || !$('reviewCourse').value;
    submit.textContent = pending ? '该课程已有待处理申请' : '提交申请';
  }
  $('reviewCourse').addEventListener('change', syncReviewAvailability);
  function paintReviews() {
    var state = $('reviewState').value;
    var shown = reviews.filter(function (r) { return (state === 'all' || r.status === state) && (!courseId || String(r.courseId) === courseId); });
    var pages = Math.max(1, Math.ceil(shown.length / 10));
    page = Math.max(1, Math.min(page, pages));
    $('reviewList').innerHTML = shown.slice((page-1)*10,page*10).map(function (r) {
      var replyId = 'reply-' + r.id;
      return '<article class="message-item"><div class="review-heading"><strong>' + esc(r.courseLabel) + '</strong>' +
        '<span class="chip ' + (r.status === 'pending' ? 'chip-draft' : 'chip-done') + '">' + (r.status === 'pending' ? '待处理' : '已答复') + '</span></div>' +
        '<p class="cell-sub">' + (user.role === 'TEACHER' ? esc(r.studentName) + ' · ' : '') + '申请时已公布成绩：' + esc(r.publishedScore) +
        ' · ' + esc(r.createdAt) + '</p><p class="message-text">' + esc(r.message) + '</p>' +
        (r.status === 'replied' ? '<div class="review-reply"><strong>教师答复</strong><p class="message-text">' + esc(r.reply) + '</p><small>' + esc(r.repliedAt) + '</small></div>' :
          user.role === 'TEACHER' ? '<label for="' + replyId + '">处理说明（最多 1000 字）</label><textarea id="' + replyId +
          '" class="input reply-input" maxlength="1000" rows="3" data-reply-draft="' + r.id + '">' + esc(draftReplies[r.id] || '') + '</textarea>' +
          '<div class="message-actions"><a href="workspace.html?course=' + r.courseId + '">进入课程核对</a><button type="button" class="btn btn-primary btn-sm" data-reply="' + r.id + '">提交答复</button></div>' : '<p class="cell-sub">申请已送达任课教师，请等待答复。</p>') + '</article>';
    }).join('') || '<p class="list-hint">暂无符合条件的复核申请。</p>';
    $('reviewPager').innerHTML = '<button type="button" class="btn btn-ghost btn-sm" data-step="-1"' + (page===1?' disabled':'') + '>上一页</button>' +
      '<span>第 ' + page + ' / ' + pages + ' 页 · 共 ' + shown.length + ' 条</span>' +
      '<button type="button" class="btn btn-ghost btn-sm" data-step="1"' + (page===pages?' disabled':'') + '>下一页</button>';
    if (busy) setBusy(true);
  }
  function load() {
    if (loading) return Promise.resolve();
    loading = true;
    $('communicationRefresh').disabled = true;
    return Promise.all([window.API.get('reviews'), window.API.get('notifications')]).then(function (data) {
      reviews = data[0] || []; paintReviews(); paintNotifications(data[1]); syncReviewAvailability();
    }).catch(error).then(function () { loading = false; $('communicationRefresh').disabled = false; });
  }
  function write(path, body, success) {
    if (busy) return;
    setBusy(true); say('正在提交…');
    window.API.post(path,body).then(function () { success(); return load(); }).catch(error).then(function () { setBusy(false); });
  }
  $('communicationRefresh').addEventListener('click', function () { if (!busy) load(); });
  $('reviewState').addEventListener('change', function () { page=1; paintReviews(); });
  $('reviewPager').addEventListener('click', function (e) { if (e.target.dataset.step && !e.target.disabled) { page+=Number(e.target.dataset.step); paintReviews(); } });
  $('readAll').addEventListener('click', function () { write('notifications/read-all', {}, function () { say('通知已全部标为已读'); }); });
  $('notificationList').addEventListener('click', function (e) {
    var button = e.target.closest('[data-read]');
    if (button) write('notifications/' + button.dataset.read + '/read', {}, function () { say('已标为已读'); });
  });
  $('reviewList').addEventListener('input', function (e) {
    if (e.target.dataset.replyDraft) draftReplies[e.target.dataset.replyDraft] = e.target.value;
  });
  $('reviewList').addEventListener('click', function (e) {
    var button = e.target.closest('[data-reply]');
    if (!button) return;
    var id = button.dataset.reply, message = $('reply-'+id).value.trim();
    if (!message) { say('请先填写处理说明'); $('reply-'+id).focus(); return; }
    write('reviews/'+id+'/reply', {message:message}, function () { delete draftReplies[id]; say('答复已发送，学生将收到站内通知'); });
  });
  $('reviewForm').addEventListener('submit', function (e) {
    e.preventDefault();
    var selected = Number($('reviewCourse').value), message = $('reviewMessage').value.trim();
    if (!selected || !message) { say('请选择课程并填写复核说明'); return; }
    write('reviews', {courseId:selected,message:message}, function () { $('reviewMessage').value=''; say('申请已提交，请等待任课教师答复'); });
  });
  if (courseId) {
    var all = document.createElement('a');
    all.href = 'communication.html'; all.className = 'btn btn-ghost btn-sm';
    all.textContent = '查看全部课程的申请';
    $('reviewState').insertAdjacentElement('afterend', all);
  }
  window.API.get('me').then(function (me) {
    user=me;
    if (user.role === 'STUDENT') return window.API.get('my/grades').then(function (courses) {
      var eligible = courses.filter(function (c) { return c.published; });
      $('reviewForm').hidden = !eligible.length;
      $('reviewCourse').innerHTML = eligible.map(function (c) {
        return '<option value="' + c.courseId + '"' + (String(c.courseId)===courseId?' selected':'') + '>' + esc(c.code+' · '+c.name) + '</option>';
      }).join('');
      if (!eligible.length) say('已有公布成绩后，可在这里提交复核申请。');
    });
  }).then(function () { return load(); }).catch(error);
})();

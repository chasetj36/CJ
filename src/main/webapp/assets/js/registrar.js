(function () {
  'use strict';
  var field = function (id) { return document.getElementById(id); };
  var content = field('registrarContent'), term = field('registrarTerm'), status = field('registrarStatus');
  var refresh = field('registrarRefresh'), nav = field('registrarViews');
  var dialog = field('registrarDialog'), body = field('registrarDialogBody'), message = field('registrarDialogStatus');
  var approve = field('registrarDialogSave'), reject = field('registrarDialogReject'), cancel = field('registrarDialogCancel');
  var esc = APP.esc;
  var courses = [], reviews = [], mode = 'courses', loading = 0, writing = false;
  var active;

  function title(course) { return course.code + ' · ' + course.name; }
  function statusOf(group) {
    if (!group.sheetId) return '未建单';
    if (group.status === 'confirmed') return '已确认';
    if (group.published) return '更正中';
    if (!group.entered) return '未录入';
    return group.entered === group.members ? '待确认' : '录入中';
  }

  function progress(course) {
    var groups = course.groups;
    var unconfirmed = groups.filter(function (group) { return group.status !== 'confirmed'; });
    var archiveBlocked = !course.archivedAt && (!groups.length || unconfirmed.length > 0);
    var archiveHintId = 'registrarArchiveHint-' + course.courseId;
    var archiveHint = '';
    if (archiveBlocked) {
      archiveHint = groups.length
        ? '还有 ' + unconfirmed.length + ' 个教学班未确认 · ' +
          unconfirmed.map(function (group) { return group.className; }).join('、')
        : '暂无教学班，加入学生并确认成绩单后可归档。';
    }
    var rows = groups.map(function (group) {
      return '<tr><td>' + esc(group.className) + '</td><td>' + group.entered + ' / ' + group.members +
        '</td><td>' + statusOf(group) + '</td><td>' + (group.sheetId ?
        '<button type="button" class="btn btn-ghost btn-sm" data-exams="' + group.sheetId + '" data-class="' + esc(group.className) + '">考试结果</button>' : '—') +
        '</td></tr>';
    }).join('');
    return '<article class="registrar-course registrar-course-progress"><div class="card-head"><div><h3>' + esc(title(course)) + '</h3>' +
      '<p class="card-sub">' + esc(AcademicTerm.label(course.termCode)) + ' · ' + esc(course.teacher) +
      ' · 已确认 ' + (groups.length - unconfirmed.length) + ' / ' + groups.length + ' 班</p></div>' +
      '<div class="registrar-course-controls"><div class="card-actions"><button type="button" class="btn btn-ghost btn-sm" data-deadline="' + course.courseId +
      '">设置截止时间</button><button type="button" class="btn btn-ghost btn-sm" data-archive="' + course.courseId + '"' +
      (archiveBlocked ? ' disabled aria-describedby="' + archiveHintId + '"' : '') + '>' + (course.archivedAt ? '解除归档' : '归档课程') +
      '</button></div>' +
      (archiveHint ? '<p class="registrar-archive-hint" id="' + archiveHintId + '">' + esc(archiveHint) + '</p>' : '') +
      '</div></div><p class="card-sub">录分截止 ' + esc(course.deadline || '未设置') +
      (course.archivedAt ? ' · 已归档 ' + esc(course.archivedAt) : '') + '</p>' +
      (rows ? '<table class="table registrar-progress-table"><thead><tr><th scope="col">教学班</th><th scope="col">已录 / 应录</th>' +
        '<th scope="col">状态</th><th scope="col">考试结果</th></tr></thead><tbody>' + rows + '</tbody></table>' : '<p class="list-hint">暂无教学班</p>') +
      '</article>';
  }

  function reviewItem(item) {
    return '<article class="registrar-course"><div class="card-head"><div><h3>' + esc(item.courseName + ' · ' + item.className) +
      '</h3><p class="card-sub">' + esc(item.teacher) + ' · ' + esc(item.submittedAt) + ' · ' + item.changes.length +
      ' 条更正</p></div><button type="button" class="btn btn-ghost btn-sm" data-review="' + item.id + '">' +
      (item.status === 'pending' ? '查看并审批' : '查看结果') + '</button></div><p class="message-text">' + esc(item.reason) +
      '</p></article>';
  }

  function paint() {
    var visible = courses.filter(function (course) { return AcademicTerm.includes(course,term.value); });
    var ids = new Set(visible.map(function (course) { return course.courseId; }));
    var items = mode === 'courses' ? visible.map(progress) : reviews.filter(function (item) { return ids.has(item.courseId); }).map(reviewItem);
    content.innerHTML = items.join('') || '<p class="list-hint">' +
      (mode === 'courses' ? '当前学期暂无可管理课程。' : mode === 'history' ? '暂无审批历史。' : '暂无待审批申请。') + '</p>';
    status.textContent = mode === 'courses' ? '共 ' + items.length + ' 门课程' : '共 ' + items.length + ' 条申请';
  }

  async function load() {
    var ticket = ++loading;
    refresh.disabled = true;
    status.textContent = '正在读取教务事项…';
    content.replaceChildren();
    try {
      var responses = await Promise.all([
        API.get('registrar/courses'), mode === 'courses' ? Promise.resolve([]) :
          API.get('registrar/corrections', mode === 'history' ? {history:true} : null)
      ]);
      if (ticket !== loading) return;
      courses = responses[0];
      reviews = responses[1];
      AcademicTerm.fillFilter(term,courses);
      paint();
    } catch (error) {
      if (ticket === loading) status.textContent = error.message;
    } finally {
      if (ticket === loading) refresh.disabled = false;
    }
  }
  function start(heading, html, primary, action, allowReject) {
    if (dialog.open) return;
    active = action;
    field('registrarDialogTitle').textContent = heading;
    body.innerHTML = html;
    message.textContent = '';
    approve.hidden = !primary;
    approve.textContent = primary || '';
    reject.hidden = !allowReject;
    cancel.textContent = primary ? '取消' : '关闭';
    dialog.showModal();
  }

  function changesTable(changes) {
    return '<div class="table-scroll registrar-comparison" tabindex="0" role="region" aria-label="更正前后成绩"><table class="table"><thead><tr>' +
      '<th scope="col">学生</th><th scope="col">已公布</th><th scope="col">更正后</th></tr></thead><tbody>' +
      changes.map(function (row) {
        return '<tr><td>' + esc(row.name || '') + '<div class="cell-sub">' + esc(row.studentNo || '') + '</div></td>' +
          '<td><strong>' + esc(row.before ?? '—') + '</strong><div class="cell-sub">' + esc(row.beforeParts) + '</div></td>' +
          '<td><strong>' + esc(row.after ?? '—') + '</strong><div class="cell-sub">' + esc(row.afterParts) + '</div></td></tr>';
      }).join('') + '</tbody></table></div>';
  }

  function viewReview(item) {
    var pending = item.status === 'pending';
    var reviewStatus = item.status === 'approved' ? '已批准并公布' : '已驳回';
    start(item.courseName + ' · ' + item.className, '<p class="message-text">' + esc(item.reason) + '</p>' +
      changesTable(item.changes) + (pending ? '<label class="publication-note-field">审批意见<textarea class="input" id="registrarNote" rows="3" maxlength="500"></textarea></label>' :
        '<p class="message-text">' + reviewStatus + ' · ' + esc(item.reviewedAt) + '</p><p>' + esc(item.reviewNote) + '</p>'),
      pending ? '批准并公布' : null,
      function (accepted) { return API.post('registrar/corrections/' + item.id, {approve:accepted,note:field('registrarNote').value}); },
      pending);
  }

  content.addEventListener('click', function (event) {
    var button = event.target.closest('button');
    if (!button) return;
    if (button.dataset.exams) {
      ExamAssessments.open({sheetId:button.dataset.exams,title:button.dataset.class + ' · 确认考试结果',office:true});
      return;
    }
    if (button.dataset.review) {
      viewReview(reviews.find(function (item) { return item.id === Number(button.dataset.review); }));
      return;
    }
    var course = courses.find(function (item) { return item.courseId === Number(button.dataset.deadline || button.dataset.archive); });
    if (!course) return;
    if (button.dataset.deadline) {
      var previous = course.deadline ? course.deadline.slice(0,16).replace(' ','T') : '';
      start(title(course), '<label>录分截止时间（北京时间）<input type="datetime-local" class="input" id="registrarDeadline" value="' +
        esc(previous) + '"></label><p class="m-foot">留空表示不限制首次录分和确认时间。</p>', '保存截止时间',
      function () {
        var value = field('registrarDeadline').value;
        return API.put('registrar/courses/' + course.courseId + '/deadline',{before:course.deadline,deadline:value||null});
      });
    } else {
      var archiving = !course.archivedAt;
      start(title(course), archiving ? '<p>归档后，本课程的成绩单与成员进入只读状态。</p>' :
        '<label>恢复说明<textarea class="input" id="registrarArchiveReason" rows="3" maxlength="50"></textarea></label>',
      archiving ? '确认归档' : '解除归档', function () {
        return API.post('registrar/courses/' + course.courseId + '/archive',
          {archive:archiving,reason:archiving?'':field('registrarArchiveReason').value});
      });
    }
  });

  async function write(accepted) {
    if (writing) return;
    writing = true;
    approve.disabled = reject.disabled = cancel.disabled = true;
    message.textContent = '正在处理…';
    try {
      await active(accepted);
      dialog.close();
      load();
    } catch (error) {
      message.textContent = error.message;
    } finally {
      writing = false;
      approve.disabled = reject.disabled = cancel.disabled = false;
    }
  }
  approve.addEventListener('click', function () { write(true); });
  reject.addEventListener('click', function () { write(false); });
  cancel.addEventListener('click', function () { dialog.close(); });
  dialog.addEventListener('cancel', function (event) { if (writing) event.preventDefault(); });
  refresh.addEventListener('click', load);
  term.addEventListener('change', function () { if (!refresh.disabled) paint(); });
  nav.addEventListener('click', function (event) {
    var button = event.target.closest('[data-view]');
    if (!button) return;
    mode = button.dataset.view;
    nav.querySelectorAll('[data-view]').forEach(function (item) {
      var selected = item.dataset.view === mode;
      item.setAttribute('aria-pressed', String(selected));
      item.classList.toggle('btn-primary', selected);
      item.classList.toggle('btn-ghost', !selected);
    });
    load();
  });
  load();
})();

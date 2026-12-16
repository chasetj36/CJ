(function () {
  'use strict';
  var names = {absent:'缺考', deferred:'缓考', makeup:'补考', retake:'重修', deferred_exam:'缓考考试'};
  function label(kind) { return names[kind] || ''; }
  function display(score, kind) {
    if (!kind) return score;
    return score == null ? label(kind) : score + '（' + label(kind) + '）';
  }

  var dialog, content, chooser, status, current, list, busy, ticket = 0, submit;
  function field(id) { return dialog.querySelector('#' + id); }

  function build() {
    dialog = document.createElement('dialog');
    dialog.className = 'modal grade-trial-dialog';
    dialog.setAttribute('aria-labelledby','examTitle');
    dialog.innerHTML = '<h2 class="modal-title" id="examTitle">考试记录</h2>' +
      '<label>学生<select class="input" id="examStudent"></select></label>' +
      '<div id="examContent"></div><p role="status" class="save-status" id="examStatus"></p>' +
      '<div class="modal-foot"><button class="btn btn-ghost" id="examClose" type="button">关闭</button>' +
      '<button class="btn btn-primary" id="examSave" type="button" disabled>保存</button></div>';
    document.body.appendChild(dialog);
    content = field('examContent'); chooser = field('examStudent');
    status = field('examStatus'); submit = field('examSave');
    chooser.addEventListener('change', paint);
    field('examClose').addEventListener('click', function () { if (!busy) dialog.close(); });
    dialog.addEventListener('cancel', function (event) { if (busy) event.preventDefault(); });
    dialog.addEventListener('close', function () { ticket++; });
    submit.addEventListener('click', save);
  }

  function entryList(items, kind) {
    var esc = APP.esc;
    return items.map(function (item) {
      return '<li>' + esc(display(item.score,item.kind)) + ' · ' +
        esc(kind === 'attempt' ? item.recordedAt : item.publishedAt) +
        (item.note ? '<div class="cell-sub exam-note">' + esc(item.note) + '</div>' : '') + '</li>';
    }).join('') || '<li>暂无记录</li>';
  }

  function paint() {
    var student = list.find(function (item) { return String(item.studentId) === chooser.value; });
    submit.disabled = !student || busy || (current.office && !student.attempts.length);
    submit.textContent = current.office ? '确认并公布' : '保存原始记录';
    if (!student) {
      content.textContent = '本班暂无学生。';
      return;
    }
    var esc = APP.esc;
    var form = current.office ?
      '<label>结果来源<select class="input" id="examKind">' +
        student.attempts.map(function (item) {
          return '<option value="' + item.id + '">' + esc(display(item.score,item.kind) + ' · ' + item.recordedAt) + '</option>';
        }).join('') + '</select></label>' :
      '<label>记录类型<select class="input" id="examKind">' + Object.keys(names).map(function (kind) {
        return '<option value="' + kind + '">' + label(kind) + '</option>';
      }).join('') + '</select></label>';
    content.innerHTML = '<p class="m-foot">原公布成绩 ' + esc(student.original ?? '未公布') + '</p>' +
      '<div class="exam-entry">' + form +
      '<label id="examScoreField">' + (current.office ? '最终成绩' : '实得分') +
      '<input id="examScore" class="input" type="number" min="0" step="any"></label>' +
      '<label>说明<textarea id="examNote" class="input" maxlength="500" rows="2"></textarea></label></div>' +
      '<details class="exam-history" open><summary>原始记录（' + student.attempts.length + '）</summary><ul>' +
      entryList(student.attempts,'attempt') + '</ul></details>' +
      '<details class="exam-history"><summary>教务公布记录（' + student.decisions.length + '）</summary><ul>' +
      entryList(student.decisions,'decision') + '</ul></details>';
    function setScoreInput() {
      var selection = field('examKind').value;
      var selected = current.office ? student.attempts.find(function (item) { return String(item.id) === selection; }) : null;
      var kind = current.office ? selected?.kind : selection;
      var noScore = kind == null || kind === 'absent' || kind === 'deferred';
      field('examScoreField').hidden = noScore;
      field('examScore').value = selected?.score ?? '';
    }
    field('examKind').addEventListener('change',setScoreInput);
    setScoreInput();
  }

  function endpoint() {
    return current.office ? 'registrar/exam-records/' + current.sheetId : 'sheets/' + current.sheetId + '/exam-records';
  }

  async function load(selected) {
    var request = ++ticket;
    status.textContent = '正在读取考试记录…';
    submit.disabled = true;
    try {
      var results = await API.get(endpoint());
      if (request !== ticket) return;
      list = results;
      chooser.replaceChildren();
      list.forEach(function (item) { chooser.add(new Option(item.studentNo + ' · ' + item.name,item.studentId)); });
      if (list.some(function (item) { return String(item.studentId) === selected; })) chooser.value = selected;
      status.textContent = '';
      paint();
    } catch (error) {
      if (request === ticket) status.textContent = error.message;
    }
  }

  async function save() {
    if (busy || submit.disabled) return;
    var student = list.find(function (item) { return String(item.studentId) === chooser.value; });
    if (!student) return;
    if (!field('examScoreField').hidden && field('examScore').value === '') {
      status.textContent = '请填写分数。';
      field('examScore').focus();
      return;
    }
    var value = field('examScoreField').hidden ? null : Number(field('examScore').value);
    var kind = field('examKind').value, note = field('examNote').value;
    var payload = current.office
      ? {attemptId:Number(kind),before:student.decisions[0]?.id ?? null,finalScore:value,note:note}
      : {studentId:student.studentId,kind:kind,score:value,note:note};
    busy = true;
    submit.disabled = chooser.disabled = true;
    status.textContent = '正在保存…';
    try {
      await API.post(endpoint(),payload);
      busy = false;
      await load(String(student.studentId));
      if (!submit.disabled || current.office) status.textContent = current.office ? '已公布确认结果。' : '已保存原始记录。';
    } catch (error) {
      status.textContent = error.message;
    } finally {
      busy = false;
      chooser.disabled = false;
      submit.disabled = current.office && !student.attempts.length;
    }
  }

  function open(options) {
    if (!dialog) build();
    if (dialog.open) return;
    current = options;
    field('examTitle').textContent = options.title;
    chooser.replaceChildren(); content.replaceChildren();
    dialog.showModal();
    load(null);
  }

  window.ExamAssessments = {label:label,display:display,open:open};
})();

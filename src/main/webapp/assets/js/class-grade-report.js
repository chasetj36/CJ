(function () {
  'use strict';

  var params = new URLSearchParams(window.location.search);
  var courseId = params.get('course');
  var groupIds = Array.from(new Set(params.getAll('group')));
  var back = document.getElementById('backToWorkspace');
  var status = document.getElementById('reportStatus');
  var content = document.getElementById('reportContent');
  var jump = document.getElementById('reportJump');
  var sectionTemplate = document.getElementById('classReportSection');
  var printButton = document.getElementById('printReport');
  var retryButton = document.getElementById('retryReport');
  var loading = false;

  function validId(value) { return /^[1-9][0-9]*$/.test(value || ''); }
  if (!validId(courseId) || !groupIds.length || !groupIds.every(validId)) {
    back.textContent = '返回我的课程';
    status.textContent = '请从课程工作台选择要导出的班级成绩单。';
    return;
  }
  var returnGroup = params.get('returnGroup');
  back.href = 'workspace.html?course=' + courseId + '&group=' +
    (validId(returnGroup) ? returnGroup : groupIds[0]);

  function showReport(course, groups, teacher) {
    document.title = course.name + ' · ' + (groups.length === 1 ? groups[0].className : groups.length + ' 个班级') + '成绩单';
    var createdAt = new Intl.DateTimeFormat('zh-CN', { dateStyle: 'medium', timeStyle: 'short', hour12: false }).format(new Date());

    groups.forEach(function (group) {
      var section = sectionTemplate.content.firstElementChild.cloneNode(true);
      section.id = 'report-group-' + group.classId;

      section.querySelector('[data-report="title"]').textContent = group.className;
      section.querySelector('[data-report="course"]').textContent = course.code + ' · ' + course.name;
      section.querySelector('[data-report="term"]').textContent = AcademicTerm.label(course.termCode);
      section.querySelector('[data-report="teacher"]').textContent = teacher.displayName;
      section.querySelector('[data-report="confirmedAt"]').textContent = group.confirmedAt || '—';
      section.querySelector('[data-report="count"]').textContent = '已确认 · 共 ' + group.rows.length + ' 人';
      section.querySelector('[data-report="time"]').textContent = '生成时间：' + createdAt;

      var grades = section.querySelector('[data-report="grades"]');
      group.rows.forEach(function (student) {
        var row = grades.insertRow();
        [student.studentNo, student.displayName,
          student.examSource ? ExamAssessments.display(student.examScore,student.examSource) : student.score].forEach(function (value) {
          row.insertCell().textContent = value;
        });
      });

      content.appendChild(section);
      if (groups.length > 1) {
        var link = document.createElement('a');
        link.href = '#' + section.id;
        link.textContent = group.className;
        jump.appendChild(link);
      }
    });
    status.hidden = true;
    printButton.hidden = false;
    content.hidden = false;
    jump.hidden = groups.length < 2;
  }

  async function loadReport(printAfterLoad) {
    if (loading) return;
    loading = true;
    retryButton.hidden = true;
    printButton.disabled = true;
    content.hidden = true;
    content.replaceChildren();
    jump.hidden = true;
    jump.replaceChildren();
    status.hidden = false;
    status.textContent = printAfterLoad ? '正在核对所选班级的成绩单状态…' : '正在读取已确认的班级成绩单…';

    try {
      var teacher = await API.get('me');
      if (teacher.role !== 'TEACHER') {
        status.textContent = '班级成绩单仅供该课程的任课教师查看。';
        return;
      }
      var course = await API.get('courses/' + courseId, { report: Date.now() });
      if (String(course.teacherId) !== String(teacher.accountId)) {
        status.textContent = '班级成绩单仅供该课程的任课教师查看。';
        return;
      }

      var byId = new Map((course.sheets || []).map(function (group) { return [String(group.classId), group]; }));
      var groups = groupIds.map(function (id) { return byId.get(id); });
      var problems = [];
      if (groups.includes(undefined)) problems.push('所选班级中有分组已不存在');
      groups.filter(Boolean).forEach(function (group) {
        if (!group.sheetId || group.status !== 'confirmed') {
          problems.push(group.className + '须最终确认后才能导出');
        } else if (!group.rows || !group.rows.length || group.rows.length !== group.memberCount ||
                   group.rows.some(function (row) { return !row.examSource && !Number.isFinite(row.score); })) {
          problems.push(group.className + '的成绩单数据未齐备');
        }
      });
      if (problems.length) {
        status.textContent = problems.join('；') + '。请返回工作台重新选择班级。';
        return;
      }
      showReport(course, groups, teacher);
      if (printAfterLoad) window.print();
    } catch (error) {
      if (error.code === 'UNAUTHORIZED' || error.code === 'PWD_CHANGE_REQUIRED') return;
      status.textContent = '成绩单读取失败：' + error.message;
      retryButton.hidden = false;
    } finally {
      loading = false;
      printButton.disabled = false;
      printButton.hidden = content.hidden;
    }
  }

  printButton.addEventListener('click', function () { loadReport(true); });
  retryButton.addEventListener('click', function () { loadReport(false); });
  window.addEventListener('pageshow', function (event) {
    if (event.persisted) loadReport(false);
  });
  loadReport(false);
})();

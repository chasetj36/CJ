(function () {
  'use strict';

  var content = document.getElementById('reportContent');
  var status = document.getElementById('reportStatus');
  var print = document.getElementById('printReport');
  var printControls = document.getElementById('reportPrintControls');
  var withDetails = document.getElementById('reportWithDetails');
  var retry = document.getElementById('retryReport');
  var grades = document.getElementById('reportGrades');
  var term = new URLSearchParams(window.location.search).get('term') ?? 'all';
  if (term !== 'all') {
    document.getElementById('backToGrades').href = 'my-grades.html?' + new URLSearchParams({ term: term });
  }

  function appendComponents(group, course) {
    var components = course.components;
    if (!components || course.examSource) return;

    var parts = components.parts;
    if (parts == null && components.usualWeight != null) {
      parts = [
        { name: '平时成绩', score: components.usualScore, weight: components.usualWeight },
        { name: '期末成绩', score: components.examScore, weight: 100 - components.usualWeight }
      ];
    }
    if (!parts?.length) return;

    var row = group.insertRow();
    row.className = 'report-components-row';
    row.hidden = !withDetails.checked;
    var cell = row.insertCell();
    cell.colSpan = 4;

    var list = document.createElement('dl');
    list.className = 'report-components';
    list.setAttribute('aria-label', '已公布分项成绩');
    parts.forEach(function (part) {
      var item = document.createElement('div');
      var name = document.createElement('dt');
      name.textContent = part.name;
      var value = document.createElement('dd');
      var score = document.createElement('strong');
      score.textContent = part.score == null || part.score === '' ? '未留存' : part.score;
      var weight = document.createElement('span');
      weight.textContent = part.weight == null ? '权重未留存' : '权重 ' + part.weight + '%';
      value.append(score, weight);
      item.append(name, value);
      list.appendChild(item);
    });
    cell.appendChild(list);
  }

  function showReport(profile, rows) {
    document.getElementById('reportName').textContent = profile.name;
    document.getElementById('reportStudentNo').textContent = profile.studentNo;
    document.getElementById('reportClass').textContent = profile.className;
    document.getElementById('reportTerm').textContent = term === 'all' ? '全部学期' : AcademicTerm.label(term);
    document.getElementById('reportCount').textContent = '已公布成绩 · 共 ' + rows.length + ' 门课程';
    document.getElementById('reportTime').textContent = '生成时间：' +
      new Intl.DateTimeFormat('zh-CN', { dateStyle: 'medium', timeStyle: 'short', hour12: false }).format(new Date());

    var showRowTerm = term === 'all' && rows.some(function (course) { return course.termCode; });
    rows.forEach(function (course) {
      var group = grades.createTBody();
      group.className = 'report-course';
      var row = group.insertRow();
      var courseCell = row.insertCell();
      courseCell.textContent = course.name;
      if (showRowTerm) {
        var caption = document.createElement('small');
        caption.className = 'report-course-term';
        caption.textContent = AcademicTerm.label(course.termCode);
        courseCell.appendChild(caption);
      }
      [course.teacher, ExamAssessments.display(course.score,course.examSource), course.publishedAt].forEach(function (value) {
        row.insertCell().textContent = value == null || value === '' ? '—' : value;
      });
      appendComponents(group, course);
    });
    content.hidden = false;
    status.hidden = true;
    printControls.hidden = false;
  }

  function loadReport() {
    retry.hidden = true;
    printControls.hidden = true;
    content.hidden = true;
    Array.from(grades.tBodies).forEach(function (group) { group.remove(); });
    status.hidden = false;
    status.textContent = '正在读取本人已公布的成绩…';

    Promise.all([API.get('profile'), API.get('my/grades')]).then(function (data) {
      var published = data[1].filter(function (course) {
        return AcademicTerm.includes(course, term) && course.published === true && (course.examSource || course.score != null && course.score !== '');
      });
      if (!published.length) {
        status.textContent = term === 'all' ? '暂无已公布成绩，教师确认成绩后即可导出。' :
          '所选学期暂无已公布成绩。';
        return;
      }
      showReport(data[0], published);
    }).catch(function (error) {
      if (error.code === 'UNAUTHORIZED' || error.code === 'PWD_CHANGE_REQUIRED') return;
      if (error.code === 'FORBIDDEN') {
        status.textContent = '个人成绩报告仅供学生本人查看。';
        return;
      }
      status.textContent = '成绩报告加载失败：' + error.message;
      retry.hidden = false;
    });
  }

  retry.addEventListener('click', loadReport);
  printControls.addEventListener('change', function () {
    grades.querySelectorAll('.report-components-row').forEach(function (row) {
      row.hidden = !withDetails.checked;
    });
  });
  print.addEventListener('click', function () { window.print(); });
  window.addEventListener('pageshow', function (event) {
    if (event.persisted) loadReport();
  });
  loadReport();
})();

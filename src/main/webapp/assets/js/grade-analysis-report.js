(function () {
  'use strict';

  var params = new URLSearchParams(window.location.search);
  var courseId = params.get('course'), groupId = params.get('group'), returnGroup = params.get('returnGroup');
  var api = window.API, analysis = window.GradeAnalysis;
  var loading = false;
  function field(id) { return document.getElementById(id); }
  function validId(id) { return /^[1-9][0-9]*$/.test(id || ''); }

  var back = field('backToWorkspace'), status = field('reportStatus'), content = field('reportContent');
  var printButton = field('printReport'), retry = field('retryReport');
  if (!validId(courseId) || (groupId !== null && !validId(groupId))) {
    back.textContent = '返回我的课程';
    status.textContent = '请从课程工作台的成绩分析窗口打开报告。';
    return;
  }

  var backParams = new URLSearchParams({ course: courseId });
  if (validId(returnGroup || groupId)) backParams.set('group', returnGroup || groupId);
  back.href = 'workspace.html?' + backParams.toString();

  function render(course, teacher, data, groups) {
    var summary = analysis.summarize(groups, data.maximum, data.pass);
    field('reportCourse').textContent = course.code + ' · ' + course.name;
    field('reportTerm').textContent = AcademicTerm.label(course.termCode);
    field('reportTeacher').textContent = teacher.displayName;
    field('reportScope').textContent = groupId ? groups[0].name : '全部可统计班级（' + groups.length + ' 个）';
    field('reportPolicy').textContent = data.policy;
    field('reportNotice').textContent = data.notice;
    field('reportNotice').hidden = !data.notice;
    field('reportTime').textContent = '生成时间：' +
      new Intl.DateTimeFormat('zh-CN', { dateStyle: 'medium', timeStyle: 'short', hour12: false }).format(new Date());

    var metrics = field('reportMetrics'), bands = field('reportBands');
    metrics.replaceChildren();
    bands.replaceChildren();
    analysis.metricValues(summary).forEach(function (metric) {
      var item = document.createElement('div'), label = document.createElement('dt'), value = document.createElement('dd');
      label.textContent = metric[0];
      value.textContent = metric[1];
      if (metric[2]) {
        var detail = document.createElement('small');
        detail.textContent = metric[2];
        value.appendChild(detail);
      }
      item.append(label, value);
      metrics.appendChild(item);
    });
    analysis.bandValues(summary).forEach(function (band) {
      var row = bands.insertRow();
      [band.label, band.count, band.percentage].forEach(function (value) { row.insertCell().textContent = value; });
    });

    var classes = field('reportClassRows'), total = field('reportClassTotal');
    classes.replaceChildren();
    total.replaceChildren();
    field('reportClasses').hidden = groups.length < 2;
    if (groups.length > 1) {
      groups.forEach(function (group) {
        analysis.appendClassSummary(classes, group.name, analysis.summarize([group], data.maximum, data.pass));
      });
      analysis.appendClassSummary(total, '合计', summary);
    }
    content.hidden = false;
    status.hidden = true;
  }

  async function load(printAfterLoad) {
    if (loading) return;
    loading = true;
    printButton.hidden = true;
    retry.hidden = true;
    content.hidden = true;
    status.hidden = false;
    status.textContent = printAfterLoad ? '正在核对最新确认状态…' : '正在读取已确认成绩…';

    try {
      var teacher = await api.get('me');
      if (teacher.role !== 'TEACHER') {
        status.textContent = '课程成绩分析报告仅供任课教师查看。';
        return;
      }
      var course = await api.get('courses/' + courseId, { report: Date.now() });
      if (String(course.teacherId) !== String(teacher.accountId)) {
        status.textContent = '课程成绩分析报告仅供任课教师查看。';
        return;
      }
      var data = analysis.snapshot(course);
      var groups = groupId ? data.groups.filter(function (group) { return group.id === groupId; }) : data.groups;
      if (!groups.length) {
        status.textContent = groupId ? '所选班级当前没有可统计的已确认成绩，请返回工作台核对。' :
          data.notice || '本课程暂无可统计成绩。';
        return;
      }
      render(course, teacher, data, groups);
      if (printAfterLoad) window.print();
    } catch (error) {
      if (error.code === 'UNAUTHORIZED' || error.code === 'PWD_CHANGE_REQUIRED') return;
      if (error.status === 403 || error.status === 404) {
        status.textContent = '课程成绩分析报告仅供任课教师查看。';
        return;
      }
      status.textContent = '分析报告读取失败。' + error.message;
      retry.hidden = false;
    } finally {
      loading = false;
      printButton.hidden = content.hidden;
    }
  }

  printButton.addEventListener('click', function () { load(true); });
  retry.addEventListener('click', function () { load(false); });
  window.addEventListener('pageshow', function (event) { if (event.persisted) load(false); });
  load(false);
})();

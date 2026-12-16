(function () {
  'use strict';

  var format = new Intl.NumberFormat('zh-CN', { maximumFractionDigits: 2 });
  var bands = [
    { threshold: 90, label: '≥90%' },
    { threshold: 80, label: '80%–＜90%' },
    { threshold: 70, label: '70%–＜80%' },
    { threshold: 60, label: '60%–＜70%' },
    { threshold: 0, label: '＜60%' }
  ];

  function units(score) {
    return Math.round(score * 100);
  }

  function readGroup(group, maximum) {
    if (!group.rows || !group.rows.length || group.rows.length !== group.memberCount) return null;
    var scores = group.rows.filter(function (row) { return !row.examSource || row.examScore != null; })
      .map(function (row) { return row.examSource ? row.examScore : row.score; });
    if (!scores.length) return null;
    if (scores.some(function (score) { return !Number.isFinite(score) || score < 0 || score > maximum; })) return null;
    return { id: String(group.classId), name: group.className, scores: scores.map(units) };
  }

  function summarize(groups, maximum, pass) {
    var count = 0, total = 0, passed = 0, highest = 0, lowest = maximum;
    var distribution = bands.map(function () { return 0; });
    groups.forEach(function (group) {
      group.scores.forEach(function (score) {
        count++;
        total += score;
        if (score >= pass) passed++;
        highest = Math.max(highest, score);
        lowest = Math.min(lowest, score);
        // Stored scores have at most two decimals. Integer comparison keeps band boundaries exact.
        var band = bands.findIndex(function (range) { return score * 100 >= maximum * range.threshold; });
        distribution[band]++;
      });
    });
    return { count: count, average: total / count, passed: passed, highest: highest, lowest: lowest, distribution: distribution };
  }

  function scoreText(units) {
    return format.format(units / 100);
  }

  function passRate(summary) {
    return format.format(summary.passed * 100 / summary.count) + '%';
  }

  function snapshot(course) {
    var confirmed = (course.sheets || []).filter(function (group) {
      return group.status === 'confirmed' && group.sheetId > 0;
    });
    if (!confirmed.length) {
      return { groups: [], notice: '本课程暂无已确认班级。完成最终确认后可查看分析。' };
    }
    if (!Number.isFinite(course.maxScore) || course.maxScore <= 0 ||
        !Number.isFinite(course.passScore) || course.passScore < 0 || course.passScore > course.maxScore) {
      throw new Error('请核对课程满分和及格线。');
    }
    var groups = confirmed.map(function (group) { return readGroup(group, course.maxScore); }).filter(Boolean);
    var incomplete = confirmed.length - groups.length;
    return {
      groups: groups,
      maximum: units(course.maxScore),
      pass: units(course.passScore),
      notice: incomplete ? '有 ' + incomplete + ' 个已确认班级的成绩不完整，请核对成绩单。' : '',
      policy: '仅统计当前已确认的班级 · 满分 ' + format.format(course.maxScore) +
        ' · 及格线 ' + format.format(course.passScore) +
        (confirmed.some(function (group) { return group.rows?.some(function (row) { return row.examSource; }); }) ?
          ' · 缺考或缓考无分数时不计入统计' : '')
    };
  }

  function metricValues(summary) {
    return [
      ['统计人数', summary.count + ' 人'],
      ['平均分', scoreText(summary.average)],
      ['及格率', passRate(summary), summary.passed + ' / ' + summary.count + ' 人'],
      ['最高分', scoreText(summary.highest)],
      ['最低分', scoreText(summary.lowest)]
    ];
  }

  function bandValues(summary) {
    return bands.map(function (band, index) {
      var count = summary.distribution[index], proportion = count * 100 / summary.count;
      return { label: band.label, count: count, width: proportion, percentage: format.format(proportion) + '%' };
    });
  }

  function appendClassSummary(section, name, summary) {
    var row = section.insertRow();
    var heading = document.createElement('th');
    heading.scope = 'row';
    heading.textContent = name;
    row.appendChild(heading);
    [summary.count, scoreText(summary.average), summary.passed, passRate(summary)].forEach(function (value) {
      row.insertCell().textContent = value;
    });
  }

  function bind(dialog) {
    function field(id) { return dialog.querySelector('#' + id); }

    var title = field('analysisCourse'), status = field('analysisStatus'), body = field('analysisBody');
    var scope = field('analysisScope'), coverage = field('analysisCoverage'), policy = field('analysisPolicy');
    var metrics = field('analysisMetrics'), distribution = field('analysisBands'), retry = field('analysisRetry');
    var comparison = field('analysisComparison'), overview = field('analysisOverview');
    var overviewButton = field('analysisShowOverview'), comparisonButton = field('analysisShowComparison');
    var exportLink = field('analysisExport');
    var maximum, pass, groups, request = 0, currentCourseId, wanted;

    function updateExport() {
      if (!exportLink) return;
      var compare = comparison && !comparison.hidden;
      exportLink.hidden = !groups.length || (compare && groups.length < 2);
      var params = new URLSearchParams({ course: currentCourseId });
      if (wanted) params.set('returnGroup', wanted);
      if (!compare && scope.value !== 'all') params.set('group', scope.value);
      exportLink.href = 'grade-analysis-report.html?' + params.toString();
    }

    function selectView(compare) {
      overview.hidden = compare;
      comparison.hidden = !compare;
      overviewButton.setAttribute('aria-pressed', String(!compare));
      comparisonButton.setAttribute('aria-pressed', String(compare));
      overviewButton.classList.toggle('btn-primary', !compare);
      overviewButton.classList.toggle('btn-ghost', compare);
      comparisonButton.classList.toggle('btn-primary', compare);
      comparisonButton.classList.toggle('btn-ghost', !compare);
      updateExport();
    }

    function paintComparison() {
      var rows = field('analysisComparisonRows'), totals = field('analysisComparisonTotal');
      var hasMultiple = groups.length > 1;
      field('analysisComparisonEmpty').hidden = hasMultiple;
      field('analysisComparisonTable').hidden = !hasMultiple;
      rows.replaceChildren();
      totals.replaceChildren();
      if (!hasMultiple) return;
      groups.forEach(function (group) {
        appendClassSummary(rows, group.name, summarize([group], maximum, pass));
      });
      appendClassSummary(totals, '合计', summarize(groups, maximum, pass));
    }

    function paint() {
      var chosen = scope.value === 'all' ? groups : groups.filter(function (group) { return group.id === scope.value; });
      var summary = summarize(chosen, maximum, pass);
      coverage.textContent = '已纳入 ' + chosen.length + ' 个班级';
      metrics.innerHTML = metricValues(summary).map(function (metric) {
        return '<div><dt>' + metric[0] + '</dt><dd>' + metric[1] +
          (metric[2] ? '<small>' + metric[2] + '</small>' : '') + '</dd></div>';
      }).join('');
      distribution.innerHTML = bandValues(summary).map(function (band) {
        return '<li><span>' + band.label + '</span>' +
          '<span class="analysis-band-track" aria-hidden="true"><span style="width:' + band.width + '%"></span></span>' +
          '<span class="analysis-band-count">' + band.count + ' 人 · ' + band.percentage + '</span></li>';
      }).join('');
      updateExport();
    }

    function load() {
      var ticket = ++request;
      body.hidden = true;
      retry.hidden = true;
      if (exportLink) exportLink.hidden = true;
      title.textContent = '';
      status.textContent = '正在读取已确认成绩…';

      API.get('courses/' + currentCourseId).then(function (course) {
        if (!dialog.open || ticket !== request) return;
        title.textContent = AcademicTerm.offeringName(course);
        var data = snapshot(course);
        maximum = data.maximum;
        pass = data.pass;
        groups = data.groups;
        status.textContent = data.notice;
        if (!groups.length) {
          retry.hidden = !data.maximum;
          return;
        }
        scope.replaceChildren(new Option('全部可统计班级', 'all'));
        groups.forEach(function (group) { scope.add(new Option(group.name, group.id)); });
        if (groups.some(function (group) { return group.id === wanted; })) scope.value = wanted;
        policy.textContent = data.policy;
        paint();
        if (comparison) {
          paintComparison();
          selectView(false);
        }
        body.hidden = false;
      }).catch(function (error) {
        if (!dialog.open || ticket !== request || error.code === 'UNAUTHORIZED' || error.code === 'PWD_CHANGE_REQUIRED') return;
        status.textContent = '成绩分析读取失败。' + error.message;
        retry.hidden = false;
      });
    }

    scope.addEventListener('change', paint);
    if (comparison) {
      field('analysisViews').hidden = false;
      overviewButton.addEventListener('click', function () { selectView(false); });
      comparisonButton.addEventListener('click', function () { selectView(true); });
    }
    retry.addEventListener('click', load);
    field('analysisClose').addEventListener('click', function () { dialog.close(); });
    return function (courseId, classId) {
      currentCourseId = courseId;
      wanted = String(classId || '');
      dialog.showModal();
      load();
    };
  }

  window.GradeAnalysis = {
    bind: bind, snapshot: snapshot, summarize: summarize,
    metricValues: metricValues, bandValues: bandValues, appendClassSummary: appendClassSummary
  };
})();

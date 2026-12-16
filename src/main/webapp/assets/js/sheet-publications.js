(function () {
  'use strict';

  function versionLabel(entry) {
    return entry.source === 'baseline' ? '历史基线' : entry.publishedAt + ' · 版本 ' + entry.version;
  }

  function scoreCells(student) {
    var parts = student?.components;
    return [student?.score ?? null, parts?.usualScore ?? null, parts?.examScore ?? null, parts?.usualWeight ?? null,
      parts?.parts ?? null];
  }

  function gradeText(value, index) {
    if (value === null) return '—';
    if (index === 4) return GradeCalculation.partSummary(value);
    return index === 3 ? value + '% / ' + (100 - value) + '%' : String(value);
  }

  function versionChanges(older, newer) {
    var before = new Map(older.rows.map(function (row) { return [row.studentId, row]; }));
    var after = new Map(newer.rows.map(function (row) { return [row.studentId, row]; }));
    var ids = new Set([...after.keys(), ...before.keys()]);
    var rows = [];
    ids.forEach(function (id) {
      var previous = before.get(id), current = after.get(id);
      var oldGrades = scoreCells(previous), newGrades = scoreCells(current);
      var changed = oldGrades.map(function (value, index) {
        var next = newGrades[index];
        if (index === 4) return !GradeCalculation.sameParts(value, next);
        return value === null || next === null ? value !== next : Number(value) !== Number(next);
      });
      if (previous && current && !changed.includes(true)) return;
      rows.push({
        student: current || previous, status: !previous ? '新增' : !current ? '移出' : '成绩变更',
        oldGrades: oldGrades, newGrades: newGrades, changed: changed
      });
    });
    return rows;
  }

  function downloadComparison(className, older, newer, differences) {
    var safeText = CsvDownload.safeText;
    var context = [safeText(newer.courseLabel), safeText(className), versionLabel(older), versionLabel(newer)];
    var headers = [
      '课程', '班级', '旧版本', '新版本', '学号', '姓名', '变化',
      '旧总评', '新总评', '旧平时分', '新平时分', '旧期末分', '新期末分',
      '旧平时权重(%)', '新平时权重(%)', '旧期末权重(%)', '新期末权重(%)'
    ];
    var hasCustom = differences.some(function (change) { return change.oldGrades[4] || change.newGrades[4]; });
    if (hasCustom) headers.push('旧自定义分项', '新自定义分项');
    var records = differences.map(function (difference) {
      var student = difference.student, oldGrades = difference.oldGrades, newGrades = difference.newGrades;
      var studentCode = student.studentNo ? '学号-' + student.studentNo : '账号 ' + student.studentId;
      var grades = oldGrades.slice(0, 4).flatMap(function (value, index) { return [value, newGrades[index]]; });
      grades.push(oldGrades[3] === null ? null : 100 - oldGrades[3], newGrades[3] === null ? null : 100 - newGrades[3]);
      if (hasCustom) grades.push(
        oldGrades[4] && safeText(GradeCalculation.partSummary(oldGrades[4])),
        newGrades[4] && safeText(GradeCalculation.partSummary(newGrades[4])));
      return context.concat([studentCode, safeText(student.name ?? ''), difference.status], grades);
    });
    CsvDownload.download([headers].concat(records), '公布差异-' + className + '-v' + older.version + '-v' + newer.version + '.csv');
  }

  function bind(dialog) {
    if (!dialog) return null;
    function field(id) { return dialog.querySelector('#' + id); }

    var controls = field('sheetPublicationControls'), selector = field('sheetPublicationVersion');
    var newer = field('sheetPublicationNewer'), older = field('sheetPublicationOlder'), retry = field('sheetPublicationRetry');
    var status = field('sheetPublicationStatus'), content = field('sheetPublicationContent');
    var body = field('sheetPublicationRows'), meta = field('sheetPublicationMeta'), note = field('sheetPublicationNote');
    var compareActions = field('sheetCompareActions'), comparePanel = field('sheetComparePanel');
    var pick = field('sheetComparePick'), clear = field('sheetCompareClear'), compareHint = field('sheetCompareHint');
    var exportButton = field('sheetCompareExport'), groupName = field('sheetPublicationsGroup');
    var sheetId, ticket = 0, pageIdx, cursors, nextBefore, retryRead, selected, pinned;

    function paintComparison() {
      if (!compareActions) return;
      exportButton.hidden = true;
      exportButton.onclick = null;
      var comparing = pinned && selected && pinned.version !== selected.version;
      field('sheetSnapshotTable').hidden = !!comparing;
      comparePanel.hidden = !comparing;
      clear.hidden = !pinned;
      pick.hidden = !!pinned;
      pick.disabled = !selected || (pageIdx === 0 && nextBefore === null && selector.options.length < 2);
      compareHint.textContent = pinned && !comparing
        ? '已选「' + versionLabel(pinned) + '」。切换另一个公布版本查看差异。' : '';
      if (!comparing) return;

      var older = pinned.version < selected.version ? pinned : selected;
      var newer = older === pinned ? selected : pinned;
      compareHint.textContent = versionLabel(older) + ' → ' + versionLabel(newer);
      var differences = versionChanges(older, newer);
      var hasCustom = differences.some(function (change) { return change.oldGrades[4] || change.newGrades[4]; });
      field('sheetCompareCustomColumn').hidden = !hasCustom;
      var updates = 0, additions = 0, removals = 0;
      var rows = field('sheetCompareRows');
      rows.replaceChildren();
      differences.forEach(function (difference) {
        var row = rows.insertRow();
        var student = difference.student;
        if (difference.status === '新增') additions++;
        else if (difference.status === '移出') removals++;
        else updates++;
        [student.studentNo || '账号 ' + student.studentId, student.name || '—', difference.status].forEach(function (value) {
          row.insertCell().textContent = value;
        });
        difference.newGrades.forEach(function (value, index) {
          if (!hasCustom && index === 4) return;
          var cell = row.insertCell();
          var current = gradeText(value, index);
          cell.textContent = difference.changed[index] ? gradeText(difference.oldGrades[index], index) + ' → ' + current : current;
          cell.classList.toggle('is-changed', difference.changed[index]);
        });
      });
      field('sheetCompareTable').hidden = !differences.length;
      if (differences.length) {
        exportButton.hidden = false;
        exportButton.onclick = function () { downloadComparison(groupName.textContent, older, newer, differences); };
      }
      field('sheetCompareSummary').textContent = differences.length
        ? '成绩变更 ' + updates + ' 人 · 新增 ' + additions + ' 人 · 移出 ' + removals + ' 人'
        : '两次公布的成绩和名单一致。';
    }

    function showSnapshot(snapshot) {
      selected = snapshot;
      body.replaceChildren();
      if (!snapshot) {
        status.textContent = '这张成绩单暂无可查看的公布记录。';
        return;
      }
      meta.textContent = snapshot.courseLabel + ' · ' + snapshot.teacherName + ' · 共 ' + snapshot.rows.length + ' 人' +
        (snapshot.source === 'baseline' ? ' · 历史基线' : '');
      note.textContent = snapshot.note;
      note.hidden = !snapshot.note;
      var hasCustom = snapshot.rows.some(function (student) { return student.components?.parts; });
      field('sheetSnapshotCustomColumn').hidden = !hasCustom;
      snapshot.rows.forEach(function (student) {
        var row = body.insertRow();
        var parts = student.components;
        var values = [
          student.studentNo || '账号 ' + student.studentId, student.name || '—', student.score,
          parts?.usualScore ?? '—', parts?.examScore ?? '—', gradeText(parts?.usualWeight ?? null, 3)
        ];
        if (hasCustom) values.push(gradeText(parts?.parts ?? null, 4));
        values.forEach(function (value) { row.insertCell().textContent = value; });
      });
      status.textContent = '';
      content.hidden = false;
      if (compareActions) compareActions.hidden = false;
      paintComparison();
    }

    function read(params, onSuccess) {
      var request = ++ticket;
      retry.hidden = true;
      retryRead = function () { read(params, onSuccess); };
      selector.disabled = newer.disabled = older.disabled = true;
      content.hidden = true;
      status.textContent = '正在读取公布记录…';
      API.get('sheets/' + sheetId + '/publications', params).then(function (page) {
        if (!dialog.open || request !== ticket) return;
        onSuccess(page);
        selector.disabled = !selector.options.length;
        newer.disabled = pageIdx === 0;
        older.disabled = nextBefore === null;
      }).catch(function (error) {
        if (!dialog.open || request !== ticket || error.code === 'UNAUTHORIZED' || error.code === 'PWD_CHANGE_REQUIRED') return;
        status.textContent = '公布记录读取失败。' + error.message;
        retry.hidden = false;
      });
    }

    function loadPage(index, before) {
      read({ before: before }, function (page) {
        pageIdx = index;
        cursors[index] = before;
        nextBefore = page.nextBefore;
        controls.hidden = index === 0 && !page.versions.length;
        selector.replaceChildren();
        page.versions.forEach(function (entry) {
          selector.add(new Option(versionLabel(entry), String(entry.version)));
        });
        showSnapshot(page.snapshot);
      });
    }

    selector.addEventListener('change', function () {
      read({ version: selector.value }, function (page) { showSnapshot(page.snapshot); });
    });
    older.addEventListener('click', function () { loadPage(pageIdx + 1, nextBefore); });
    newer.addEventListener('click', function () { loadPage(pageIdx - 1, cursors[pageIdx - 1]); });
    retry.addEventListener('click', function () { retryRead(); });
    if (compareActions) {
      pick.addEventListener('click', function () { pinned = selected; paintComparison(); });
      clear.addEventListener('click', function () { pinned = null; paintComparison(); });
    }
    field('sheetPublicationClose').addEventListener('click', function () { dialog.close(); });

    return function (group) {
      sheetId = group.sheetId;
      selected = pinned = null;
      cursors = [null];
      pageIdx = 0;
      nextBefore = null;
      controls.hidden = true;
      groupName.textContent = group.className;
      dialog.showModal();
      loadPage(0, null);
    };
  }

  window.SheetPublications = { bind: bind };
})();

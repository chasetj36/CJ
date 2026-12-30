(function () {
  'use strict';

  var headers = ['成绩单编号', '学号', '姓名', '分数'];
  var componentHeaders = headers.slice(0, 3).concat(['平时成绩', '期末成绩', '平时权重(%)']);
  var maxFileBytes = 1024 * 1024;
  var maxRecords = 5001;

  function sheetCode(sheet) { return '成绩单-' + sheet.sheetId; }
  function studentCode(student) { return '学号-' + student.studentNo; }
  function courseComponentHeaders(course) {
    if (!course.componentScheme) return componentHeaders;
    return headers.slice(0, 3).concat(course.componentScheme.map(function (part) {
      return '分项·' + part.name + ' (' + part.weight + '%)';
    }));
  }

  function downloadTemplate(course, sheet, includeComponents) {
    var fields = includeComponents ? courseComponentHeaders(course) : headers;
    var records = [fields].concat(sheet.rows.map(function (student) {
      var blanks = Array(fields.length - 3).fill('');
      return [sheetCode(sheet), studentCode(student), CsvDownload.safeText(student.displayName)].concat(blanks);
    }));
    var suffix = includeComponents ? '-分项录分模板.csv' : '-录分模板.csv';
    CsvDownload.download(records, course.code + '-' + sheet.className + suffix);
  }

  // Excel quotes CSV cells containing commas, quotes or line breaks.
  function readCsv(text) {
    text = text.replace(/^\uFEFF/, '').replace(/\r\n?/g, '\n');
    var records = [], cells = [], value = '', quoted = false, closedQuote = false;
    var line = 1, firstLine = 1;

    function endCell() {
      cells.push(value);
      value = '';
      closedQuote = false;
    }
    function endRecord() {
      endCell();
      if (cells.some(function (cell) { return cell.trim() !== ''; })) {
        if (records.length >= maxRecords) throw new Error('每次最多导入 5000 行学生成绩。');
        records.push({ line: firstLine, cells: cells });
      }
      cells = [];
    }

    for (var i = 0; i < text.length; i++) {
      var ch = text[i];
      if (quoted) {
        if (ch === '"' && text[i + 1] === '"') {
          value += '"';
          i++;
        } else if (ch === '"') {
          quoted = false;
          closedQuote = true;
        } else {
          value += ch;
          if (ch === '\n') line++;
        }
      } else if (ch === ',') {
        endCell();
      } else if (ch === '\n') {
        endRecord();
        firstLine = ++line;
      } else if (ch === '"' && !value && !closedQuote) {
        quoted = true;
      } else if (ch === '"' || closedQuote) {
        throw new Error('第 ' + line + ' 行引号格式有误，请重新保存为 CSV。');
      } else {
        value += ch;
      }
    }
    if (quoted) throw new Error('第 ' + firstLine + ' 行的引号没有闭合。');
    endRecord();
    return records;
  }

  function totalChange(row, validate) {
    if (!row.value) return null;
    var invalid = validate([row])[0];
    if (invalid) return invalid.reason;
    var after = String(Number(row.value));
    return row.before !== '' && Number(row.before) === Number(after) ? null : { value: after };
  }

  function componentChange(cells, before, original, course) {
    var usualText = cells[3].trim(), examText = cells[4].trim(), weightText = cells[5].trim();
    if (!usualText && !examText) return null;
    var weight = weightText === '' ? (course.usualWeight ?? 40) : Number(weightText);
    if ((weightText && !/^\d{1,3}$/.test(weightText)) || weight > 100) {
      return '平时权重须为 0 到 100 的整数。';
    }
    var maximum = Math.round(Number(course.maxScore) * 100);
    var usual = GradeCalculation.scoreUnits(usualText, maximum);
    var exam = GradeCalculation.scoreUnits(examText, maximum);
    if (Number.isNaN(usual) || Number.isNaN(exam)) {
      return '分项成绩须为 0 到 ' + course.maxScore + ' 分，最多两位小数。';
    }
    if ((weight > 0 && usual === null) || (weight < 100 && exam === null)) {
      return '请补齐所有权重大于 0% 的分项成绩。';
    }
    var value = GradeCalculation.weightedScore(usual ?? 0, exam ?? 0, weight, maximum, Number(course.decimalPlaces));
    var components = { usualScore: usual === null ? null : usual / 100, examScore: exam === null ? null : exam / 100,
      usualWeight: weight };
    if (before !== '' && Number(before) === Number(value) && original &&
        original.usualScore === components.usualScore && original.examScore === components.examScore &&
        original.usualWeight === weight) return null;
    return { value: value, components: components };
  }

  function customChange(cells, before, original, course) {
    var evaluated = GradeCalculation.evaluateParts(cells.slice(3), course.componentScheme, course);
    if (evaluated.error) return '分项成绩须为 0 到 ' + course.maxScore + ' 分，最多两位小数。';
    if (evaluated.incomplete) return '请补齐所有权重大于 0% 的分项成绩。';
    if (evaluated.result === '' || (before !== '' && Number(before) === Number(evaluated.result) &&
        GradeCalculation.sameParts(original?.parts, evaluated.components.parts))) return null;
    return { value: evaluated.result, components: evaluated.components };
  }

  function preview(text, sheet, course, validate) {
    var records = readCsv(text);
    var head = records.shift();
    function matchesHeader(fields) {
      return head && head.cells.length === fields.length && fields.every(function (label, i) {
        return head.cells[i].trim() === label;
      });
    }
    var fields = courseComponentHeaders(course);
    var hasComponents = matchesHeader(fields);
    var custom = hasComponents && Boolean(course.componentScheme);
    if (!hasComponents && !matchesHeader(headers)) {
      throw new Error('表头不匹配，请下载当前班级的模板，并保留模板的所有列。');
    }

    var expectedColumns = hasComponents ? fields.length : headers.length;

    var roster = new Map(sheet.rows.map(function (student) { return [studentCode(student), student]; }));
    var seen = new Set();
    var changes = [], errors = [], skipped = 0;
    records.forEach(function (record) {
      var cells = record.cells;
      var error;
      var key = (cells[1] || '').trim();
      var student = roster.get(key);
      if (cells.length !== expectedColumns) error = '列数不对，请保留模板的所有列。';
      else if (cells[0].trim() !== sheetCode(sheet)) error = '模板不属于当前成绩单。';
      else if (!student) error = '学号不属于当前班级，或已被改动。';
      else if (seen.has(key)) error = '学号重复。';
      else if (cells[2] !== CsvDownload.safeText(student.displayName) &&
               cells[2] !== String(student.displayName).replace(/\r\n?/g, '\n')) error = '姓名与学号不匹配。';
      else {
        seen.add(key);
        var row = { studentId: student.studentId, no: student.studentNo, name: student.displayName,
          before: student.score == null ? '' : String(student.score), value: cells[3].trim() };
        var parseComponents = custom ? customChange : componentChange;
        var change = hasComponents ? parseComponents(cells, row.before, student.components, course) : totalChange(row, validate);
        if (typeof change === 'string') error = change;
        else {
          if (change) changes.push(Object.assign(row, change));
          else skipped++;
          return;
        }
      }
      errors.push('第 ' + record.line + ' 行' + (student ? '（' + student.studentNo + ' ' + student.displayName + '）' : '') + '：' + error);
    });
    return { changes: changes, errors: errors, skipped: skipped, hasComponents: hasComponents, custom: custom };
  }

  async function fileText(file) {
    var buffer = await file.arrayBuffer();
    try {
      return new TextDecoder('utf-8', { fatal: true }).decode(buffer);
    } catch (error) {
      return new TextDecoder('gb18030', { fatal: true }).decode(buffer);
    }
  }

  function mount(options) {
    var dialog = document.getElementById('gradeImportDialog');
    if (!dialog) return;
    var fileInput = document.getElementById('gradeImportFile');
    var message = document.getElementById('gradeImportStatus');
    var errors = document.getElementById('gradeImportErrors');
    var table = document.getElementById('gradeImportPreview');
    var scroll = document.getElementById('gradeImportScroll');
    var componentColumns = table.querySelectorAll('[data-grade-component-column]');
    var customColumn = table.querySelector('#gradeImportCustomColumn');
    var body = table.querySelector('tbody');
    var save = document.getElementById('gradeImportSave');
    var sheet, version, changes = [], readId = 0;

    function resetPreview() {
      changes = [];
      errors.replaceChildren();
      errors.hidden = true;
      body.replaceChildren();
      scroll.hidden = true;
      save.disabled = true;
    }

    options.button.addEventListener('click', function () {
      var group = options.currentGroup();
      if (!group || !options.canStart(group)) return;
      sheet = group;
      version = group.version;
      fileInput.value = '';
      resetPreview();
      var course = options.course(), weight = course.usualWeight ?? 40;
      document.getElementById('gradeImportGroup').textContent = course.name + ' · ' + group.className;
      document.getElementById('gradeImportLegacyHint').hidden = Boolean(course.componentScheme);
      document.getElementById('gradeImportSchemeHint').hidden = !course.componentScheme;
      document.getElementById('gradeImportDefaultWeight').textContent = weight + '% / ' + (100 - weight) + '%';
      message.textContent = '选择已填写的 CSV 查看预览。';
      dialog.showModal();
    });

    document.getElementById('gradeImportTemplate').addEventListener('click', function () {
      downloadTemplate(options.course(), sheet);
    });
    document.getElementById('gradeImportComponentTemplate').addEventListener('click', function () {
      downloadTemplate(options.course(), sheet, true);
    });
    document.getElementById('gradeImportCancel').addEventListener('click', function () { dialog.close(); });
    dialog.addEventListener('close', function () {
      readId++;
      message.removeAttribute('aria-busy');
      fileInput.value = '';
      resetPreview();
    });

    fileInput.addEventListener('change', async function () {
      var request = ++readId;
      message.removeAttribute('aria-busy');
      resetPreview();
      var file = fileInput.files[0];
      if (!file) {
        message.textContent = '选择已填写的 CSV 查看预览。';
        return;
      }
      if (!/\.csv$/i.test(file.name) || file.size > maxFileBytes) {
        message.textContent = '请选择不超过 1 MB 的 CSV 文件。';
        return;
      }
      message.textContent = '正在核对文件内容…';
      try {
        message.setAttribute('aria-busy','true');
        var text = await fileText(file);
        if (request !== readId || !dialog.open) return;
        var result = preview(text, sheet, options.course(), options.validate);
        result.errors.forEach(function (error) {
          var li = document.createElement('li');
          li.textContent = error;
          errors.appendChild(li);
        });
        errors.hidden = !result.errors.length;
        componentColumns.forEach(function (column) { column.hidden = !result.hasComponents || result.custom; });
        customColumn.hidden = !result.custom;
        table.classList.toggle('has-components', result.hasComponents);
        result.changes.forEach(function (change) {
          var row = body.insertRow();
          var parts = change.components;
          var values = [change.no, change.name, change.before || '未录入'];
          if (parts?.parts) values.push(GradeCalculation.partSummary(parts.parts));
          else if (parts) {
            values.push(parts.usualScore ?? '—', parts.examScore ?? '—',
              parts.usualWeight + '% / ' + (100 - parts.usualWeight) + '%');
          }
          values.push(change.value);
          values.forEach(function (value) { row.insertCell().textContent = value; });
        });
        scroll.hidden = !result.changes.length;
        var replaced = result.changes.filter(function (row) { return row.before !== ''; }).length;
        message.textContent = sheet.className + ' · 变更 ' + result.changes.length + ' 人（含覆盖已有成绩 ' +
          replaced + ' 人） · 空白或未变 ' + result.skipped +
          ' 人 · 错误 ' + result.errors.length + ' 处。' +
          (result.errors.length ? '本次不会写入，请修正文件后重新选择。' : '');
        if (!result.errors.length && result.changes.length) {
          changes = result.changes;
          save.disabled = false;
        }
      } catch (error) {
        if (request !== readId || !dialog.open) return;
        message.textContent = '无法预览：' + error.message;
      } finally {
        if (request === readId) message.removeAttribute('aria-busy');
      }
    });

    save.addEventListener('click', function () {
      if (!changes.length || !options.canSave(sheet, version)) {
        message.textContent = '成绩单状态已变化，请关闭对话框并重新导入。';
        save.disabled = true;
        return;
      }
      var accepted = changes;
      dialog.close();
      options.save(sheet, accepted);
    });
  }

  window.GradeImport = { mount: mount };
})();

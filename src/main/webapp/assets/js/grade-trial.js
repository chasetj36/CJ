(function () {
  'use strict';

  function mount(options) {
    var dialog = document.getElementById('gradeTrialDialog');
    if (!dialog) return;
    function field(id) { return dialog.querySelector('#' + id); }

    var weightInput = field('gradeTrialWeight'), examWeight = field('gradeTrialExamWeight');
    var body = field('gradeTrialRows'), status = field('gradeTrialStatus');
    var replaceBox = field('gradeTrialReplaceChoice'), replace = field('gradeTrialReplace');
    var apply = field('gradeTrialApply');
    var group, version, maximum, decimals, rows = [], validWeight = null;
    var initialWeight, weightChanged, readOnly, course, scheme;
    var columns = field('gradeTrialColumns');

    function previewRow(row) {
      if (scheme) {
        if (readOnly) {
          row.inputs.forEach(function (input) { input.disabled = true; });
          row.result = '';
          return;
        }
        Object.assign(row, GradeCalculation.evaluateParts(row.inputs.map(function (input) { return input.value; }), scheme, course));
        row.output.textContent = row.error ? '分数有误' : row.incomplete ? '待补齐' : row.result || '—';
        return;
      }
      var effective = !weightChanged && row.saved ? row.saved.usualWeight : validWeight;
      var weights = [effective, 100 - effective];
      var valid = effective !== null;
      if (readOnly || (row.saved && !row.edited && !weightChanged)) {
        row.inputs.forEach(function (input, index) { input.disabled = readOnly || weights[index] === 0; });
        row.output.textContent = row.before || '—';
        row.error = false;
        row.incomplete = false;
        row.result = '';
        return;
      }
      var scores = row.inputs.map(function (input, index) {
        input.disabled = valid && weights[index] === 0;
        var score = input.disabled ? 0 : GradeCalculation.scoreUnits(input.value, maximum);
        input.setAttribute('aria-invalid', String(Number.isNaN(score)));
        return score;
      });
      var started = row.inputs.some(function (input) { return !input.disabled && input.value.trim(); });
      row.error = scores.some(Number.isNaN);
      row.incomplete = Boolean(started) && scores.includes(null) && !row.error;
      row.result = valid && !row.error && !scores.includes(null)
        ? GradeCalculation.weightedScore(scores[0], scores[1], effective, maximum, decimals) : '';
      row.components = {
        usualScore: row.inputs[0].disabled || scores[0] === null ? null : scores[0] / 100,
        examScore: row.inputs[1].disabled || scores[1] === null ? null : scores[1] / 100,
        usualWeight: effective
      };
      row.output.textContent = row.error ? '分数有误' : row.incomplete ? '待补齐' : row.result || '—';
    }

    function changes() {
      return rows.filter(function (row) {
        return row.result !== '' && (row.before === '' || Number(row.before) !== Number(row.result) ||
          !row.saved || (scheme ? !GradeCalculation.sameParts(row.saved.parts, row.components.parts) :
            row.saved.usualScore !== row.components.usualScore ||
            row.saved.examScore !== row.components.examScore || row.saved.usualWeight !== row.components.usualWeight));
      });
    }

    function syncSummary() {
      var planned = changes();
      var replacements = planned.filter(function (row) { return row.before !== ''; }).length;
      var incomplete = rows.filter(function (row) { return row.incomplete; }).length;
      var errors = rows.filter(function (row) { return row.error; }).length;
      var canApply = planned.length - (replace.checked ? 0 : replacements);
      replaceBox.hidden = replacements === 0;
      apply.disabled = (!scheme && validWeight === null) || errors > 0 || canApply === 0;
      if (!scheme && validWeight === null) {
        status.textContent = '平时权重请填 0 到 100 的整数。';
      } else if (errors) {
        status.textContent = '有 ' + errors + ' 行分项分数有误，请填写范围内的两位以内小数。';
      } else {
        status.textContent = '可带入 ' + canApply + ' 项 · 待补齐 ' + incomplete + ' 行' +
          (replacements && !replace.checked ? ' · ' + replacements + ' 项已有总评' : '');
      }
    }

    function updateWeight() {
      var text = weightInput.value.trim();
      validWeight = /^\d{1,3}$/.test(text) && Number(text) <= 100 ? Number(text) : null;
      weightChanged = validWeight !== initialWeight;
      weightInput.setAttribute('aria-invalid', String(validWeight === null));
      examWeight.textContent = validWeight === null ? '—' : (100 - validWeight) + '%';
      replace.checked = false;
      rows.forEach(previewRow);
      syncSummary();
    }

    function addRow(student) {
      var tr = body.insertRow();
      tr.dataset.studentId = String(student.studentId);
      tr.insertCell().textContent = student.no;
      tr.insertCell().textContent = student.name;
      var labels = scheme ? scheme.map(function (part) { return part.name; }) : ['平时成绩', '期末成绩'];
      var recorded = student.components;
      var inputs = labels.map(function (label) {
        var input = document.createElement('input');
        input.className = 'input';
        input.inputMode = 'decimal';
        var score = recorded?.parts ? recorded.parts.find(function (part) { return part.name === label; })?.score :
          (label === '平时成绩' ? recorded?.usualScore : label === '期末成绩' ? recorded?.examScore : null);
        input.value = score == null ? '' : score;
        input.maxLength = 7;
        input.setAttribute('aria-label', student.no + ' ' + student.name + ' ' + label);
        tr.insertCell().appendChild(input);
        return input;
      });
      if (field('gradeTrialResultHead')) {
        tr.insertCell().textContent = recorded?.parts
          ? recorded.parts.map(function (part) { return part.name + ' ' + part.weight + '%'; }).join('，')
          : recorded ? recorded.usualWeight + '% / ' + (100 - recorded.usualWeight) + '%' : '—';
      }
      tr.insertCell().textContent = student.value || '未录入';
      var output = tr.insertCell();
      output.className = 'grade-trial-result';
      output.hidden = readOnly;
      var row = { studentId: student.studentId, no: student.no, name: student.name, before: student.value,
        saved: recorded, inputs: inputs, output: output };
      tr.addEventListener('input', function () {
        row.edited = true;
        replace.checked = false;
        previewRow(row);
        syncSummary();
      });
      return row;
    }

    options.button.addEventListener('click', function () {
      var current = options.currentGroup();
      if (!options.canStart(current)) return;
      course = options.course();
      group = current;
      version = group.version;
      readOnly = group.status === 'confirmed';
      if (readOnly && !group.rows.some(function (row) { return row.components; })) return;
      field('gradeTrialTitle').textContent = readOnly ? '分项成绩明细' : '分项成绩试算';
      var students = options.rows(group);
      scheme = readOnly ? null : course.componentScheme ?? null;
      if (readOnly && students.some(function (student) { return student.components?.parts; })) {
        var labels = new Set();
        students.forEach(function (student) {
          if (student.components?.parts) student.components.parts.forEach(function (part) { labels.add(part.name); });
          else if (student.components) ['平时成绩', '期末成绩'].forEach(function (name) { labels.add(name); });
        });
        scheme = Array.from(labels, function (name) { return { name: name }; });
      }
      columns.querySelectorAll('[data-trial-part]').forEach(function (cell) { cell.remove(); });
      (scheme ?? [{ name: '平时成绩' }, { name: '期末成绩' }]).forEach(function (part) {
        var head = document.createElement('th');
        head.scope = 'col';
        head.dataset.trialPart = '';
        head.textContent = part.name + (part.weight == null ? '' : '（' + part.weight + '%）');
        columns.insertBefore(head, field('gradeTrialRecordedHead'));
      });
      field('gradeTrialWeights').hidden = readOnly || Boolean(scheme);
      if (field('gradeTrialResultHead')) field('gradeTrialResultHead').hidden = readOnly;
      apply.hidden = readOnly;
      status.hidden = readOnly;
      field('gradeTrialCancel').textContent = readOnly ? '关闭' : '取消';
      maximum = Math.round(Number(course.maxScore) * 100);
      decimals = Number(course.decimalPlaces);
      field('gradeTrialGroup').textContent = course.name + ' · ' + group.className;
      var step = 10 ** (2 - decimals);
      field('gradeTrialPolicy').textContent = readOnly ? '查看已确认总评及录入时使用的权重。' :
        '分项按 0–' + course.maxScore + ' 分填写。带入后随总评一起暂存或确认。' +
        (scheme ? '按本课程分项方案计算总评。' : '调整后的权重将保存为课程默认值。') +
        (maximum % step ? ' 当前精度下可登记的最高总评为 ' + GradeCalculation.weightedScore(maximum, maximum, 50, maximum, decimals) + ' 分。' : '');
      body.replaceChildren();
      rows = students.map(addRow);
      initialWeight = options.weight ? options.weight() : 40;
      weightInput.value = initialWeight;
      updateWeight();
      dialog.showModal();
      if (!readOnly && !scheme) weightInput.focus();
    });

    weightInput.addEventListener('input', updateWeight);
    replace.addEventListener('change', syncSummary);
    field('gradeTrialCancel').addEventListener('click', function () { dialog.close(); });
    apply.addEventListener('click', function () {
      if (apply.disabled) return;
      var accepted = changes().filter(function (row) { return replace.checked || row.before === ''; }).map(function (row) {
        return { studentId: row.studentId, no: row.no, name: row.name, before: row.before, value: row.result, components: row.components };
      });
      var error = options.apply(group, version, accepted, !scheme && weightChanged ? validWeight : null);
      if (error) {
        status.textContent = error;
        apply.disabled = true;
        return;
      }
      dialog.close();
    });
  }

  window.GradeTrial = { mount: mount };
})();

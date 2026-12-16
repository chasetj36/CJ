(function () {
  'use strict';

  function mount(button, options) {
    var dialog = document.getElementById('gradeSchemeDialog');
    function field(id) { return dialog.querySelector('#' + id); }
    var list = field('gradeSchemeRows'), status = field('gradeSchemeStatus');
    var save = field('gradeSchemeSave'), add = field('gradeSchemeAdd');
    var reset = field('gradeSchemeDefault'), cancel = field('gradeSchemeCancel');
    var course, before, saving, restoreDefault;

    function rows() { return Array.from(list.querySelectorAll('.grade-scheme-row')); }
    function weights() {
      return rows().map(function (row) {
        return { name: row.querySelector('[data-name]').value.trim(), weight: row.querySelector('[data-weight]').value.trim() };
      });
    }
    function check() {
      var entries = weights();
      var pattern = /^\d{1,3}$/;
      var valid = entries.every(function (part) { return pattern.test(part.weight) && Number(part.weight) <= 100; });
      var total = entries.reduce(function (sum, member) { return sum + Number(member.weight); }, 0);
      var names = new Set(entries.map(function (part) { return part.name; }));
      save.disabled = saving || !valid || entries.length < 2 || total !== 100 || names.has('') || names.size !== entries.length;
      add.disabled = saving || entries.length >= 8;
      reset.disabled = cancel.disabled = saving;
      status.textContent = names.has('') || names.size !== entries.length ? '请为每项填写不同的名称。' :
        valid ? '权重合计 ' + total + '%' : '权重须为 0 到 100 的整数。';
      rows().forEach(function (row) {
        row.querySelector('button').disabled = saving || entries.length <= 2;
        row.querySelectorAll('input').forEach(function (input) { input.disabled = saving; });
      });
    }
    function addRow(part) {
      var row = document.createElement('div');
      row.className = 'grade-scheme-row';
      row.innerHTML = '<label>分项名称<input class="input" data-name maxlength="20"></label>' +
        '<label>权重（%）<input class="input" data-weight inputmode="numeric" maxlength="3"></label>' +
        '<button type="button" class="btn btn-ghost btn-sm">移除</button>';
      row.querySelector('[data-name]').value = part.name;
      row.querySelector('[data-weight]').value = part.weight;
      row.querySelector('button').addEventListener('click', function () {
        row.remove();
        restoreDefault = false;
        check();
      });
      list.appendChild(row);
      return row;
    }
    function defaults() {
      var weight = course.usualWeight ?? 40;
      return [{name: '平时成绩', weight: weight}, {name: '期末成绩', weight: 100 - weight}];
    }
    function paint(parts) {
      list.replaceChildren();
      parts.forEach(addRow);
      check();
    }

    button.addEventListener('click', function () {
      if (!options.canOpen()) return;
      course = options.current();
      before = course.componentScheme ?? null;
      restoreDefault = before === null;
      saving = false;
      field('gradeSchemeCourse').textContent = course.name;
      paint(before || defaults());
      dialog.showModal();
    });
    list.addEventListener('input', function () { restoreDefault = false; check(); });
    add.addEventListener('click', function () {
      restoreDefault = false;
      addRow({name: '', weight: '0'}).querySelector('input').focus();
      check();
    });
    reset.addEventListener('click', function () { restoreDefault = true; paint(defaults()); });
    cancel.addEventListener('click', function () { dialog.close(); });
    dialog.addEventListener('cancel', function (event) { if (saving) event.preventDefault(); });
    save.addEventListener('click', async function () {
      var parts = restoreDefault ? [] : weights().map(function (part) { return { name: part.name, weight: Number(part.weight) }; });
      saving = true;
      check();
      status.textContent = '正在保存方案…';
      try {
        course.componentScheme = await API.put('courses/' + course.id + '/component-scheme', { before: before, parts: parts });
        dialog.close();
      } catch (error) {
        saving = false;
        check();
        status.textContent = error.message;
        return;
      }
      saving = false;
    });
  }

  window.GradeScheme = { mount: mount };
})();

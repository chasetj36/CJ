(function () {
  'use strict';

  function label(code) {
    var parts = /^([1-9][0-9]{3})-([1-9][0-9]{3})-([12])$/.exec(code || '');
    return parts ? parts[1] + '–' + parts[2] + ' 学年第 ' + parts[3] + ' 学期' : '未归学期';
  }

  function includes(course, scope) {
    return scope === 'all' || (course.termCode || '') === scope;
  }

  function fillFilter(select, courses, preferredTerm) {
    var previous = preferredTerm ?? select.value;
    var terms = Array.from(new Set(courses.map(function (course) { return course.termCode || ''; })));
    terms.sort().reverse();
    select.replaceChildren(new Option('全部学期', 'all'));
    terms.forEach(function (term) { select.add(new Option(label(term), term)); });
    if (terms.includes(previous)) select.value = previous;
  }

  function suggested() {
    var today = new Date();
    var firstSemester = today.getMonth() >= 8;
    var year = today.getFullYear() - (firstSemester ? 0 : 1);
    return year + '-' + (year + 1) + '-' + (firstSemester || today.getMonth() === 0 ? '1' : '2');
  }

  function following(code) {
    var [year, end, semester] = code.split('-');
    if (semester === '1') return year + '-' + end + '-2';
    return end === '9999' ? '' : end + '-' + (Number(end) + 1) + '-1';
  }

  function offeringName(course) {
    return course.code + ' · ' + course.name + ' · ' + label(course.termCode);
  }

  window.AcademicTerm = {
    label: label, includes: includes, fillFilter: fillFilter,
    suggested: suggested, following: following, offeringName: offeringName
  };
})();

/* 教师看板。学期控制教学统计，搜索和状态只筛选左侧课程。 */
(function () {
  'use strict';

  const { esc, ICON, sheetLabel } = window.APP;
  const byId = id => document.getElementById(id);
  const term = byId('dashboardTermFilter');
  const search = byId('boardSearch');
  const state = byId('boardState');
  const more = byId('moreCourses');
  const batch = 3;
  let allCourses = [];
  let courses = [];
  let matches = [];

  document.querySelectorAll('#board [data-icon], .board-tools [data-icon]').forEach(node => {
    node.innerHTML = ICON[node.dataset.icon];
    node.setAttribute('aria-hidden', 'true');
  });

  function workspace(course, group, missing) {
    const query = new URLSearchParams({ course: course.id });
    if (group) query.set('group', group.classId);
    if (missing) query.set('filter', 'missing');
    return 'workspace.html?' + query;
  }

  function classRow(course, group) {
    const { enteredCount, memberCount } = group;
    const label = sheetLabel(group);
    const tone = group.status === 'confirmed' ? 'confirmed' :
      !group.sheetId ? 'empty' : group.confirmedAt ? 'correction' :
      enteredCount === memberCount ? 'ready' : 'draft';
    const action = group.status === 'confirmed' || group.confirmedAt ? '查看班级' : '进入工作台';
    return `<a class="board-class" href="${workspace(course, group)}">
      <span><b>${esc(group.className || '未记录班级')}</b><small>${enteredCount} / ${memberCount} 人</small></span>
      <span class="board-status is-${tone}">${label}</span>
      <progress value="${enteredCount}" max="${memberCount || 1}" aria-label="已录入人数"></progress>
      <span class="board-link">${action} ›</span>
    </a>`;
  }

  function courseBlock(course) {
    const groups = course.sheets || [];
    const progress = course.missingCount ? Math.min(99, course.progress) : course.progress;
    const count = course.memberCount
      ? `已录 ${progress}% · 共 ${course.memberCount} 人 · 未录 ${course.missingCount} 人 · 不及格 ${course.failedCount} 人`
      : '暂无课程成员';
    return `<article class="board-course">
      <div class="board-course-head">
        <div><h3>${esc(course.name || course.code)}</h3>
          <small>${esc(course.code)} · ${AcademicTerm.label(course.termCode)}</small>
          <small>${count}</small>
        </div>
        <a href="${workspace(course)}">${groups.length ? '课程工作台' : '加入成员'} ›</a>
      </div>
      ${groups.map(group => classRow(course, group)).join('')}
    </article>`;
  }

  function showBatch(start) {
    const list = byId('courseRows');
    list.insertAdjacentHTML('beforeend', matches.slice(start, start + batch).map(courseBlock).join(''));
    more.hidden = list.childElementCount >= matches.length;
    if (start) list.children[start].querySelector('a').focus();
    byId('courseMatch').textContent = '已显示 ' + list.childElementCount + ' / ' + matches.length + ' 门';
  }

  function filterCourses() {
    const query = search.value.trim().toLowerCase();
    matches = courses.filter(course => {
      const groups = course.sheets || [];
      const pending = groups.some(group => group.memberCount > 0 && group.status !== 'confirmed');
      const text = [AcademicTerm.offeringName(course), ...groups.map(group => group.className)].join(' ');
      return text.toLowerCase().includes(query) && (state.value === 'all' ||
        (state.value === 'pending' ? pending : groups.length > 0 && !pending));
    });
    const list = byId('courseRows');
    list.replaceChildren();
    showBatch(0);
    if (!matches.length) {
      list.innerHTML = '<p class="board-none">没有符合条件的课程。<button type="button" class="board-link">清除筛选</button></p>';
      list.querySelector('button').onclick = () => {
        search.value = '';
        state.value = 'all';
        filterCourses();
        search.focus();
      };
    }
  }

  function taskRow({ course, group, missing }) {
    const title = !group.sheetId ? '待建立成绩单' : missing ? '还有 ' + missing + ' 人待补录' :
      group.confirmedAt ? '更正已录齐，待核对' : '已录齐，待确认';
    const action = !group.sheetId ? '去建单' : missing ? '去录入' : '去核对';
    return `<a class="board-task" href="${workspace(course, group, missing && group.sheetId)}">
      <span><b>${title}</b><small>${esc(group.className)} · ${esc(course.name || course.code)}</small>
        <small>${esc(course.code)} · ${AcademicTerm.label(course.termCode)}</small></span>
      <span class="board-link">${action} ›</span>
    </a>`;
  }

  function paintTerm() {
    const groups = courses.flatMap(course => (course.sheets || []).map(group => ({
      course, group, missing: group.memberCount - group.enteredCount
    })));
    const todo = groups.filter(({group}) => group.memberCount > 0 && group.status !== 'confirmed')
      .sort((a, b) => Number(a.missing > 0) - Number(b.missing > 0) || b.missing - a.missing);
    const pending = new Set(todo.map(item => item.course.id)).size;
    const confirmed = groups.filter(({group}) => group.status === 'confirmed').length;
    const drafts = groups.filter(({group}) => group.sheetId > 0 && group.status !== 'confirmed').length;
    byId('boardSummary').textContent = new Date().toLocaleDateString('zh-CN', {month:'long', day:'numeric', weekday:'long'}) + ' · ' + courses.length + ' 门课程 · ' + pending + ' 门待处理 · ' +
      confirmed + ' 份成绩单已确认 · ' + drafts + ' 份草稿';
    byId('classCount').textContent = groups.length + ' 个';
    byId('todoCount').textContent = todo.length + ' 个班待处理';
    byId('pendingList').innerHTML = todo.length ? todo.slice(0, 2).map(taskRow).join('') +
      (todo.length > 2 ? '<details><summary>其余 ' + (todo.length - 2) + ' 个班级</summary>' +
        todo.slice(2).map(taskRow).join('') + '</details>' : '') :
      '<p class="board-none">当前没有待处理的成绩单。</p>';
    filterCourses();
    document.dispatchEvent(new CustomEvent('dashboard:data', { detail: { courses } }));
  }

  function selectTerm() {
    courses = allCourses.filter(course => AcademicTerm.includes(course, term.value));
    paintTerm();
  }

  async function loadBoard() {
    const status = byId('boardStatus');
    const retry = byId('boardRetry');
    retry.hidden = true;
    status.firstElementChild.textContent = '正在加载看板…';
    try {
      const data = await API.get('dashboard');
      allCourses = data.courses;
      if (!allCourses.length) {
        byId('boardSummary').textContent = '从创建第一门课程开始，建立成员和成绩登记范围。';
        byId('dashEmpty').hidden = false;
        document.querySelector('.board-tools').hidden = true;
      } else {
        AcademicTerm.fillFilter(term, allCourses);
        term.disabled = false;
        selectTerm();
        byId('board').hidden = false;
      }
      status.hidden = true;
    } catch (error) {
      byId('boardSummary').textContent = '暂时无法读取教学任务。';
      status.firstElementChild.textContent = '看板加载失败，' + error.message;
      retry.hidden = false;
    }
  }

  term.addEventListener('change', selectTerm);
  search.addEventListener('input', filterCourses);
  state.addEventListener('change', filterCourses);
  more.addEventListener('click', () => showBatch(byId('courseRows').childElementCount));
  byId('boardRetry').addEventListener('click', loadBoard);
  document.addEventListener('notifications:loaded', event => {
    byId('noticeCount').textContent = byId('taskNotices').textContent = event.detail + ' 条';
  });
  document.addEventListener('DOMContentLoaded', loadBoard);
})();

/* 学生首页只展示服务端返回的本人正式公布结果。 */
(function () {
  'use strict';
  const { esc, ICON, subjectIcon } = window.APP;
  const $ = selector => document.querySelector(selector);
  const list = $('#courseList'), summary = $('.grades-summary'), latest = $('#gradeLatest');
  const card = $('#resultCard'), drawer = $('#courseDetail'), notice = $('#myGradeTargetNotice');
  const term = $('#myTermFilter'), search = $('#myCourseSearch'), refresh = $('#myGradeRefresh');
  const filters = Array.from(document.querySelectorAll('#myCourseState button'));
  const params = new URLSearchParams(location.search);
  let courses = [], state = 'all', loaded = false;

  function hint(text) { return '<p class="list-hint">' + esc(text) + '</p>'; }

  function classRankLabel(c) {
    var rank = c.classRank;
    return rank ? (rank.tied ? '班内并列第 ' : '班内第 ') + rank.position + ' 名 · 共 ' + rank.participants + ' 人' : '';
  }

  function leaderboardButton(c) {
    return c.classRank && c.classRank.leaderboardAvailable ? '<button type="button" ' +
      'class="btn btn-ghost btn-sm" data-course-leaderboard="' + esc(c.courseId) + '">查看成绩榜</button>' : '';
  }

  var leaderboard = $('#studentLeaderboard');
  var leaderboardRequest = 0;
  function showClassLeaderboard(id) {
    if (!leaderboard || leaderboard.open) return;
    var request = ++leaderboardRequest;
    var caption = $('#studentLeaderboardCaption');
    var content = $('#studentLeaderboardBody');
    caption.textContent = '';
    content.innerHTML = hint('正在读取班级成绩榜…');
    leaderboard.showModal();
    API.get('my/leaderboard', { courseId: id }).then(function (board) {
      if (request !== leaderboardRequest || !leaderboard.open) return;
      caption.textContent = board.courseName + ' · ' + board.className;
      content.innerHTML = '<div class="table-scroll"><table class="h-table"><thead><tr>' +
        '<th scope="col">名次</th><th scope="col">姓名</th><th scope="col">已公布成绩</th>' +
        '</tr></thead><tbody>' + board.rows.map(function (row) {
          return '<tr' + (row.ownResult ? ' class="leaderboard-own"' : '') + '><td>' +
            (row.tied ? '并列第 ' : '第 ') + esc(row.position) + ' 名</td><td>' +
            esc(row.studentName) + (row.ownResult ? '（本人）' : '') + '</td><td>' +
            esc(row.score) + '</td></tr>';
        }).join('') + '</tbody></table></div>';
    }).catch(function (err) {
      if (request === leaderboardRequest && leaderboard.open) content.innerHTML = hint(err.message);
    });
  }
  if (leaderboard) {
    $('#closeStudentLeaderboard').addEventListener('click', function () { leaderboard.close(); });
    leaderboard.addEventListener('close', function () {
      leaderboardRequest++;
      $('#studentLeaderboardCaption').textContent = '';
      $('#studentLeaderboardBody').replaceChildren();
    });
  }

  function publishedComponents(parts) {
    if (!parts) return '';
    function item(label, score, weight) {
      return '<div><dt>' + label + '</dt><dd><strong>' + esc(score ?? '—') +
        '</strong><span>权重 ' + esc(weight) + '%</span></dd>' +
        '<progress aria-label="' + label + '权重" max="100" value="' + esc(weight) + '"></progress></div>';
    }
    var rows = parts.parts ? parts.parts.map(function (part) {
      return item(esc(part.name), part.score, part.weight);
    }).join('') : item('平时成绩', parts.usualScore, parts.usualWeight) +
      item('期末成绩', parts.examScore, 100 - parts.usualWeight);
    return '<dl class="result-components" aria-label="已公布分项成绩">' + rows + '</dl>';
  }

  function processing(data) {
    const c = data.course, last = data.corrections[0], exam = !!c.examSource;
    const events = [];
    function add(at, title, text, tone = '') {
      if (at) events.push({at, title, text, tone});
    }
    function points(n) { return n == null ? '未留存' : Number(n) + ' 分'; }
    function changeText(item) {
      if (item.newScore == null) return '本次未留存新总评';
      if (item.oldScore == null) return '正式成绩 ' + points(item.newScore);
      const diff = Math.round((Number(item.newScore) - Number(item.oldScore)) * 100);
      const digits = diff % 10 === 0 ? 1 : 2;
      return points(item.oldScore) + ' → ' + points(item.newScore) +
        (diff ? '（' + (diff > 0 ? '+' : '') + (diff / 100).toFixed(digits) + '）' : '（总评不变）');
    }
    const titles = {pending:'更正审批中', rejected:'更正已驳回', approved:'更正已生效'};
    const unchanged = '本次更正未获批准，原正式成绩保持不变。';
    const waiting = '教师已提交成绩更正申请，正在等待教务审批。审批完成前，原正式成绩仍然有效。';
    function explanation(item) {
      if (item.status === 'pending') return waiting;
      if (item.status === 'rejected') return item.studentNote || unchanged;
      return item.studentNote || '更正已获批准，正式成绩已更新。';
    }
    data.corrections.forEach((item, i) => {
      const approved = item.status === 'approved';
      const parts = approved && item.oldParts !== item.newParts ?
        ' 分项：' + (item.oldParts || '未留存') + ' → ' + (item.newParts || '未留存') : '';
      if (item.reviewedAt && item.status !== 'pending') add(item.reviewedAt, titles[item.status],
        (approved ? changeText(item) + '。' : item.studentNote ? '原成绩保持不变。' : '') + explanation(item) + parts, item.status);
      add(item.submittedAt, item.status === 'pending' ? (data.corrections[i+1]?.status === 'rejected' ? '重新提交 · 更正审批中' : titles.pending) :
        (data.corrections[i+1]?.status === 'rejected' ? '重新提交更正' : '提交成绩更正'),
        item.status === 'pending' ? waiting : '提交时原成绩继续有效。', item.status === 'pending' ? 'pending' : '');
    });
    data.exams.forEach(e => add(e.publishedAt, '教务核定 · ' + ExamAssessments.label(e.kind),
      e.score == null ? '记录考试状态，无分数。' : '核定结果 ' + points(e.score)));
    data.reviews.forEach(r => {
      add(r.repliedAt, '教师已答复复核', '可在复核记录中查看答复。');
      add(r.submittedAt, '提交成绩复核', '复核申请不会直接修改成绩。');
    });
    data.publications.forEach((p, i, all) => {
      if (!Number(p.corrected)) add(p.publishedAt, p.source === 'baseline' ? '历史留存' :
        (i === all.length-1 ? '首次正式公布' : '正式公布'), '课程正式成绩 ' + points(p.score));
    });
    events.sort((a,b) => b.at.localeCompare(a.at));
    const status = last?.status;
    const currentTitle = exam && status === 'approved' ? '课程正式成绩已更正' : titles[status];
    const examHelp = '当前有效结果以教务核定为准。如有疑问，请联系任课教师或教务。';
    const advice = status === 'pending' ? '请等待教务处理，无需重复提交。' :
      status === 'rejected' ? '无需再次操作。如有疑问，请联系任课教师。' :
      '请核对当前有效成绩，无需确认。如有疑问，请联系任课教师。';
    const next = c.reviewStatus === 'pending' ?
      '<a href="affairs.html?tab=reviews&course=' + c.courseId + '">复核处理中 · 查看申请进度</a>' :
      !exam && status !== 'pending' ? '<button type="button" data-to-review>申请成绩复核</button>' : '';
    return `<section class="grade-progress" aria-label="成绩处理结果">
      ${exam ? '<p class="gp-exam">课程正式公布成绩　'+esc(points(data.publications[0]?.score))+'<br>'+examHelp+'</p>' : ''}
      ${last ? `<div class="gp-status ${status}">
        <h3>${currentTitle}<time>${status === 'pending'?'提交':'处理'}于 ${esc(last.reviewedAt || last.submittedAt)}</time></h3>
        ${status === 'approved' ? '<strong>课程正式成绩　'+esc(changeText(last))+'</strong>' : ''}
        ${status === 'rejected' && last.studentNote ? '<strong>原正式成绩保持不变</strong>' : ''}<p>${esc(explanation(last))}</p></div>` : ''}
      <div class="gp-next">${!exam || status === 'pending' ? advice : ''} ${next}</div>
      <details class="gp-log"><summary>成绩处理进度 <small>${events.length} 条记录</small></summary>
        <ol>${events.map(e=>`<li class="${e.tone}"><time>${esc(e.at)}</time><b>${esc(e.title)}</b><p>${esc(e.text)}</p></li>`).join('')}</ol>
        ${!events.length ? '<p>暂无可回查的处理记录。</p>' : ''}
      </details></section>`;
  }

  function resultCard(c, data) {
    return '<div class="result-card" id="result-course-' + c.courseId + '">' +
      subjectIcon(c) +
      '<div class="row-main">' +
        '<div class="result-head"><span class="result-code">' + esc(c.code) + '</span>' +
        '<span class="result-name">' + esc(c.name) + '</span></div>' +
        (c.examSource ? '<span class="cell-sub">教务确认 · ' + esc(ExamAssessments.label(c.examSource)) + '</span>' :
        '') +
        '<div class="result-meta">' + esc(AcademicTerm.label(c.termCode)) +
          ' · 任课教师：' + esc(c.teacher) + (c.examSource ? ' · 核定时间：' : ' · 公布时间：') + esc(dateTime(c)) + '</div>' +
        '<span class="chip chip-done">' + (c.examSource ? '考试已核定' : '已正式公布') + '</span>' +
        '<span class="result-own">' + (c.classRank && c.classRank.leaderboardAvailable ?
          '班级成绩榜已开放' : '仅本人可见') + '</span>' +
      '</div>' +
      '<div class="result-score"><b>' + esc(c.score ?? ExamAssessments.label(c.examSource)) + '</b><span>当前有效成绩 · ' + (c.examSource ? '考试核定' : '正式公布') + '</span>' +
        (c.classRank ? '<span class="student-rank">' + esc(classRankLabel(c)) + '</span>' +
          '<span>按本课程加入时的班级分组</span>' : '') + leaderboardButton(c) + '</div>' +
      (!c.examSource ? publishedComponents(c.components) : '') +
      '</div>' +
      processing(data) +
      '<details class="publication-history" data-course-id="' + c.courseId + '"><summary>' +
        (c.examSource ? '查看常规成绩公布轨迹' : '查看正式公布轨迹') + '</summary>' +
      '<p class="insight-note">只展示正式公布结果。启用前仅保留最近结果，更早版本无法还原。</p><div class="publication-list"></div></details>' +
      (c.examSource ? '' :
        '<section class="grade-review"><h3>成绩复核</h3><div data-reviews></div>' +
        '<a href="affairs.html?tab=reviews&course=' + c.courseId + '">在通知与申请中查看</a></section>');
  }

  const drafts = new Map();
  window.addEventListener('beforeunload', event => {
    if (![...drafts.values()].some(value => value.trim())) return;
    event.preventDefault();
    event.returnValue = '';
  });
  const sending = new Map();
  function updateReviewStatus(course, status) {
    if (course.reviewStatus === status) return;
    course.reviewStatus = status;
    const opener = document.activeElement;
    paintList();
    if (!drawer.open && opener?.dataset.courseDetail) {
      list.querySelector('[data-course-detail="' + course.courseId + '"]')?.focus({ preventScroll: true });
    }
  }
  async function loadReviews(c, host) {
    host.innerHTML = hint('正在读取复核记录…');
    if (sending.has(c.courseId)) {
      await sending.get(c.courseId).catch(() => {});
      if (!host.isConnected) return;
    }
    let rows;
    try {
      const all = await API.get('reviews');
      rows = all.filter(r => String(r.courseId) === String(c.courseId));
    } catch (error) {
      host.innerHTML = hint(error.message || '记录读取失败') + '<button class="btn btn-ghost">重新加载</button>';
      host.querySelector('button').onclick = () => loadReviews(c, host);
      return;
    }
    if (!host.isConnected) return;
    const pending = rows.some(r => r.status === 'pending');
    const status = pending ? 'pending' : rows[0]?.status;
    updateReviewStatus(c, status);
    host.innerHTML = (pending ? '<p role="status">申请处理中，请等待任课教师答复。</p>' :
      `<form>
        <p class="review-context">${esc(AcademicTerm.offeringName(c))} · 当前正式成绩 ${esc(c.score ?? "—")}</p>
        <label for="reviewReason">复核说明</label>
        <textarea id="reviewReason" rows="4" maxlength="1000" required placeholder="请说明需要核对的分项和具体问题"></textarea>
        <small></small><p role="alert"></p>
        <button class="btn btn-primary">${rows.length ? '再次申请复核' : '提交复核申请'}</button>
      </form>`) + rows.map((r, i) => `
        <details ${i === 0 || r.status === 'pending' ? 'open' : ''}>
          <summary>${esc(r.createdAt)} · ${r.status === 'pending' ? '处理中' : '已答复'}</summary>
          <div class="review-scores"><span>申请时成绩 <b>${esc(r.publishedScore ?? '未留存')}</b></span>
          <span>当前公布成绩 <b>${esc(c.score ?? '—')}</b></span></div>
          <strong>我的说明</strong><p class="message-text">${esc(r.message)}</p>
          ${r.status === 'replied' ? `<strong>教师答复 · ${esc(r.repliedAt)}</strong>
          <p class="message-text">${esc(r.reply)}</p><small>答复不会直接修改成绩，请以正式公布结果为准。</small>` : ''}
        </details>`).join('');
    if (pending) return;
    const form = host.querySelector('form'), input = form.querySelector('textarea');
    const button = form.querySelector('button'), alert = form.querySelector('[role=alert]');
    input.value = drafts.get(c.courseId) || '';
    input.oninput = () => {
      drafts.set(c.courseId, input.value);
      form.querySelector('small').textContent = input.value.length + '/1000 · 草稿仅保留至刷新前';
      alert.textContent = '';
      button.disabled = !input.value.trim();
    };
    input.oninput();
    form.onsubmit = async event => {
      event.preventDefault();
      if (button.disabled || !input.value.trim()) return;
      button.disabled = input.readOnly = true;
      button.textContent = '正在提交…';
      try {
        const request = API.post('reviews', { courseId: c.courseId, message: input.value.trim() });
        sending.set(c.courseId, request);
        await request;
      } catch (error) {
        alert.textContent = error.message || '提交失败，请重试';
        button.disabled = input.readOnly = false;
        button.textContent = '重新提交';
        return;
      } finally {
        sending.delete(c.courseId);
      }
      drafts.delete(c.courseId);
      updateReviewStatus(c, 'pending');
      if (host.isConnected) openDetail(c);
    };
  }

  function showNotice(message) {
    notice.textContent = message;
    notice.hidden = !message;
  }

  function clearTarget() {
    params.delete('course');
    params.delete('publication');
    const query = params.toString();
    window.history.replaceState(null, '', location.pathname + (query ? '?' + query : ''));
  }

  function publicationFallback() {
    const message = '该公布记录已失效或无权查看，可继续查看本人的成绩。';
    if (drawer.open) {
      const warning = document.createElement('p');
      warning.setAttribute('role', 'status');
      warning.textContent = message;
      card.prepend(warning);
    } else showNotice(message);
    clearTarget();
  }
  card.addEventListener('publication-unavailable', publicationFallback);

  async function openDetail(course, publication) {
    if (!course || !course.published) return;
    showNotice('');
    card.innerHTML = hint('正在核对当前有效成绩…');
    const pending = card.firstElementChild;
    if (!drawer.open) drawer.showModal();
    let data;
    try {
      data = await API.get('my/progress', {courseId:course.courseId});
    } catch (error) {
      if (!pending.isConnected) return;
      card.innerHTML = hint(error.message || '读取失败') + '<button class="btn btn-ghost">重试</button>';
      card.querySelector('button').onclick = () => openDetail(course, publication);
      return;
    }
    if (!pending.isConnected) return;
    Object.assign(course, data.course);
    // 以同一事务中返回的有效成绩和进度绘制详情。
    card.innerHTML = resultCard(course, data);
    const link = card.querySelector('[data-to-review]');
    if (link) link.onclick = () => {
      const target = card.querySelector('#reviewReason') || card.querySelector('.grade-review');
      target.scrollIntoView({block:'center'});
      target.focus();
    };
    drawer.scrollTop = 0;
    const reviews = card.querySelector('[data-reviews]');
    if (reviews) loadReviews(course, reviews);
    if (publication != null) {
      const history = card.querySelector('.publication-history');
      if (/^[1-9][0-9]{0,18}$/.test(publication)) {
        history.dataset.targetPublication = publication;
        history.open = true;
      } else publicationFallback();
    }
  }

  $('#closeCourseDetail').onclick = () => drawer.close();
  drawer.addEventListener('close', () => {
    card.replaceChildren();
    if (params.has('course')) clearTarget();
  });
  drawer.addEventListener('click', event => {
    if (event.target === drawer && event.clientX < drawer.getBoundingClientRect().left) drawer.close();
  });

  function handleAction(event) {
    const button = event.target.closest('button');
    if (!button) return;
    if (button.hasAttribute('data-reset')) {
      search.value = '';
      state = 'all';
      paintList();
      search.focus();
    } else if (button.dataset.courseLeaderboard) {
      showClassLeaderboard(button.dataset.courseLeaderboard);
    } else if (button.dataset.courseDetail) {
      openDetail(courses.find(c => String(c.courseId) === button.dataset.courseDetail));
    }
  }
  [latest, list, card].forEach(host => host.addEventListener('click', handleAction));

  function dateTime(c) {
    return (c.publishedAt || '') + (c.publishedTime ? ' ' + c.publishedTime : '');
  }

  function scoreText(c) {
    return esc(c.score ?? ExamAssessments.label(c.examSource));
  }

  function paintSummary(scope) {
    const published = scope.filter(c => c.published);
    const remaining = scope.length - published.length;
    const percent = scope.length ? Math.round(100 * published.length / scope.length) : 0;
    summary.hidden = !scope.length;
    $('#gradePercent').textContent = percent + '%';
    $('#gradeArc').setAttribute('stroke-dasharray', percent + ' 100');
    $('#gradeArc').style.visibility = percent ? 'visible' : 'hidden';
    $('#summaryText').innerHTML = '<strong>已公布 <b>' + published.length + '</b> / ' + scope.length +
      ' 门</strong><small>' + (remaining ? '还有 ' + remaining + ' 门课程待公布' : '所有课程成绩已公布') + '</small>';
    const last = published[0];
    latest.innerHTML = last
      ? '<span>最近公布<time>' + esc(dateTime(last).slice(0, 16)) + '</time></span>' +
        '<button data-course-detail="' + esc(last.courseId) + '" aria-haspopup="dialog"><span>' + esc(last.name) +
        '</span><b>' + scoreText(last) + (last.score == null ? '' : ' 分') + '</b>' + ICON.chevron + '</button>'
      : '暂无已公布成绩';
    const counts = [scope.length, published.length, remaining];
    filters.forEach((button, i) => { button.querySelector('span').textContent = counts[i]; });
  }

  function courseRow(c) {
    const id = esc(c.courseId);
    const published = c.published;
    const rank = c.classRank;
    let extra = '';
    if (published && c.examSource) extra = '教务确认 · ' + esc(ExamAssessments.label(c.examSource));
    else if (published && rank) extra = (rank.tied ? '并列' : '') + '第 ' + esc(rank.position) +
      ' 名<span> / ' + esc(rank.participants) + ' 人</span>';
    const review = published && !c.examSource && (c.reviewStatus === 'pending' || c.reviewStatus === 'replied');
    const date = published ? dateTime(c).slice(0, 16) : '';
    const termLabel = term.value === 'all' ? ' · ' + AcademicTerm.label(c.termCode) : '';
    return '<tr data-grade-course="' + id + '" class="' + (published ? 'published' : 'pending') + '">' +
      '<th scope="row"><div class="grades-subject">' + subjectIcon(c) + '<div><strong>' + esc(c.name) +
      '</strong><small>' + esc(c.code + termLabel) + '</small></div></div></th>' +
      '<td class="grades-teacher"' + (/老师$/.test(c.teacher) ? ' data-has-title' : '') + '>' + esc(c.teacher) + '</td>' +
      '<td class="grades-score">' + (published ? '<strong>' + scoreText(c) + '</strong><small>' + extra + '</small>' : '—') + '</td>' +
      '<td class="grades-state"><span>' + (published ? '已公布' : '未公布') + '</span>' +
      (review ? '<small class="' + c.reviewStatus + '">' + (c.reviewStatus === 'pending' ? '复核处理中' : '复核已答复') + '</small>' : '') + '</td>' +
      '<td class="grades-date">' + (date ? esc(date.slice(0, 10)) + '<span>' + esc(date.slice(10)) + '</span>' : '—') + '</td>' +
      '<td class="grades-open">' + (published ? '<button data-course-detail="' + id + '" aria-haspopup="dialog" aria-label="查看' +
      esc(c.name) + '详情">查看详情' + ICON.chevron + '</button>' + leaderboardButton(c) : '待教师公布') + '</td></tr>';
  }

  function paintList() {
    filters.forEach(button => button.setAttribute('aria-pressed', String(button.dataset.state === state)));
    if (!loaded) return;
    const query = search.value.trim().toLowerCase();
    const scope = courses.filter(c => AcademicTerm.includes(c, term.value));
    const rows = scope.filter(c => (state === 'all' || c.published === (state === 'published')) &&
      (c.code + ' ' + c.name).toLowerCase().includes(query));
    $('#courseTotal').textContent = '显示 ' + rows.length + ' / ' + scope.length + ' 门课程';
    if (!courses.length) {
      list.innerHTML = hint('还没有加入课程。教师添加课程后，可在这里查看成绩。');
    } else if (!rows.length) {
      list.innerHTML = '<div class="list-hint">没有符合条件的课程 <button class="btn btn-ghost" data-reset>清除筛选</button></div>';
    } else {
      list.innerHTML = '<table class="grades-table" aria-label="各科成绩"><thead><tr>' +
        ['课程名称 / 代码', '任课教师', '最终成绩', '公布状态', '公布时间', '操作'].map(t => '<th scope="col">' + t + '</th>').join('') +
        '</tr></thead><tbody>' + rows.map(courseRow).join('') + '</tbody></table>';
    }
  }

  function applyTerm() {
    $('#gradeReportLink').href = 'grade-report.html' + (term.value === 'all' ? '' : '?' + new URLSearchParams({ term: term.value }));
    paintSummary(courses.filter(c => AcademicTerm.includes(c, term.value)));
    paintList();
  }

  async function loadGrades(initial) {
    if (refresh.disabled) return;
    refresh.disabled = true;
    list.setAttribute('aria-busy', 'true');
    showNotice('');
    API.get('profile').then(profile => {
      $('#gradeIdentity').textContent = [profile.name, profile.className, profile.studentNo].filter(Boolean).join('　·　');
    }).catch(() => { /* 档案单独加载失败时仍允许查分。 */ });
    try {
      const rows = await API.get('my/grades');
      courses = (rows || []).sort((a, b) => Number(b.published) - Number(a.published) ||
        dateTime(b).localeCompare(dateTime(a)));
      const course = initial && params.has('course')
        ? courses.find(c => c.published && String(c.courseId) === params.get('course')) : null;
      AcademicTerm.fillFilter(term, courses, course ? course.termCode || '' : initial ? params.get('term') : term.value);
      term.disabled = false;
      loaded = true;
      applyTerm();
      if (course) openDetail(course, params.get('publication'));
      else if (initial && (params.has('course') || params.has('publication'))) {
        showNotice('该成绩或公布记录已失效或无权查看，已返回课程列表。');
        clearTarget();
      }
    } catch (error) {
      if (['UNAUTHORIZED', 'PWD_CHANGE_REQUIRED'].includes(error.code)) return;
      if (loaded) showNotice('刷新失败，当前仍显示上次加载的成绩，请稍后重试。');
      else list.innerHTML = hint('成绩加载失败，请点击刷新重试。');
    } finally {
      list.removeAttribute('aria-busy');
      refresh.disabled = false;
    }
  }

  filters.forEach(button => button.addEventListener('click', () => {
    state = button.dataset.state;
    paintList();
  }));
  search.addEventListener('input', paintList);
  term.addEventListener('change', () => {
    params.set('term', term.value);
    clearTarget();
    applyTerm();
  });
  refresh.onclick = () => loadGrades(false);
  window.addEventListener('pageshow', event => {
    if (event.persisted) {
      if (drawer.open) drawer.close();
      loadGrades(false);
    }
  });
  loadGrades(true);
})();

/* 首次录分仅统计尚未公布的班级，截止时间以学校时区为准。 */
function renderRegistrarHome(host, courses, pending, term, statusOf) {
  'use strict';
  const {esc, ICON, subjectIcon} = APP;
  const href = view => 'registrar.html?view=' + view + '&amp;term=' + encodeURIComponent(term);
  const now = Date.now();
  const rows = courses.flatMap(course => course.groups.map(group => ({
    course, group, confirmed: group.status === 'confirmed',
    late: !!course.deadline && Date.parse(course.deadline.replace(' ','T') + '+08:00') <= now
  })));
  const open = rows.filter(row => !row.confirmed);
  const first = open.filter(row => !row.group.published).sort((a,b) =>
    Number(b.late) - Number(a.late) || (a.course.deadline || 'z').localeCompare(b.course.deadline || 'z'));
  const late = first.filter(row => row.late);
  const adjusting = open.length - first.length;
  const confirmed = rows.length - open.length;
  const percent = count => rows.length ? 100 * count / rows.length : 0;
  const icons = [ICON.book, '<svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><path d="M12 6v6l4 2"/></svg>',
    '<svg viewBox="0 0 24 24"><path d="M10 4q2-3 4 0l8 15q1 2-2 2H4q-3 0-2-2ZM12 9v4m0 3v.5"/></svg>', ICON.check];

  function metric(index, target, label, count, unit, caption) {
    const tag = target ? 'a' : 'button';
    return `<${tag} ${target ? 'href="'+href(target)+'"' : 'data-metric="'+index+'"'} class="office-metric${index===3 && count ? ' needs-review' : ''}">
      <span>${label}</span><i>${icons[index]}</i><strong>${count}</strong> ${unit}
      <small>${caption} ${ICON.chevron}</small></${tag}>`;
  }

  function renderRow({course:c,group:g,late}) {
    const correcting = g.published;
    const deadline = correcting ? '已公布' : late ? '已逾期' : c.deadline ? '尚未截止' : '未设置';
    const hint = correcting ? '请在更正审批中核对已提交的申请。' : !g.sheetId ? '请联系教师创建成绩单。' :
      g.entered === g.members ? '已录齐，仍需教师最终确认。' : '待录入 ' + (g.members-g.entered) + ' 人，请联系教师跟进。';
    return `<details class="office-row"><summary>
      <span>${subjectIcon(c)}<span><b>${esc(c.name)}</b><small>${esc(c.teacher)} · ${esc(AcademicTerm.label(c.termCode))}</small></span></span>
      <span>${esc(g.className)}<small>${statusOf(g)}</small></span>
      <span><b>${g.entered}</b> / ${g.members}<progress aria-label="录入人数" value="${g.entered}" max="${g.members || 1}"></progress></span>
      <span class="${late && !correcting ? 'is-late' : ''}">${correcting ? '更正中' : esc(c.deadline?.slice(5,16) || '—')}<small>${deadline}</small></span>
      ${ICON.chevron}</summary>
      <div>${esc(AcademicTerm.label(c.termCode))} · ${esc(c.code)} · 首次录分截止 ${esc(c.deadline || '未设置')}
      <p>${hint}</p><a href="${href('courses')}#course-${c.courseId}">查看课程进度 ›</a></div></details>`;
  }

  host.innerHTML = `<div class="office-metrics">
    ${metric(0,'courses','受管课程',courses.length,'门','共 '+rows.length+' 个教学班')}
    ${metric(1,null,'未确认班级',open.length,'个','含 '+adjusting+' 个更正中班级')}
    ${metric(2,null,'首次录分逾期',late.length,'个','需跟进录入或确认')}
    ${metric(3,'corrections','待审批更正',pending.length,'条','涉及 '+new Set(pending.map(r=>r.courseId)).size+' 门课程')}
    </div>
    <div class="office-grid">
      <section class="office-box office-list">
        <header><h2 tabindex="-1">首次录分跟进</h2><a href="${href('courses')}">课程进度 ›</a></header>
        <div class="office-filters"></div>
        <div class="office-head"><span>课程 / 教师</span><span>教学班</span><span>录入进度</span><span>首次录分截止</span></div>
        <div class="office-rows"></div>
      </section>
      <aside>
        <section class="office-box"><header><h2>更正待审批 <em>${pending.length}</em></h2><a href="${href('corrections')}">查看全部 ›</a></header>
          ${pending.slice(0,3).map(r=>`<button class="office-review" data-review="${r.id}"><span><b>${esc(r.courseName)}</b> · ${esc(r.className)}
          <small>${esc(r.teacher)}　${r.changes.length} 人 · ${esc(r.submittedAt?.slice(5,16))}</small></span>${ICON.chevron}</button>`).join('') || '<p class="list-hint">当前范围的更正申请已处理完毕</p>'}
        </section>
        <section class="office-box"><header><h2>教学班确认进度</h2>共 ${rows.length} 班</header>
          <div class="office-chart"><div ${rows.length ? "" : "data-empty"} style="--done:${percent(confirmed)}%;--first:${percent(confirmed+first.length)}%">
          <span><b>${rows.length ? Math.round(percent(confirmed))+'%' : '—'}</b>已确认</span></div>
          <ul><li>已确认 <b>${confirmed} 班</b></li><li>首次未确认 <b>${first.length} 班</b></li><li>更正中 <b>${adjusting} 班</b></li></ul></div>
        </section>
      </aside>
    </div><p class="office-note">首次录分跟进仅列出尚未首次确认的班级。更正中的班级单独统计，不计入首次录分逾期。</p>`;
  const filters = [first,late,first.filter(row=>!row.late),open];
  const labels = ['首次未确认','已逾期','未逾期','含更正中'];
  const panel = host.querySelector('.office-list');
  const heading = panel.querySelector('h2');
  const tabs = panel.querySelector('.office-filters');
  tabs.innerHTML = labels.map((label,i)=>`<button>${label} <em>${filters[i].length}</em></button>`).join('');
  function select(index) {
    heading.textContent = index === 3 ? '全部未确认班级' : '首次录分跟进';
    Array.from(tabs.children).forEach((btn,i)=>btn.setAttribute('aria-pressed',String(i===index)));
    const empty = !courses.length ? '当前学期暂无可管理课程' : '当前范围没有需要跟进的班级';
    panel.querySelector('.office-rows').innerHTML = filters[index].map(renderRow).join('') || '<p class="list-hint">'+empty+'</p>';
  }
  Array.from(tabs.children).forEach((btn,i)=>btn.onclick=()=>select(i));
  host.querySelectorAll('[data-metric]').forEach(btn=>btn.onclick=()=>{
    select(btn.dataset.metric==='1'?3:1);
    heading.focus();
  });
  select(0);
}

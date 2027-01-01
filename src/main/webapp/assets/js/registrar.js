(function () {
  'use strict';
  var field = function (id) { return document.getElementById(id); };
  var content = field('registrarContent'), term = field('registrarTerm'), status = field('registrarStatus');
  var refresh = field('registrarRefresh'), nav = field('registrarViews');
  var dialog = field('registrarDialog'), body = field('registrarDialogBody'), message = field('registrarDialogStatus');
  var approve = field('registrarDialogSave'), reject = field('registrarDialogReject'), cancel = field('registrarDialogCancel');
  var esc = APP.esc;
  var courses = [], reviews = [], mode = 'courses', loading = 0, writing = false;
  var active;
  const query = new URLSearchParams(location.search);
  mode = ['courses','corrections','history'].includes(query.get('view')) ? query.get('view') : 'home';
  const examView=mode==='courses' && query.has('sheet') ?
    createExamOffice(content,query.get('sheet'),query.get('term')||'all', (html,publish)=>{
      start('核对考试结果',html,'确认并公布',async()=>{
        if(await publish())return true;
        dialog.close();
        return false;
      });
    }) : null;
  const home = mode === 'home';
  document.body.classList.toggle('office-home', home);
  const tabs = field('officeTabs');
  const approvalPage = !home && mode !== 'courses';
  tabs.hidden = true;
  const renderApproval = createApprovalView(content,tabs,confirmDecision);
  field('officeTitle').textContent = document.title = home ? '教务工作台' : mode === 'courses' ? '课程进度' : '更正审批';
  document.title += ' · 绩枢';
  field('officeDate').textContent = new Date().toLocaleDateString('zh-CN',{timeZone:'Asia/Shanghai',dateStyle:'long'});
  nav.querySelector('[data-view=courses]').hidden = true;
  if(mode==='courses')document.querySelector('.office-heading p').textContent='查看教学班确认进度，管理课程的首次录分截止时间';
  const archivePage=mode==='courses' && !examView && query.get('archive')==='1';
  const archiveView=createArchiveView(content,courseStats,statusOf,start);
  if(mode==='courses' && !examView){
    refresh.insertAdjacentHTML('beforebegin','<a id="archiveNav" class="btn btn-ghost"></a>');
    field('archiveNav').textContent=archivePage?'‹ 课程进度':'课程归档';
    if(archivePage){
      field('officeTitle').textContent='课程归档';
      document.title='课程归档 · 绩枢';
      document.querySelector('.office-heading p').textContent='检查教学班确认状态，归档已完成的课程或恢复教学';
      refresh.insertAdjacentHTML('beforebegin','<button id="archiveLog" class="btn btn-ghost">操作记录</button>');
    }
  }
  function syncTabs() {
    if (approvalPage) {
      field('officeTitle').textContent = mode === 'history' ? '审批历史' : '更正审批';
      document.title = field('officeTitle').textContent + ' · 绩枢';
    }
    nav.querySelectorAll('[data-view]').forEach(button => {
      const selected = button.dataset.view === mode;
      button.setAttribute('aria-pressed', String(selected));
      button.classList.toggle('btn-primary', selected);
      button.classList.toggle('btn-ghost', !selected);
    });
  }
  syncTabs();

  function title(course) { return course.code + ' · ' + course.name; }
  function statusOf(group) {
    if (!group.sheetId) return '未建单';
    if (group.status === 'confirmed') return '已确认公布';
    if (group.published) return '更正中';
    if (!group.entered) return '未录入';
    return group.entered === group.members ? '已录满 · 待确认' : '录入中';
  }

  const progressState = { filter:0, search:'', expanded:new Set(), initialized:false };
  const dateLabel = value => value ? value.replace('T',' ').slice(0,16) : '未设置';
  const firstOpen = g => !g.published && g.status !== 'confirmed';
  function isLate(c) {
    return !!c.deadline && Date.parse(c.deadline.replace(' ','T')+'+08:00') <= Date.now();
  }
  function courseStats(c) {
    const total = c.groups.length;
    const confirmed = c.groups.filter(g=>g.status==='confirmed').length;
    const first = c.groups.filter(firstOpen).length;
    return {total,confirmed,first,changing:total-confirmed-first,late:first && isLate(c),done:total>0 && confirmed===total};
  }
  function progress(c) {
    const s = courseStats(c), id = c.courseId;
    const open = progressState.expanded.has(id);
    const tags = (!s.total ? '<em>暂无教学班</em>' : '') +
      (s.done ? '<em class="cp-ok">全部确认</em>' : '') +
      (s.first ? '<em class="'+(s.late?'cp-red':'cp-wait')+'">'+(s.late?'逾期':'待跟进')+' '+s.first+' 班</em>' : '') +
      (s.changing ? '<em class="cp-change">更正中 '+s.changing+' 班</em>' : '') +
      (c.archivedAt ? '<em>已归档</em>' : '');
    const rows = c.groups.map(g=>{
      const percent = !g.members ? '—' : g.entered === g.members ? '100%' :
        Math.min(99, Math.round(100 * g.entered / g.members)) + '%';
      const late = firstOpen(g) && s.late;
      const hint = g.status==='confirmed'?'已完成成绩确认':g.published?'沿用上次公布的成绩':
        (late?'已逾期 · ':'')+(g.entered===g.members?'已录齐，等待确认':'还差 '+(g.members-g.entered)+' 人未录入');
      return `<div class="cp-group" id="arc-${id}-${g.classId}" tabindex="-1"><b>${esc(g.className)}</b><span>${g.entered} / ${g.members} 人 · ${percent}
          <progress aria-label="录入进度" value="${g.entered}" max="${g.members||1}"></progress></span>
        <span>${statusOf(g)}</span><span class="${late?'cp-late':''}">${hint}</span>
        ${g.sheetId?`<button data-exams="${g.sheetId}" data-class="${esc(g.className)}">考试结果 ›</button>`:'<span>未建单</span>'}</div>`;
    }).join('');
    return `<article id="course-${id}" class="registrar-course-progress">
      <div class="cp-line">
        <button class="cp-name" data-expand="${id}" aria-expanded="${open}" aria-controls="groups-${id}">
          ${APP.ICON.chevron}${APP.subjectIcon(c)}<span><b>${esc(c.name)}</b><small>${esc(c.code)} · ${esc(AcademicTerm.label(c.termCode))}</small></span>
        </button>
        <span>${esc(c.teacher)}</span>
        <span>${s.confirmed} / ${s.total} 班<progress aria-label="教学班确认进度" value="${s.confirmed}" max="${s.total||1}"></progress></span>
        <span class="${s.late?'cp-late':''}">${esc(dateLabel(c.deadline))}</span>
        <span>${tags}</span><button data-deadline="${id}">${c.deadline?'调整':'设置'}截止</button>
      </div>
      <div id="groups-${id}" class="cp-groups" ${open?'':'hidden'}>
        ${rows?'<div class="cp-group cp-label"><span>教学班</span><span>已录 / 总人数</span><span>成绩单状态</span><span>当前情况</span><span>操作</span></div>'+rows:''}
        <footer>${esc(c.archivedAt?'已归档 '+c.archivedAt:s.done?'全部教学班均已确认':s.total?'所有教学班确认后可归档':'暂无教学班，暂不能归档')}
          <button data-archive="${id}" ${!c.archivedAt&&!s.done?'disabled':''}>${c.archivedAt?'解除归档':'归档课程'}</button></footer>
      </div></article>`;
  }

  function renderCourses(visible) {
    status.textContent='';
    const state = progressState;
    const target = visible.find(c=>'#course-'+c.courseId===location.hash);
    if (!state.initialized && visible.length) {
      state.expanded.add((target||visible.find(c=>c.groups.length)||visible[0]).courseId);
      state.initialized=true;
    }
    content.innerHTML=`<section class="office-box cp-panel">
      <div class="cp-tools"><div class="office-filters"></div><input class="input" type="search" placeholder="搜索课程、代码、教师或班级" aria-label="搜索课程、代码、教师或班级"></div>
      <div class="cp-line cp-label"><span>课程 / 代码</span><span>任课教师</span><span>教学班确认</span><span>首次录分截止</span><span>跟进状态</span><span>操作</span></div>
      <div id="cpRows"></div><footer><span id="cpCount"></span><button id="expandAll"></button></footer></section>
      <p class="office-note">录分截止按北京时间显示，仅限制首次录分和确认。已公布成绩的更正不受影响。</p>`;
    const input=content.querySelector('input'), tabs=content.querySelector('.office-filters');
    input.value=state.search;
    let shown;
    function render() {
      const key=state.search.trim().toLowerCase();
      const all=visible.filter(c=>[c.code,c.name,c.teacher,...c.groups.map(g=>g.className)].some(v=>String(v).toLowerCase().includes(key)));
      const sets=[all,all.filter(c=>c.groups.some(g=>g.status!=='confirmed')),all.filter(c=>courseStats(c).late),all.filter(c=>courseStats(c).done)];
      tabs.innerHTML=['全部课程','未确认','录分逾期','全部确认'].map((label,i)=>`<button data-filter="${i}" aria-pressed="${i===state.filter}">${label} <em>${sets[i].length}</em></button>`).join('');
      shown=sets[state.filter];
      field('cpRows').innerHTML=shown.map(progress).join('')||'<p class="list-hint">当前范围暂无匹配课程 <button type="button" data-reset>清空筛选</button></p>';
      field('cpCount').textContent='共 '+shown.length+' 门课程 · '+shown.reduce((n,c)=>n+c.groups.length,0)+' 个教学班';
      field('expandAll').hidden=!shown.length;
      field('expandAll').textContent=shown.every(c=>state.expanded.has(c.courseId))?'全部收起':'全部展开';
    }
    field('cpRows').addEventListener('click', e=>{
      if (!e.target.closest('[data-reset]')) return;
      state.filter=0; state.search=input.value=''; render(); input.focus();
    });
    input.oninput=()=>{state.search=input.value;render();};
    tabs.onclick=e=>{
      const button=e.target.closest('button');
      if(!button)return;
      state.filter=Number(button.dataset.filter);render();tabs.children[state.filter].focus();
    };
    field('expandAll').onclick=()=>{
      const collapse=shown.every(c=>state.expanded.has(c.courseId));
      shown.forEach(c=>collapse?state.expanded.delete(c.courseId):state.expanded.add(c.courseId));
      render();
    };
    field('cpRows').onclick=e=>{
      const button=e.target.closest('[data-expand]');
      if(!button)return;
      const id=Number(button.dataset.expand),open=!state.expanded.has(id);
      if(open)state.expanded.add(id);else state.expanded.delete(id);
      button.setAttribute('aria-expanded',String(open));
      field('groups-'+id).hidden=!open;
      field('expandAll').textContent=shown.every(c=>state.expanded.has(c.courseId))?'全部收起':'全部展开';
    };
    render();
  }

  function editDeadline(course) {
    let before=course.deadline||null;
    const prior=before?before.replace(' ','T').slice(0,16):'';
    start('调整首次录分截止',`<div class="cp-edit">
      <strong>${esc(title(course))} · ${esc(course.teacher)}</strong>
      <span>${esc(AcademicTerm.label(course.termCode))} · 共 ${course.groups.length} 个教学班</span>
      <div class="cp-box">当前截止时间　<b id="cpBefore">${esc(dateLabel(before))}</b></div>
      <div id="cpInput"><label>新截止时间（北京时间）<input type="datetime-local" class="input" id="registrarDeadline" min="2000-01-01T00:00" max="2099-12-31T23:59" value="${prior}" required></label>
      <label><input id="cpClear" type="checkbox" ${before?'':'disabled'}> 清除期限，取消首次录分和确认的时间限制</label></div>
      <strong id="cpAfter" hidden></strong>
      <div class="cp-box" id="cpImpact"></div>
      <button id="cpBack" hidden>返回修改</button>
      <button id="cpReload" hidden>读取最新期限并保留输入</button></div>`,'核对变更',save);
    const input=field('registrarDeadline'), clear=field('cpClear'), reload=field('cpReload');
    let candidate;
    function impact(c) {
      const affected=c.groups.filter(firstOpen);
      field('cpImpact').textContent='尚未首次确认 '+affected.length+' 班'+(affected.length?'（'+affected.map(g=>g.className).join('、')+'）':'')+'。已确认班级不会解锁，已公布成绩的更正不受影响。';
    }
    function stage(check) {
      field('cpInput').hidden=check;
      field('cpAfter').hidden=field('cpBack').hidden=!check;
      approve.textContent=check?'确认保存':'核对变更';
      message.textContent='';
    }
    impact(course);
    clear.onchange=()=>{input.disabled=clear.checked;};
    field('cpBack').onclick=()=>{if(!writing)stage(false);};
    reload.onclick=async()=>{
      if(writing)return;
      writing=true;reload.disabled=cancel.disabled=true;
      try {
        const latest=(await API.get('registrar/courses')).find(c=>c.courseId===course.courseId);
        if(!latest)throw new Error('课程已不可用，请关闭后刷新。');
        before=latest.deadline||null;
        field('cpBefore').textContent=dateLabel(before);
        impact(latest);
        clear.disabled=!before;
        if(!before)clear.checked=input.disabled=false;
        reload.hidden=true;approve.hidden=false;stage(false);
        message.textContent='已读取最新期限，请重新核对。';
      } catch(e) {message.textContent=e.message;}
      finally {writing=false;reload.disabled=cancel.disabled=false;}
    };
    async function save() {
      if(!field('cpInput').hidden) {
        if(!clear.checked&&!input.reportValidity()){message.textContent='请选择 2000 至 2099 年的有效时间。';return false;}
        candidate=clear.checked?null:input.value;
        if(candidate===(before?before.replace(' ','T').slice(0,16):null)){message.textContent='截止时间没有变化。';return false;}
        field('cpAfter').textContent=candidate?'新截止时间　'+candidate.replace('T',' ')+(isLate({deadline:candidate})?'（已过期，保存后将限制首次录分和确认）':''):'将清除本课程的录分期限';
        stage(true);return false;
      }
      try {
        await API.put('registrar/courses/'+course.courseId+'/deadline',{before,deadline:candidate});
      } catch(e) {
        if(e.code==='DEADLINE_CONFLICT'){
          stage(false);approve.hidden=true;reload.hidden=false;
          message.textContent='期限已被其他人修改，本次未保存。请读取最新期限。';return false;
        }
        throw e;
      }
    }
  }

  if (approvalPage) document.querySelector('.office-heading p').textContent='核对已公布成绩与教师提交的更正，查看审批结果';

  function confirmDecision(row, accepted, note, studentNote, finish) {
    const label=accepted?'批准并公布':'驳回申请';
    const course=courses.find(c=>c.courseId===row.courseId);
    start('确认'+label+'？',
      '<p>'+esc(AcademicTerm.label(course?.termCode))+' · '+esc(row.teacher)+'</p>'+
      '<p>'+esc(row.courseName)+' · '+esc(row.className)+' · 申请 #'+row.id+'</p>'+
      '<p>涉及 '+row.changes.length+' 名学生。'+(accepted?'批准后立即公布更正成绩。':'教师需重新提交，当前公布成绩保持不变。')+'</p>'+
      '<div class="ra-reason">教师与教务可见　'+esc(note||'未填写')+'</div>'+
      '<div class="ra-reason">学生可见说明　'+esc(studentNote||'更正已获批准，正式成绩已更新。')+'</div>',
      label,async function(){
        try {
          await API.post('registrar/corrections/'+row.id,{approve:accepted,note,studentNote});
        } catch(error) {
          if (!finish(error)) throw error;
          dialog.close();
          return false;
        }
        finish();
        return true;
      });
  }

  function paint() {
    var visible = courses.filter(function (course) { return AcademicTerm.includes(course,term.value); });
    var ids = new Set(visible.map(function (course) { return course.courseId; }));
    if (home) {
      status.textContent = term.value==='all' ? '' : '统计范围为所选学期，导航提醒包含全部学期。';
      renderRegistrarHome(content, visible, reviews.filter(item => ids.has(item.courseId)), term.value, statusOf);
      return;
    }
    if(mode==='courses'){
      field('archiveNav').href='registrar.html?view=courses&term='+encodeURIComponent(term.value)+(archivePage?'':'&archive=1');
      if(archivePage)archiveView.render(visible,term.value);
      else renderCourses(visible);
      status.textContent=archiveView.notice();
      return;
    }
    status.textContent='';
    renderApproval(reviews.filter(item=>ids.has(item.courseId)), mode==='history',visible);
    if(query.has('request')) {
      query.delete('request');
      syncUrl();
    }
  }

  async function load() {
    var ticket = ++loading;
    term.disabled = refresh.disabled = true;
    status.textContent = '正在读取教务事项…';
    content.replaceChildren();
    try {
      var responses = await Promise.all([
        API.get('registrar/courses'), mode === 'courses' ? Promise.resolve([]) :
          API.get('registrar/corrections', mode === 'history' ? {history:true} : null)
      ]);
      if (ticket !== loading) return;
      courses = responses[0];
      reviews = responses[1];
      AcademicTerm.fillFilter(term,courses,query.get('term') ?? term.value);
      if (mode !== 'history' && mode !== 'courses') APP.approvalCount(reviews.length);
      if (mode === 'history') {
        API.get('registrar/corrections').then(items=>{
          if(ticket===loading) APP.approvalCount(items.length);
        }).catch(()=>{if(ticket===loading) APP.approvalCount(null);});
      }
      if(examView){
        status.textContent='正在读取考试记录…';
        await examView(courses);
        status.textContent='';
        return;
      }
      paint();
      term.disabled = false;
      if (mode === 'courses' && !archivePage && /^#course-\d+$/.test(location.hash)) {
        const course=field(location.hash.slice(1));
        const group=field('arc-'+location.hash.slice(8)+'-'+query.get('classId'));
        if(group){
          group.classList.add('arc-target');
          group.focus({preventScroll:true});
        }
        (group||course)?.scrollIntoView({block:'center'});
      }
    } catch (error) {
      if (ticket === loading) {
        status.textContent = (error.message || '读取失败').replace(/[。，]+$/, '') + '。请点击刷新重试。';
        term.disabled = true;
        if (mode !== 'history' && mode !== 'courses') APP.approvalCount(null);
      }
    } finally {
      if (ticket === loading) refresh.disabled = false;
    }
  }
  function start(heading, html, primary, action, allowReject) {
    if (dialog.open) return;
    active = action;
    field('registrarDialogTitle').textContent = heading;
    body.innerHTML = html;
    message.textContent = '';
    approve.hidden = !primary;
    approve.textContent = primary || '';
    reject.hidden = !allowReject;
    cancel.textContent = primary ? '取消' : '关闭';
    var dangerous = /批准|驳回|归档|公布/.test(primary || '');
    approve.classList.toggle('btn-danger', dangerous);
    dialog.classList.toggle('decision-dialog', dangerous && !body.querySelector('table'));
    dialog.showModal();
    if (dangerous) cancel.focus();
  }

  content.addEventListener('click', function (event) {
    var button = event.target.closest('button');
    if (!button) return;
    if (home && !button.dataset.review) return;
    if (button.dataset.exams) {
      location.href='registrar.html?'+new URLSearchParams({view:'courses',term:term.value,sheet:button.dataset.exams});
      return;
    }
    if (button.dataset.review) {
      location.href='registrar.html?'+new URLSearchParams({view:'corrections',term:term.value,request:button.dataset.review});
      return;
    }
    var course = courses.find(function (item) { return item.courseId === Number(button.dataset.deadline || button.dataset.archive); });
    if (!course) return;
    if (button.dataset.deadline) {
      editDeadline(course);
    } else {
      archiveView.archiveAction(course);
    }
  });

  async function write(accepted) {
    if (writing) return;
    writing = true;
    approve.disabled = reject.disabled = cancel.disabled = true;
    dialog.setAttribute('aria-busy','true');
    message.textContent = '正在处理…';
    try {
      if (await active(accepted) === false) return;
      dialog.close();
      load();
    } catch (error) {
      message.textContent = error.message;
    } finally {
      writing = false;
      dialog.removeAttribute('aria-busy');
      approve.disabled = reject.disabled = cancel.disabled = false;
    }
  }
  approve.addEventListener('click', function () { write(true); });
  reject.addEventListener('click', function () { write(false); });
  cancel.addEventListener('click', function () { dialog.close(); });
  dialog.addEventListener('cancel', function (event) { if (writing) event.preventDefault(); });
  window.addEventListener('hashchange',()=>{
    if(archivePage||examView||mode!=='courses'||refresh.disabled||!/^#course-\d+$/.test(location.hash))return;
    const target=courses.find(c=>'#course-'+c.courseId===location.hash);
    if(!target)return;
    progressState.filter=0;
    progressState.search='';
    progressState.expanded.add(target.courseId);
    if(!AcademicTerm.includes(target,term.value)){
      term.value='all';
      query.set('term','all');
      history.replaceState(null,'','registrar.html?'+query+location.hash);
    }
    paint();
    field(location.hash.slice(1))?.scrollIntoView();
  });
  window.addEventListener('pageshow',event=>{if(event.persisted&&!dialog.open)load();});
  refresh.addEventListener('click', load);
  function syncUrl() {
    if (!home) query.set('view',mode);
    query.set('term',term.value);
    history.replaceState(null,'','registrar.html?'+query);
    APP.breadcrumbs();
  }
  term.addEventListener('change', function () { syncUrl(); paint(); });
  nav.addEventListener('click', function (event) {
    var button = event.target.closest('[data-view]');
    if (!button) return;
    query.delete('request');
    mode = button.dataset.view;
    syncTabs();
    syncUrl();
    load();
  });
  load();
})();

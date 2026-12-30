/* 按成绩单读取教务有权核定的学生和考试记录。 */
function createExamOffice(host, sheetId, term, confirmResult) {
  const {esc}=APP;
  const {label,display}=ExamAssessments;
  const small=matchMedia('(max-width:850px)');
  const endpoint='registrar/exam-records/'+sheetId;
  let selected, reading=false, all=false, search='', receipt='', blocked=new Set();
  const grades=new Map();
  const link='registrar.html?view=courses&term='+encodeURIComponent(term);
  const score=n=>n==null?'未公布':esc(n)+' 分';
  const current=s=>s.decisions.length?esc(display(s.decisions[0].score,s.decisions[0].kind)):score(s.original);
  function header(c,g){
    const title=document.getElementById('officeTitle');
    title.textContent=document.title='考试结果核定';
    document.title+=' · 绩枢';
    title.nextElementSibling.textContent=c?[c.name,g.className,c.teacher,AcademicTerm.label(c.termCode)].join('　·　'):'';
    const selector=document.getElementById('registrarTerm');
    selector.hidden=true;
    document.getElementById('examTools')?.remove();
    selector.insertAdjacentHTML('afterend',`<div id="examTools"><a href="${link}${c?'#course-'+c.courseId:''}">‹ 课程进度</a>
      ${c?`<select class="input" aria-label="切换教学班">${c.groups.map(row=>`<option value="${row.sheetId}" ${row===g?'selected':''} ${row.sheetId?'':'disabled'}>${esc(row.className)}${row.sheetId?'':'（未建单）'}</option>`).join('')}</select>`:''}</div>`);
    const change=document.querySelector('#examTools select');
    if(change)change.onchange=()=>location.href=link+'&sheet='+change.value;
  }

  return async function render(courses) {
    const course=courses.find(c=>c.groups.some(g=>g.sheetId && String(g.sheetId)===sheetId));
    const group=course?.groups.find(g=>String(g.sheetId)===sheetId);
    header(course,group);
    if(!group){host.innerHTML='<p class="list-hint">成绩单不存在或无权查看，请返回课程进度。</p>';return;}
    const rows=await API.get(endpoint);
    const recorded=rows.filter(s=>s.attempts.length);
    const archived=course.archivedAt?'课程已归档，公布仍会更新学生的有效结果。':'';
    const max=course.maxScore, places=course.decimalPlaces;
    const ready=max!=null && Number.isInteger(places);
    host.innerHTML=`<div class="ex-grid">
      <aside class="office-box">
        <div class="office-filters"><button>有考试记录 ${recorded.length}</button><button>全班学生 ${rows.length}</button></div>
        <input class="input" type="search" placeholder="搜索姓名或学号" aria-label="搜索姓名或学号">
        <div class="ex-list"></div><p>列表标签显示最近登记的考试类型。</p>
      </aside>
      <section class="office-box ex-detail" tabindex="-1"></section></div>`;
    const grid=host.firstElementChild, detail=grid.querySelector('.ex-detail'), list=grid.querySelector('.ex-list');
    const filter=grid.querySelector('input'), tabs=grid.querySelectorAll('.office-filters button');
    filter.value=search;
    tabs.forEach((btn,i)=>btn.onclick=()=>{all=!!i;paint();});
    filter.oninput=()=>{search=filter.value;paint();};
    list.onclick=e=>{
      const btn=e.target.closest('[data-student]');
      if(!btn)return;
      selected=Number(btn.dataset.student);
      reading=true;receipt='';paint();
      if(small.matches){detail.focus();window.scrollTo(0,0);}
      else list.querySelector('[aria-pressed=true]').focus({preventScroll:true});
    };
    function paint(){
      tabs.forEach((btn,i)=>btn.setAttribute('aria-pressed',String(!!i===all)));
      const filtered=(all?rows:recorded).filter(s=>(s.name+' '+s.studentNo).toLowerCase().includes(search.trim().toLowerCase()));
      const student=filtered.find(s=>s.studentId===selected)||filtered[0];
      if(student?.studentId!==selected){reading=false;receipt='';}
      selected=student?.studentId;
      grid.classList.toggle('ex-reading',reading);
      const empty=search?'没有匹配的学生':rows.length?'本班暂无考试记录，可切换至全班学生查看。':'本班暂无学生';
      list.innerHTML=filtered.map(s=>`<button data-student="${s.studentId}" aria-pressed="${s===student}">
        <i>${esc(s.name.slice(0,1))}</i><span>${esc(s.name)}<small>${esc(s.studentNo)}</small></span>
        <em>${label(s.attempts[0]?.kind)||'暂无记录'}</em></button>`).join('')||'<p>'+empty+'</p>';
      if(!student){detail.innerHTML='<p>'+empty+'</p>';return;}
      const decisions=student.decisions;
      detail.innerHTML=`<button class="ex-back">‹ 返回学生列表</button>
        <header><h2>${esc(student.name)} <small>${esc(student.studentNo)}</small></h2>
        <details><summary>公布记录（${decisions.length}）</summary>
        ${decisions.map(d=>`<p><b>${esc(display(d.score,d.kind))}</b>　${esc(d.publishedAt)}<br>${esc(d.note)}</p>`).join('')||'<p>暂无教务公布记录</p>'}</details>
        <div class="ex-values"><span>原公布成绩<b>${score(student.original)}</b></span><span>当前有效结果<b>${current(student)}</b></span></div>
        <p role="status">${esc(receipt)}</p></header>
        ${student.attempts.length?`<section><h3>① 选择核定依据</h3>
          ${student.attempts.map(a=>`<label class="ex-attempt"><input type="radio" name="attempt" value="${a.id}">
          <span><b>${label(a.kind)}</b> <em>${a.score==null?'仅状态':'实得 '+score(a.score)}</em>
          ${decisions[0]?.attemptId===a.id?'<em>当前依据</em>':''}
          <small>${esc(a.recordedAt)}　${esc(a.note)}</small></span></label>`).join('')}</section>
          <section><h3>② 核定最终结果</h3>
          <div class="ex-values"><label>最终成绩<input type="number" class="input" id="examScore" min="0" step="any">
          <small id="exRule"></small></label>
          <label>核定说明（选填）<small id="exCount"></small><textarea class="input" id="examNote" maxlength="500" rows="3"></textarea></label></div>
          <p class="ex-alert">${archived}</p><p role="alert"></p>
          <button class="btn btn-primary" id="examSave">核对并公布</button></section>`:'<p>暂无考试记录，需由任课教师先登记。</p>'}`;
      detail.querySelector('.ex-back').onclick=()=>{
        reading=false;grid.classList.remove('ex-reading');list.querySelector('[aria-pressed=true]').focus();
      };
      if(!student.attempts.length)return;
      const input=detail.querySelector('#examScore'),note=detail.querySelector('#examNote'),save=detail.querySelector('#examSave');
      const alert=detail.querySelector('[role=alert]');
      let attempt,scored;
      const draft=grades.get(selected)||{id:student.attempts[0].id,values:new Map()};
      grades.set(selected,draft);
      function remember(){
        draft.values.set(attempt.id,{score:input.value,note:note.value});
        detail.querySelector('#exCount').textContent=note.value.length+' / 500';
      }
      function pick(a){
        draft.id=a.id;attempt=a;
        scored=!['absent','deferred'].includes(a.kind);
        const saved=draft.values.get(a.id);
        input.disabled=!scored;
        input.value=scored?saved?.score??a.score??'':'';
        input.placeholder=scored?'填写分数':label(a.kind);
        note.value=saved?.note||'';
        detail.querySelector('#exRule').textContent=!scored?'仅登记状态，不填写分数':ready?'0 至 '+max+' 分，最多 '+places+' 位小数':'以课程评分规则为准';
        if(!blocked.has(selected))alert.textContent='';
        remember();
      }
      detail.querySelectorAll('[name=attempt]').forEach((radio,i)=>{
        radio.checked=Number(radio.value)===draft.id;
        radio.onchange=()=>pick(student.attempts[i]);
      });
      pick(student.attempts.find(a=>a.id===draft.id)||student.attempts[0]);
      input.oninput=note.oninput=remember;
      save.onclick=()=>{
        const n=scored?input.valueAsNumber:null;
        if(scored&&(!Number.isFinite(n)||n<0||ready&&(n>max||Number(n.toFixed(places))!==n))){
          alert.textContent='请按课程规则填写有效分数，0 分须明确输入。';input.focus();return;
        }
        const payload={attemptId:attempt.id,before:decisions[0]?.id??null,finalScore:n,note:note.value.trim()};
        const last=decisions[0];
        if(last && last.attemptId===attempt.id && last.score===n && (last.note||'')===payload.note){
          alert.textContent='核定依据、结果和说明与当前公布记录一致，无需重复公布。';
          return;
        }
        confirmResult(`<p>${esc(AcademicTerm.label(course.termCode))} · ${esc(course.teacher)}</p><p>${esc(course.name)} · ${esc(group.className)} · ${esc(student.name)}（${esc(student.studentNo)}）</p>
          <p>核定依据　${label(attempt.kind)} · ${esc(attempt.recordedAt)}</p>
          <div class="ex-check"><span>当前有效结果<b>${current(student)}</b></span><span aria-hidden="true">→</span>
          <span>本次公布<b>${esc(display(n,attempt.kind))}</b></span></div>
          <div class="ra-reason">${esc(payload.note||'未填写说明')}</div>
          <p class="ex-alert">${archived}公布后将通知学生，原有公布记录保留。</p>`,
          async()=>{
            try {await API.post(endpoint,payload);}
            catch(error){
              if(error.code!=='EXAM_RESULT_CHANGED')throw error;
              blocked.add(student.studentId);save.disabled=true;
              alert.textContent='已有新的公布结果，请刷新并核对后再提交。';return false;
            }
            grades.delete(student.studentId);
            receipt='核定结果已公布，已通知学生。';return true;
          });
      };
      if(blocked.has(selected)){save.disabled=true;alert.textContent='已有新的公布结果，请刷新后核对。';}
    }
    blocked.clear();paint();
  };
}

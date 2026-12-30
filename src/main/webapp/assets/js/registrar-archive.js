/* 课程归档与恢复，列表和进度页共用同一组课程和成绩单状态。 */
function createArchiveView(host, stats, statusOf, start) {
  const {esc,subjectIcon}=APP;
  let filter=0, search='', receipt='';
  function archiveAction(c) {
    const restore=!!c.archivedAt;
    const title=restore?'解除归档':'确认归档';
    const names=c.groups.map(g=>esc(g.className)).join('、');
    start(title,`<div class="cp-edit">
      <strong>${esc(c.name)} · ${esc(c.teacher)}</strong>
      <span>${esc(AcademicTerm.label(c.termCode))} · ${c.groups.length} 个教学班</span>
      <div class="cp-box">${names||'暂无教学班'}</div>
      ${restore?`<p>归档时间　${esc(c.archivedAt)}</p>
        <label>恢复说明（必填，最多 50 字）<textarea class="input" id="registrarArchiveReason" rows="3" required maxlength="50"></textarea></label>
        <p>解除归档后，已确认的成绩单仍保持锁定，教师可按原流程发起更正。首次录分截止时间保持为 ${esc(c.deadline||'未设置')}。</p>`:
        '<p>归档保留名单、正式成绩及历史记录。教师可查阅，不能继续录分，学生仍可查分。教务可核定考试结果，也可填写说明解除归档。</p>'}
      </div>`,title,async()=>{
        const input=document.getElementById('registrarArchiveReason');
        const reason=restore?input.value.trim():'';
        if(restore && (!reason||reason.length>50)){
          input.focus();throw new Error('请填写 1 至 50 字的恢复说明。');
        }
        if(input)input.readOnly=true;
        try {
          await API.post('registrar/courses/'+c.courseId+'/archive',{archive:!restore,reason});
          receipt=c.name+(restore?' 已解除归档。':' 已归档。');
        } catch(error) {
          if(error.code!=='ARCHIVE_NOT_READY')throw error;
          receipt='教学班状态已变化，未能归档。请重新查看未确认班级。';
        } finally {if(input)input.readOnly=false;}
      });
    if(restore)document.getElementById('registrarArchiveReason').focus();
  }
  function render(courses,term){
    const link='registrar.html?view=courses&term='+encodeURIComponent(term);
    const names=['全部课程','可归档','不可归档','已归档'];
    const state=c=>c.archivedAt?3:stats(c).done?1:2;
    const ordered=courses.slice().sort((a,b)=>state(a)-state(b));
    host.innerHTML=`<section class="office-box cp-panel archive-panel">
      <div class="cp-tools"><div class="office-filters"></div>
      <input class="input" type="search" aria-label="搜索课程、教师或教学班" placeholder="搜索课程、教师或教学班"></div>
      <div class="arc-row cp-label"><span>课程 / 任课教师</span><span>所属学期</span><span>教学班确认</span><span>归档状态</span><span>操作</span></div>
      <div id="archiveRows"></div><footer></footer></section>
      <p class="office-note">课程至少有一个教学班且全部班级已确认，才能归档。解除归档后，已确认的成绩单仍保持锁定。</p>`;
    const input=host.querySelector('input'),tabs=host.querySelector('.office-filters'),rows=host.querySelector('#archiveRows');
    function row(c) {
      const {total,confirmed}=stats(c), key=state(c);
      const hint=key===3?c.archivedAt.slice(0,10)+' 归档':key===1?'全部班级已确认':total?(total-confirmed)+' 个班未确认':'暂无教学班';
      return `<article class="arc-row"><div>${subjectIcon(c)}<span><b>${esc(c.name)}</b><small>${esc(c.code)} · ${esc(c.teacher)}</small></span></div>
        <span>${esc(AcademicTerm.label(c.termCode))}</span>
        <span>${confirmed} / ${total} 班<progress aria-label="班级确认进度" value="${confirmed}" max="${total||1}"></progress></span>
        <span><em class="arc-state-${key}">${names[key]}</em><small>${esc(hint)}</small></span>
        ${key===2?`<button data-blockers="${c.courseId}">查看原因 ›</button>`:`<button class="btn ${key===1?'btn-primary':'btn-ghost'}" data-archive="${c.courseId}">${key===1?'归档课程':'解除归档'}</button>`}</article>`;
    }
    function paint(){
      const key=search.trim().toLowerCase();
      const hits=ordered.filter(c=>[c.name,c.code,c.teacher,...c.groups.map(g=>g.className)].some(v=>String(v).toLowerCase().includes(key)));
      const sets=[hits,...[1,2,3].map(n=>hits.filter(c=>state(c)===n))];
      tabs.innerHTML=names.map((name,i)=>`<button data-filter="${i}" aria-pressed="${i===filter}">${name} <em>${sets[i].length}</em></button>`).join('');
      const visible=sets[filter];
      rows.innerHTML=visible.map(row).join('')||'<p class="list-hint">当前范围暂无匹配课程 <button data-clear>清空筛选</button></p>';
      host.querySelector('footer').textContent='共 '+visible.length+' 门课程 · '+visible.reduce((n,c)=>n+c.groups.length,0)+' 个教学班';
    }
    input.value=search;
    input.oninput=()=>{search=input.value;paint();};
    tabs.onclick=e=>{
      const b=e.target.closest('button');if(!b)return;
      filter=Number(b.dataset.filter);paint();tabs.children[filter].focus();
    };
    rows.onclick=e=>{
      if(e.target.closest('[data-clear]')){filter=0;search=input.value='';paint();input.focus();return;}
      const b=e.target.closest('[data-blockers]');if(!b)return;
      const c=courses.find(c=>c.courseId===Number(b.dataset.blockers));
      const groups=c.groups.filter(g=>g.status!=='confirmed');
      start('暂不可归档',`<strong>${esc(c.name)} · ${esc(c.teacher)}</strong>
        <p>${groups.length?'点击班级查看录分进度':'暂无教学班，需先加入学生并确认成绩单。'}</p>
        ${groups.map(g=>`<a class="arc-event" href="${link}&amp;classId=${g.classId}#course-${c.courseId}">${esc(g.className)} · ${g.entered} / ${g.members} 人 · ${statusOf(g)} ›</a>`).join('')}`,null);
    };
    document.getElementById('archiveLog').onclick=async()=>{
      start('归档与恢复记录','<p>正在读取…</p>',null);
      const node=document.getElementById('registrarDialogBody').firstElementChild;
      const lookup=new Map(courses.map(c=>[c.courseId,c]));
      try{
        const events=await API.get('registrar/archive-events');
        node.innerHTML=events.filter(r=>lookup.has(r.courseId)).map(r=>{
          const c=lookup.get(r.courseId);
          return `<span class="arc-event"><strong>${esc(c.name)} · ${r.archived?'归档课程':'解除归档'}</strong>
            <br>${esc(AcademicTerm.label(c.termCode))} · ${r.classCount} 个班
            <br>${esc(r.createdAt)} · ${esc(r.operator||'原账号已移除')}
            ${r.archived?'':'<br>恢复说明　'+esc(r.reason)}</span>`;
        }).join('')||'当前学期暂无操作记录。';
      }catch(error){node.textContent=error.message||'操作记录读取失败，请重试。';}
    };
    paint();
  }
  return {render,archiveAction,notice(){const text=receipt;receipt='';return text;}};
}

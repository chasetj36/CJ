/* 教务更正审批，草稿只在本页内按申请编号保留。 */
function createApprovalView(host, tabs, confirmDecision) {
  'use strict';
  const {esc, subjectIcon} = APP;
  const mobile = matchMedia('(max-width: 850px)');
  const drafts = new Map(), blocked = new Map();
  const target = new URLSearchParams(location.search).get('request');
  let day='', page=0, previousHistory;
  const pageSize=10;
  let unavailable = false, selected = target, initial = true, keyword = '', outcome = '', reading = false;
  const labels = {pending:'待审批', approved:'已批准', rejected:'已驳回'};
  const shortDate = s => esc(s?.slice(0,16) || '—');
  const same = row => row.before != null && row.after != null && Number(row.before)===Number(row.after);
  const kind = r => r.changes.length && r.changes.every(same) ? '仅分项变更' : '总评变更';
  function delta(a,b) {
    if(a==null || b==null) return a==null && b==null?'—':a==null?'新增':'移除';
    const n=Math.round((Number(b)-Number(a))*100)/100;
    if(!Number.isFinite(n)) return '—';
    return n===0?'不变':(n>0?'+':'−')+Math.abs(n).toFixed(Number.isInteger(n*10)?1:2);
  }
  function parseParts(text) {
    if(!text)return null;
    const parts=text.split('，').map(s=>s.match(/^(.+) (—|\d+(?:\.\d+)?)（(\d+(?:\.\d+)?)%）$/));
    return parts.every(Boolean) && new Set(parts.map(p=>p[1])).size===parts.length ? parts : null;
  }
  function comparison(row) {
    const lines=[];
    function line(label,a,b,change) {
      const tone=change.startsWith('+')?'ra-up':change.startsWith('−')?'ra-down':'';
      lines.push(`<tr><td>${lines.length?'':esc(row.name)+'<small>'+esc(row.studentNo)+'</small>'}</td>
        <td>${esc(label)}</td><td>${esc(a??'—')}</td><td><b>${esc(b??'—')}</b></td>
        <td><em class="${tone}">${esc(change)}</em></td></tr>`);
    }
    line('总评',row.before,row.after,delta(row.before,row.after));
    const left=parseParts(row.beforeParts),right=parseParts(row.afterParts);
    if(left && right && left.length===right.length && left.every((p,i)=>p[1]===right[i][1])){
      left.forEach((p,i)=>{
        const next=right[i];
        const change=p[3]!==next[3]?'权重调整':p[2]===next[2]?'不变':delta(p[2]==='—'?null:p[2],next[2]==='—'?null:next[2]);
        line(p[1],p[2]+' ('+p[3]+'%)',next[2]+' ('+next[3]+'%)',change);
      });
    }else if(row.beforeParts!==row.afterParts || row.beforeParts && row.beforeParts!=='直接登记总评'){
      line('分项',row.beforeParts,row.afterParts,row.beforeParts===row.afterParts?'不变':'调整');
    }
    return lines.join('');
  }
  function render(items, history, courses) {
    if(!initial)unavailable=false;
    if(previousHistory!==history){
      page=0;
      reading=false;
      previousHistory=history;
    }
    const lookup=new Map(courses.map(c=>[c.courseId,c]));
    const listPane=document.createElement('aside');
    listPane.className='office-box ra-list';
    listPane.append(tabs);
    tabs.hidden=false;
    host.innerHTML='<div class="ra-grid"><section class="office-box ra-detail" tabindex="-1" aria-label="申请详情"></section></div>';
    const grid=host.firstElementChild, detail=grid.firstElementChild;
    grid.prepend(listPane);
    listPane.insertAdjacentHTML('beforeend',`<div class="ra-tools">
      <input class="input" type="search" aria-label="搜索申请" placeholder="搜索课程、教师、班级或学生">
      ${history?'<select class="input" aria-label="审批结果"><option value="">全部结果</option><option value="approved">已批准</option><option value="rejected">已驳回</option></select>':''}
      ${history?'<input class="input" type="date" aria-label="按审批日期筛选">':''}
      <div class="ra-count"><small></small><button type="button" data-clear>清空筛选</button></div></div>
      <div class="ra-items"></div><div class="ra-pages"></div><p class="ra-note">${history?'仅展示最近 100 条已处理申请中的匹配记录。':'每次只处理一份申请。批准后，更正成绩将正式公布。'}</p>`);
    const input=listPane.querySelector('input'), filter=listPane.querySelector('select'), list=listPane.querySelector('.ra-items');
    const date=listPane.querySelector('[type=date]'), pages=listPane.querySelector('.ra-pages');
    if(date){date.value=day;date.onchange=()=>{day=date.value;page=0;reading=false;paint();};}
    listPane.querySelector('[data-clear]').onclick=()=>{
      keyword=outcome=day=input.value=''; if(filter)filter.value=''; if(date)date.value='';
      page=0;reading=unavailable=false;paint();input.focus();
    };
    input.value=keyword;
    input.oninput=()=>{keyword=input.value;page=0;reading=false;paint();};
    if(filter){filter.value=outcome;filter.onchange=()=>{outcome=filter.value;page=0;reading=false;paint();};}
    if(initial && target){
      reading=items.some(r=>String(r.id)===target);
      if(!reading)listPane.querySelector('.ra-note').textContent='指定申请已不在当前列表，请检查学期或审批历史。';
      unavailable=!reading;
      selected=reading?target:null;
    }
    if(initial && reading)page=Math.floor(items.findIndex(r=>String(r.id)===target)/pageSize);
    initial=false;
    function paint() {
      const q=keyword.trim().toLowerCase();
      const matches=items.filter(r=>(!history||!day||r.reviewedAt?.startsWith(day))&&(!history||!outcome||r.status===outcome)&&
        [r.courseName,lookup.get(r.courseId)?.code,r.teacher,r.className,r.id,...r.changes.flatMap(c=>[c.studentNo,c.name])].some(v=>String(v??'').toLowerCase().includes(q)));
      const count=Math.ceil(matches.length/pageSize);
      page=Math.max(0,Math.min(page,count-1));
      const visible=matches.slice(page*pageSize,(page+1)*pageSize);
      pages.hidden=count<2;
      pages.innerHTML=`<button ${page?'':'disabled'}>上一页</button> ${page+1} / ${count} <button ${page+1<count?'':'disabled'}>下一页</button>`;
      pages.querySelectorAll('button').forEach((b,i)=>b.onclick=()=>{
        page+=i?1:-1;reading=false;list.scrollTop=0;paint();list.querySelector('button')?.focus();
      });
      const row=visible.find(r=>String(r.id)===selected)||(unavailable?null:visible[0]);
      if(!row || selected!==String(row.id))reading=false;
      selected=row?String(row.id):null;
      grid.classList.toggle('ra-reading',reading);
      listPane.querySelector('.ra-tools small').textContent='共 '+matches.length+' 条申请　·　'+(history?'最近处理在前':'先提交的在前');
      list.innerHTML=visible.map(r=>`<button data-request="${r.id}" aria-pressed="${r===row}">
        <b>${subjectIcon(lookup.get(r.courseId)||{name:r.courseName})}${esc(r.courseName)}</b>
        <span>${esc(AcademicTerm.label(lookup.get(r.courseId)?.termCode))}</span><span>${esc(r.className)} · ${esc(r.teacher)} · ${r.changes.length} 人</span>
        <small><em class="chip chip-${history ? (r.status==='approved' ? 'done' : 'danger') : 'blue'}">${history?labels[r.status]:kind(r)}</em> ${shortDate(history?r.reviewedAt:r.submittedAt)}</small></button>`).join('')||'<p class="list-hint feedback-empty">'+(q||outcome||day?'没有匹配的申请':history?'暂无审批历史':'暂无待审批申请')+'</p>';
      if(unavailable && !row){detail.innerHTML='<p class="list-hint">申请已失效或不在当前范围，请从列表选择其他申请。</p>';return;}
      if(!row){detail.innerHTML='<p class="list-hint">当前范围没有可查看的申请</p>';return;}
      const id=selected, warning=blocked.get(id), pending=!history && row.status==='pending';
      detail.innerHTML=`<button class="ra-back">‹ 返回申请列表</button>
        <header><h2>${esc(row.courseName)} <em class="chip chip-${pending ? 'draft' : row.status==='approved' ? 'done' : 'danger'}">${labels[row.status]}</em></h2>
        <small>申请 #${id}　·　${esc(AcademicTerm.label(lookup.get(row.courseId)?.termCode))}</small>
        <p>${esc(row.className)}　·　${esc(row.teacher)} 提交于 ${shortDate(row.submittedAt)}</p>
        <div class="ra-reason">申请原因　${esc(row.reason)}</div></header>
        <section><h3>成绩变更对比 <small>${row.changes.length} 名学生 · ${kind(row)}</small></h3>
        <div class="ra-table" role="region" tabindex="0" aria-label="学生更正明细"><table><thead><tr><th>学生 / 学号</th><th>成绩项目</th><th>原公布值</th><th>申请值</th><th>变化</th></tr></thead>
        ${row.changes.map(c=>'<tbody>'+comparison(c)+'</tbody>').join('')}</table></div>
        ${row.changes.some(same)?'<p>总评不变的学生也可能有分项或权重调整，请核对明细。</p>':''}</section>
        <footer>${pending?`<h3><label for="registrarNote">审批意见（教师与教务可见）</label><small id="raCount"></small></h3>
          <textarea class="input" id="registrarNote" maxlength="500" rows="2" placeholder="批准可选填，驳回请说明原因"></textarea>
          <h3><label for="studentNote">学生可见说明</label><small id="studentNoteCount"></small></h3>
          <p id="studentNoteHint">此说明将展示给本次更正涉及的 ${row.changes.length} 名学生，请勿填写其他学生信息或内部管理内容。</p>
          <textarea class="input" id="studentNote" aria-describedby="studentNoteHint studentNoteCount" maxlength="500" rows="2" placeholder="请说明处理依据、成绩影响及下一步"></textarea>
          <p role="alert">${esc(warning?.text||'')}</p>
          <div><button class="btn ra-reject" ${warning?.resolved?'disabled':''}>驳回</button>
          <button class="btn btn-primary" ${warning?'disabled':''}>批准并公布</button></div>`:
          '<h3>审批结果 · '+labels[row.status]+(row.status==='rejected'?'（申请值未生效）':'')+'</h3><small>'+shortDate(row.reviewedAt)+'</small><div class="ra-reason">'+'教师与教务可见　'+esc(row.reviewNote||'未填写审批意见')+'</div><div class="ra-reason">学生可见说明　'+esc(row.studentNote||'未单独填写，按处理结果显示通用说明')+'</div>'}</footer>`;
      const comparisonTable=detail.querySelector('.ra-table');
      if(comparisonTable.scrollHeight>comparisonTable.clientHeight){
        comparisonTable.insertAdjacentHTML('afterend','<small class="ra-scroll-hint">向下滚动表格，核对全部学生及分项。</small>');
      }
      detail.querySelector('.ra-back').onclick=()=>{reading=false;grid.classList.remove('ra-reading');list.querySelector('[aria-pressed=true]').focus();};
      if(!pending)return;
      const note=detail.querySelector('textarea'),alert=detail.querySelector('[role=alert]');
      const student=detail.querySelector('#studentNote');
      note.value=drafts.get(id)?.note||'';
      student.value=drafts.get(id)?.student||'';
      student.oninput=note.oninput=()=>{
        drafts.set(id,{note:note.value,student:student.value});
        detail.querySelector('#studentNoteCount').textContent='驳回必填 · '+student.value.length+' / 500';
        detail.querySelector('#raCount').textContent='驳回必填 · '+note.value.length+' / 500';
        alert.textContent=warning?.text||'';
      };
      note.oninput();
      detail.querySelectorAll('footer button').forEach((button,i)=>button.onclick=()=>{
        const approve=i===1;
        if(!approve&&!note.value.trim()){alert.textContent='请填写驳回原因';note.focus();return;}
        if(!approve&&!student.value.trim()){alert.textContent='驳回时请填写学生可见说明';student.focus();return;}
        confirmDecision(row,approve,note.value.trim(),student.value.trim(),error=>{
          if(!error){drafts.delete(id);blocked.delete(id);selected=null;reading=false;return;}
          const changed=error.code==='CORRECTION_CHANGED';
          const resolved=['CORRECTION_RESOLVED','SHEET_LOCKED','VERSION_CONFLICT'].includes(error.code);
          if(!changed&&!resolved) return false;
          blocked.set(id,{resolved,text:changed?'实际差异已变化，请填写原因并驳回，交由教师重新提交。':'申请或成绩单状态已变化，请刷新后查看处理结果。'});
          paint();return true;
        });
      });
    }
    list.onclick=e=>{
      const button=e.target.closest('[data-request]');
      if(!button)return;
      unavailable=false;selected=button.dataset.request;reading=true;paint();
      if(mobile.matches){detail.focus();window.scrollTo(0,0);}
      else list.querySelector('[aria-pressed=true]').focus({preventScroll:true});
    };
    paint();
  }
  return render;
}

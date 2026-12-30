(function(){
 'use strict';
 var $=function(id){return document.getElementById(id);},esc=window.APP.esc,user,options,rows=[],page=1,busy=false,loading=false,drafts={};
 var labels={name:'姓名',studentNo:'学号',classId:'当前班级'};
 function say(t){$('requestNotice').textContent=t;}
 function fail(e){say(e.message||'操作失败，请重试');}
 function availability(){
  if(!options)return;
  var field=$('correctionField').value,profile=options.profile;
  $('correctionCurrent').textContent=field==='classId'?profile.className:profile[field];
  var isClass=field==='classId';
  $('correctionValue').hidden=isClass;$('correctionValue').disabled=isClass;
  $('correctionValue').maxLength=field==='studentNo'?20:50;
  $('correctionClass').hidden=!isClass;$('correctionClass').disabled=!isClass;
  $('correctionValueLabel').htmlFor=isClass?'correctionClass':'correctionValue';
  var pending=rows.some(function(r){return r.fieldKey===field&&r.status==='pending';});
  $('correctionSubmit').disabled=busy||loading||pending||!options.teachers.length;
  $('correctionSubmit').textContent=pending?'该字段已有待处理申请':'提交纠错申请';
 }
 function render(){
  var shown=rows.filter(function(r){return $('correctionState').value==='all'||r.status===$('correctionState').value;});
  var pages=Math.max(1,Math.ceil(shown.length/10));page=Math.max(1,Math.min(page,pages));
  $('correctionList').innerHTML=shown.slice((page-1)*10,page*10).map(function(r){
   var state=r.status==='pending'?'待处理':r.status==='approved'?'已批准':'已驳回';
   return '<article class="message-item"><div class="review-heading"><strong>'+esc(labels[r.fieldKey]||r.fieldKey)+'纠错</strong><span class="chip '+(r.status==='pending'?'chip-draft':r.status==='approved'?'chip-done':'chip-plain')+'">'+state+'</span></div>'+
    '<p class="cell-sub">'+esc(user.role==='TEACHER'?r.studentName:'受理教师：'+r.teacherName)+' · '+esc(r.createdAt)+'</p>'+
    '<div class="correction-diff"><div><span>申请时资料</span><strong>'+esc(r.beforeLabel)+'</strong></div><b aria-hidden="true">→</b><div><span>建议更正为</span><strong>'+esc(r.requestedLabel)+'</strong></div></div>'+
    '<p class="message-text">'+esc(r.reason)+'</p>'+
    (r.status==='pending'&&user.role==='TEACHER'?'<label for="correctionReply-'+r.id+'">处理说明（驳回时必填）</label><textarea class="input" rows="3" maxlength="1000" data-correction-draft="'+r.id+'" id="correctionReply-'+r.id+'">'+esc(drafts[r.id]||'')+'</textarea>'+
      '<div class="message-actions"><button class="btn btn-primary btn-sm" type="button" data-process="'+r.id+'" data-decision="approve">批准并更正</button><button class="btn btn-ghost btn-sm" type="button" data-process="'+r.id+'" data-decision="reject">驳回申请</button></div>':
      r.status==='pending'?'<p class="insight-note">等待指定教师核对，档案尚未变更。</p>':'<div class="review-reply"><strong>处理说明</strong><p class="message-text">'+esc(r.reply)+'</p><small>'+esc(r.processedAt)+'</small></div>')+'</article>';
  }).join('')||'<p class="list-hint">暂无符合条件的纠错申请。</p>';
  $('correctionPager').innerHTML='<button type="button" class="btn btn-ghost btn-sm" data-step="-1"'+(page===1?' disabled':'')+'>上一页</button><span>第 '+page+' / '+pages+' 页 · 共 '+shown.length+' 条</span><button type="button" class="btn btn-ghost btn-sm" data-step="1"'+(page===pages?' disabled':'')+'>下一页</button>';
  $('correctionList').querySelectorAll('button').forEach(function(b){b.disabled=busy||loading;});
  availability();
 }
 function load(){
  if(!user||loading)return Promise.resolve();
  loading=true;$('requestRefresh').disabled=true;availability();
  return window.API.get('profile-requests').then(function(result){rows=result||[];render();}).catch(fail).then(function(){loading=false;$('requestRefresh').disabled=false;render();});
 }
 function write(path,body,success){
  if(busy)return;busy=true;render();say('正在提交…');
  window.API.post(path,body).then(function(){success();return load();}).catch(fail).then(function(){busy=false;render();});
 }
 $('correctionField').addEventListener('change',availability);
 $('requestRefresh').addEventListener('click',function(){if(!busy)load();});
 $('correctionState').addEventListener('change',function(){page=1;render();});
 $('correctionPager').addEventListener('click',function(e){if(e.target.dataset.step&&!e.target.disabled){page+=Number(e.target.dataset.step);render();}});
 $('correctionList').addEventListener('input',function(e){if(e.target.dataset.correctionDraft)drafts[e.target.dataset.correctionDraft]=e.target.value;});
 $('correctionList').addEventListener('click',function(e){
  var button=e.target.closest('[data-process]');if(!button||busy)return;
  var id=button.dataset.process,decision=button.dataset.decision,reply=$('correctionReply-'+id).value.trim();
  if(decision==='reject'&&!reply){say('驳回时请填写处理说明');$('correctionReply-'+id).focus();return;}
  var record=rows.find(function(r){return String(r.id)===id;});
  function submitDecision(){
    write('profile-requests/'+id+'/process',{decision:decision,reply:reply},function(){delete drafts[id];say(decision==='approve'?'资料已更正，学生将收到通知':'已驳回并发送处理说明');});
  }
  if(decision==='approve') return window.GKFeedback.confirmCorrection(labels[record.fieldKey],record,submitDecision);
  submitDecision();
 });
 $('correctionForm').addEventListener('submit',function(e){
  e.preventDefault();var field=$('correctionField').value,value=field==='classId'?$('correctionClass').value:$('correctionValue').value.trim();
  if(!value||!$('correctionReason').value.trim()){say('请填写建议值和纠错说明');return;}
  write('profile-requests',{fieldKey:field,value:value,teacherId:Number($('correctionTeacher').value),reason:$('correctionReason').value.trim()},function(){
   $('correctionValue').value='';$('correctionReason').value='';say('纠错申请已送达指定教师');
  });
 });
 window.API.get('me').then(function(me){
  user=me;
  if(user.role==='TEACHER'){$('correctionListTitle').textContent='待我处理的纠错申请';$('correctionList').closest('.correction-layout').classList.add('is-teacher');return;}
  return window.API.get('profile-requests/options').then(function(result){
   options=result;$('correctionCreate').hidden=false;
   $('correctionTeacher').innerHTML=options.teachers.map(function(t){return '<option value="'+t.id+'">'+esc(t.name)+'</option>';}).join('');
   $('correctionClass').innerHTML=options.classes.map(function(c){return '<option value="'+c.id+'"'+(String(c.id)===String(options.profile.classId)?' selected':'')+'>'+esc(c.name)+'</option>';}).join('');
   if(!options.teachers.length)say('暂无可受理的教师，请联系学校处理资料问题');
   availability();
  });
 }).then(load).catch(fail);
})();

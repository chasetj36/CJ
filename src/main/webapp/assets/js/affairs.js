(function () {
  'use strict';
  var $=function(id){return document.getElementById(id);}, esc=window.APP.esc;
  var params=new URLSearchParams(location.search),category=params.get('tab')||'all',course=params.get('course');
  if(!['all','notifications','reviews','corrections'].includes(category))category='all';
  var user=null,eligible=[],options=null,studentFailures={},creating=null,createOpener=null;
  var sources={notifications:[],reviews:[],corrections:[]},failures={},drafts={},selected=null,page=1,loading=true,busy=false,unread=0,noticeTotal=0;
  var pageSize=20;
  var names={notifications:'站内通知',reviews:'成绩复核',corrections:'资料纠错'},fields={name:'姓名',studentNo:'学号',classId:'当前班级',gender:'性别'};
  function isTeacher(){return user&&user.role==='TEACHER';}
  function say(message){['affairsMessage','affairsDialogMessage'].forEach(function(id){$(id).textContent=message||'';$(id).hidden=!message;});}
  function isRead(n){return n.isRead===true||Number(n.isRead)===1;}
  function status(item){if(item.type==='notifications')return isRead(item.data)?'已读':'未读';return ({pending:'待处理',replied:'已答复',approved:'已批准',rejected:'已驳回'})[item.data.status]||'状态未知';}
  function title(item){var r=item.data;return item.type==='notifications'?r.title:item.type==='reviews'?(isTeacher()?r.studentName+' · ':'')+r.courseLabel:(isTeacher()?r.studentName:'我的')+' · '+(fields[r.fieldKey]||'资料')+'更正';}
  function text(item){return item.type==='notifications'?item.data.message:item.type==='reviews'?item.data.message:item.data.reason;}
  function allItems(){var out=[];Object.keys(sources).forEach(function(type){sources[type].forEach(function(r){out.push({key:type+':'+r.id,type:type,data:r});});});return out.sort(function(a,b){return String(b.data.createdAt||'').localeCompare(String(a.data.createdAt||''))||b.data.id-a.data.id;});}
  function shownItems(){var q=$('affairsSearch').value.trim().toLowerCase(),state=$('affairsState').value;return allItems().filter(function(i){return (category==='all'||i.type===category)&&(!course||i.type!=='reviews'||String(i.data.courseId)===course)&&(!q||(title(i)+' '+text(i)+' '+(i.data.beforeLabel||'')+' '+(i.data.requestedLabel||'')).toLowerCase().includes(q))&&(state==='all'||state==='pending'&&i.type!=='notifications'&&i.data.status==='pending'||state==='unread'&&i.type==='notifications'&&!isRead(i.data)||state==='processed'&&(i.type==='notifications'?isRead(i.data):i.data.status!=='pending'));});}
  function render(){
    var items=shownItems(),pages=Math.max(1,Math.ceil(items.length/pageSize));page=Math.max(1,Math.min(page,pages));
    $('countAll').textContent=allItems().length;Object.keys(names).forEach(function(t){$('count'+t[0].toUpperCase()+t.slice(1)).textContent=sources[t].length;});
    document.querySelectorAll('[data-category]').forEach(function(b){b.setAttribute('aria-pressed',String(category===b.dataset.category));b.disabled=busy;});
    $('affairsCounts').textContent='未读通知 '+unread+(isTeacher()?' · 待处理申请 ':' · 待教师处理 ')+(sources.reviews.concat(sources.corrections).filter(function(r){return r.status==='pending';}).length);
    $('affairsRefresh').disabled=loading||busy;$('affairsReadAll').disabled=loading||busy||!!failures.notifications||!unread;
    $('affairsSearch').disabled=busy;$('affairsState').disabled=busy;
    var problems=Object.keys(failures).map(function(t){return names[t]+'加载失败：'+failures[t]+'。请点击“刷新”重试；该类事项的处理暂不可用。';});
    Object.keys(studentFailures).forEach(function(t){problems.push((t==='grades'?'可复核课程':'纠错选项')+'加载失败：'+studentFailures[t]+'。请点击“刷新”重试。');});
    syncCreate();
    ['affairsErrors','affairsDialogErrors'].forEach(function(id){$(id).textContent=problems.join(' ');$(id).hidden=!problems.length;});$('affairsDialogRefresh').hidden=!problems.length;$('affairsDialogRefresh').disabled=loading||busy;
    var visible=items.slice((page-1)*pageSize,page*pageSize);
    if(!visible.some(function(i){return i.key===selected;}))selected=visible.length?visible[0].key:null;
    $('affairsList').innerHTML=visible.map(function(i){var state=status(i);return '<button type="button" class="affairs-item'+(i.key===selected?' is-selected':'')+'" data-select="'+i.key+'" aria-pressed="'+(i.key===selected)+'"'+(busy?' disabled':'')+'><span class="affairs-row-head"><span class="affairs-kind">'+names[i.type]+'</span><strong>'+esc(title(i))+'</strong>'+(state==='未读'?'<i class="affairs-unread" aria-label="未读"></i>':'<span class="chip '+(state==='待处理'?'chip-draft':state==='已答复'||state==='已批准'?'chip-done':'chip-plain')+'">'+state+'</span>')+'</span><span class="affairs-preview">'+esc(text(i))+'</span><time>'+esc(i.data.createdAt||'')+'</time></button>';}).join('')||'<div class="affairs-empty">'+(loading?'正在读取事项…':problems.length?'部分事项未能加载，请刷新重试':'暂无符合条件的事项')+'</div>';
    $('affairsPager').innerHTML='<button type="button" class="btn btn-ghost btn-sm" data-page="-1"'+(page===1||busy?' disabled':'')+'>上一页</button><span class="current">第 '+page+' / '+pages+' 页 · 共 '+items.length+' 条</span><button type="button" class="btn btn-ghost btn-sm" data-page="1"'+(page===pages||busy?' disabled':'')+'>下一页</button>';
    renderDetail(items.find(function(i){return i.key===selected;}));
    var nav=document.querySelector('.side-nav a[href="affairs.html"] span');if(nav)nav.textContent='通知与申请'+(unread?' ('+unread+')':'');
  }
  function renderDetail(item){
    if(!item){$('affairsDetail').innerHTML='<div class="affairs-empty">'+(loading?'正在读取事项…':'选择左侧事项，查看详情与处理进度')+'</div>';return;}
    var r=item.data,state=status(item),pending=r.status==='pending',html='<div class="affairs-row-head"><span class="affairs-kind">'+names[item.type]+'</span><span class="chip '+(state==='待处理'?'chip-draft':'chip-plain')+'">'+state+'</span></div><h2>'+esc(item.type==='corrections'?(fields[r.fieldKey]||'资料')+'更正申请':item.type==='reviews'?'成绩复核申请':r.title)+'</h2><p class="cell-sub">'+(item.type==='notifications'?'通知时间：':isTeacher()?'申请人：'+esc(r.studentName)+' · 提交时间：':(item.type==='corrections'?'受理教师：'+esc(r.teacherName)+' · ':'')+'提交时间：')+esc(r.createdAt||'')+'</p>';
    if(item.type==='notifications'){
      html+='<div class="message-text">'+esc(r.message)+'</div><p class="affairs-note">站内通知仅展示最近 200 条；当前通知总数 '+noticeTotal+' 条。“全部标为已读”也会处理更早通知。</p><div class="affairs-actions">'+(!isRead(r)?'<button type="button" class="btn btn-ghost" data-action="read">标为已读</button>':'')+'<button type="button" class="btn btn-primary" data-action="related">查看相关事项</button></div>';
    }else if(item.type==='reviews'){
      html+='<div class="affairs-note"><strong>'+esc(r.courseLabel)+'</strong><p>申请时已公布成绩：'+esc(r.publishedScore)+'</p></div><div><h3>学生说明</h3><p class="message-text">'+esc(r.message)+'</p></div>';
      if(pending&&isTeacher())html+='<label for="affairsReply"><strong>处理说明</strong><textarea class="input" id="affairsReply" maxlength="1000" placeholder="填写成绩核对结果，最多1000字">'+esc(drafts[item.key]||'')+'</textarea></label><p class="affairs-note">答复不会自动修改成绩。如需改分，请进入课程工作台解锁并重新确认。</p><div class="affairs-actions"><a class="btn btn-ghost" href="workspace.html?course='+r.courseId+'">进入课程核对</a><button type="button" class="btn btn-primary" data-action="reply">提交答复</button></div>';
      else if(pending)html+='<p class="affairs-note">申请已送达任课教师，请等待答复。</p>';
      else html+='<div class="review-reply"><h3>教师答复</h3><p class="message-text">'+esc(r.reply||'')+'</p><small>'+esc(r.repliedAt||'')+'</small></div>';
    }else{
      html+='<div class="affairs-diff"><div><span>申请时资料</span><strong>'+esc(r.beforeLabel)+'</strong></div><b aria-hidden="true">→</b><div><span>建议更正为</span><strong>'+esc(r.requestedLabel)+'</strong></div></div><div><h3>学生说明</h3><p class="message-text">'+esc(r.reason)+'</p></div>';
      if(pending&&isTeacher())html+='<label for="affairsReply"><strong>处理说明（驳回时必填）</strong><textarea class="input" id="affairsReply" maxlength="1000" placeholder="填写核对结果或驳回原因，最多1000字">'+esc(drafts[item.key]||'')+'</textarea></label><p class="affairs-note">更正仅影响学生档案，登录名、历史课程分组和成绩保持原有归属。</p><div class="affairs-actions"><button type="button" class="btn btn-ghost" data-action="reject">驳回申请</button><button type="button" class="btn btn-primary" data-action="approve">批准并更正</button></div>';
      else if(pending)html+='<p class="affairs-note">等待指定教师核对，档案尚未变更。</p>';
      else html+='<div class="review-reply"><h3>处理说明</h3><p class="message-text">'+esc(r.reply||'未填写处理说明')+'</p><small>'+esc(r.processedAt||'')+'</small></div>';
    }
    $('affairsDetail').innerHTML=html;
    $('affairsDetail').querySelectorAll('button,textarea').forEach(function(b){b.disabled=busy||loading||!!failures[item.type];});
  }
  function sourcePath(type) {
    return type==='corrections'?'profile-requests':type;
  }

  function openStudentApplication(type, id) {
    busy=true;
    say('正在读取申请…');
    render();
    API.get(sourcePath(type)).then(function(data){
      sources[type]=data||[];
      delete failures[type];
      return true;
    },function(error){
      sources[type]=[];
      failures[type]=error.message;
      return false;
    }).then(function(loaded){
      busy=false;
      showStudentApplication(type,id,loaded);
    });
  }

  function showStudentApplication(type,id,loaded){
    category=type;
    course=null;
    params.delete('course');
    params.set('tab',type);
    history.replaceState(null,'','affairs.html?'+params);
    $('affairsSearch').value='';
    $('affairsState').value='all';

    var key=type+':'+id;
    var index=loaded ? shownItems().findIndex(function(item){return item.key===key;}) : -1;
    page=index>=0 ? Math.floor(index/pageSize)+1 : 1;
    selected=index>=0 ? key : null;
    say(index>=0 ? '' : loaded ? '该申请已失效或无权查看，已返回申请列表。' : '无法读取该申请，请在申请列表刷新重试。');
    render();

    if(index>=0){
      var reply=$('affairsDetail').querySelector('.review-reply')||$('affairsDetail');
      reply.tabIndex=-1;
      reply.focus();
    }
  }

  function openRelated(notice) {
    if(!isTeacher()&&/^[1-9][0-9]*$/.test(notice.targetId||'')){
      if(notice.targetType==='publication'){
        var params=new URLSearchParams({publication:notice.targetId});
        if(notice.targetCourseId)params.set('course',notice.targetCourseId);
        location.href='my-grades.html?'+params;
        return;
      }
      if(notice.targetType==='grades'){
        location.href='my-grades.html?'+new URLSearchParams({course:notice.targetId});
        return;
      }
      if(notice.targetType==='reviews'||notice.targetType==='profile'){
        openStudentApplication(notice.targetType==='reviews'?'reviews':'corrections', notice.targetId);
        return;
      }
    }
    var studentTarget=/^student:([1-9][0-9]*)$/.exec(notice.destination||'');
    if(studentTarget&&isTeacher()){location.href='classes.html?studentId='+studentTarget[1];return;}
    if(notice.destination==='grades'){location.href=isTeacher()?'courses.html':'my-grades.html';return;}
    category=notice.destination==='profile'?'corrections':'reviews';
    course=null;
    $('affairsState').value='all';
    page=1;
    selected=null;
    render();
  }

  function load(){
    if(loading&&load.started)return Promise.resolve();load.started=true;loading=true;render();
    var jobs=Object.keys(sources).map(function(type){
      return API.get(sourcePath(type)).then(function(data){delete failures[type];if(type==='notifications'){sources[type]=data.items||[];unread=Number(data.unread)||0;noticeTotal=Number(data.total)||0;}else sources[type]=data||[];}).catch(function(e){failures[type]=e.message;});
    });
    if(user&&!isTeacher()){
      jobs.push(API.get('my/grades').then(function(data){eligible=(data||[]).filter(function(c){return c.published;});delete studentFailures.grades;}).catch(function(e){studentFailures.grades=e.message;}));
      jobs.push(API.get('profile-requests/options').then(function(data){options=data;delete studentFailures.options;}).catch(function(e){studentFailures.options=e.message;}));
    }
    return Promise.all(jobs).then(function(){loading=false;render();});
  }
  function write(path,body,key,message,success){
    if(busy||loading)return;busy=true;say('正在提交…');render();
    API.post(path,body).then(function(){
      if(key)delete drafts[key];
      if(success)success();
      say(message);
      return load();
    }).catch(function(e){
      say(e.message||'提交失败，请重试');
      if(path==='profile-requests'&&e.code==='PROFILE_PENDING')return load();
    }).then(function(){busy=false;render();if(!creating&&createOpener){createOpener.focus();createOpener=null;}});
  }
  $('affairsRefresh').addEventListener('click',function(){if(!busy){if(user)load();else initialize();}});
  $('affairsSearch').addEventListener('input',function(){page=1;render();});$('affairsState').addEventListener('change',function(){page=1;render();});
  document.querySelector('.affairs-tabs').addEventListener('click',function(e){var b=e.target.closest('[data-category]');if(!b||busy)return;category=b.dataset.category;page=1;selected=null;course=null;params.delete('course');params.set('tab',category);history.replaceState(null,'','affairs.html?'+params);render();});
  $('affairsList').addEventListener('click',function(e){var b=e.target.closest('[data-select]');if(b&&!busy){selected=b.dataset.select;render();}});
  $('affairsPager').addEventListener('click',function(e){var b=e.target.closest('[data-page]');if(b&&!b.disabled){page+=Number(b.dataset.page);selected=null;render();}});
  $('affairsDetail').addEventListener('input',function(e){if(e.target.id==='affairsReply')drafts[selected]=e.target.value;});
  $('affairsReadAll').addEventListener('click',function(){write('notifications/read-all',{},null,'通知已全部标为已读');});
  $('affairsDetail').addEventListener('click',function(e){
    var button=e.target.closest('[data-action]'),item=allItems().find(function(i){return i.key===selected;});if(!button||!item||busy||loading||failures[item.type])return;
    var action=button.dataset.action,r=item.data,message=(drafts[item.key]||'').trim();
    if(action==='related'){openRelated(r);return;}
    if(action==='read'){write('notifications/'+r.id+'/read',{},null,'已标为已读');return;}
    if(!isTeacher())return;
    if(action==='reply'){if(!message){say('请先填写处理说明');$('affairsReply').focus();return;}write('reviews/'+r.id+'/reply',{message:message},item.key,'答复已发送，学生将收到站内通知');return;}
    if(action!=='approve'&&action!=='reject')return;
    if(action==='reject'&&!message){say('驳回时请填写处理说明');$('affairsReply').focus();return;}
    if(action==='approve'&&!window.confirm('批准后将'+(fields[r.fieldKey]||'资料')+'由“'+r.beforeLabel+'”改为“'+r.requestedLabel+'”，请确认已核对。'))return;
    write('profile-requests/'+r.id+'/process',{decision:action==='approve'?'approve':'reject',reply:message},item.key,action==='approve'?'资料已更正，学生将收到通知':'已驳回并发送处理说明');
  });
  function syncCreate(){
    var student=user&&!isTeacher();$('affairsStudentActions').hidden=!student;
    var open=!!(student&&creating),dialog=$('affairsCreate');
    document.querySelectorAll('[data-create]').forEach(function(b){b.setAttribute('aria-pressed',String(open&&creating===b.dataset.create));});
    document.body.classList.toggle('affairs-dialog-open',open);
    if(open&&!dialog.open)dialog.showModal();else if(!open&&dialog.open)dialog.close();
    if(!student)return;
    $('affairsReviewForm').hidden=creating!=='reviews';$('affairsCorrectionForm').hidden=creating!=='corrections';
    $('affairsCreateTitle').textContent=creating==='reviews'?'提交成绩复核':'提交资料纠错';
    document.querySelectorAll('[data-create]').forEach(function(b){b.disabled=busy;});$('affairsCreateClose').disabled=busy;
    var courses=$('affairsReviewCourse'),courseKey=JSON.stringify(eligible.map(function(c){return [c.courseId,c.code,c.name,c.termCode];}));
    if(courses.dataset.options!==courseKey){var chosen=courses.value||course;courses.innerHTML=eligible.map(function(c){return '<option value="'+Number(c.courseId)+'">'+esc(AcademicTerm.offeringName(c))+'</option>';}).join('');if(eligible.some(function(c){return String(c.courseId)===String(chosen);}))courses.value=chosen;courses.dataset.options=courseKey;}
    var reviewBlocked=loading||busy||!!failures.reviews||!!studentFailures.grades||!eligible.length;
    $('affairsReviewForm').querySelectorAll('input,select,textarea,button').forEach(function(el){el.disabled=reviewBlocked;});
    var reviewPending=sources.reviews.some(function(r){return r.status==='pending'&&String(r.courseId)===courses.value;});
    $('affairsReviewSubmit').disabled=reviewBlocked||reviewPending;$('affairsReviewSubmit').textContent=reviewPending?'该课程已有待处理申请':'提交复核申请';
    $('affairsReviewHint').textContent=studentFailures.grades?'课程读取失败，请刷新重试':!eligible.length?'已有公布成绩后，可在这里提交复核申请。':'';
    var correctionBlocked=loading||busy||!options||!!failures.corrections||!!studentFailures.options;
    $('affairsCorrectionForm').querySelectorAll('input,select,textarea,button').forEach(function(el){el.disabled=correctionBlocked;});
    if(!options)return;
    var optionKey=JSON.stringify([options.teachers,options.classes]);
    if($('affairsCorrectionTeacher').dataset.options!==optionKey){
      var teacher=$('affairsCorrectionTeacher').value,clazz=$('affairsCorrectionClass').value||String(options.profile.classId);
      $('affairsCorrectionTeacher').innerHTML=options.teachers.map(function(t){return '<option value="'+Number(t.id)+'">'+esc(t.name)+'</option>';}).join('');
      if(options.teachers.some(function(t){return String(t.id)===teacher;}))$('affairsCorrectionTeacher').value=teacher;
      $('affairsCorrectionClass').innerHTML=options.classes.map(function(c){return '<option value="'+Number(c.id)+'">'+esc(c.name)+'</option>';}).join('');
      if(options.classes.some(function(c){return String(c.id)===clazz;}))$('affairsCorrectionClass').value=clazz;
      $('affairsCorrectionTeacher').dataset.options=optionKey;
    }
    var field=$('affairsCorrectionField').value,isClass=field==='classId',isGender=field==='gender';
    $('affairsCorrectionCurrent').textContent=isClass?options.profile.className:(options.profile[field]||'未填写');
    $('affairsCorrectionValue').hidden=isClass||isGender;$('affairsCorrectionValue').disabled=correctionBlocked||isClass||isGender;
    $('affairsCorrectionGender').hidden=!isGender;$('affairsCorrectionGender').disabled=correctionBlocked||!isGender;$('affairsCorrectionValue').maxLength=field==='studentNo'?20:50;
    $('affairsCorrectionClass').hidden=!isClass;$('affairsCorrectionClass').disabled=correctionBlocked||!isClass;$('affairsCorrectionValueLabel').htmlFor=isClass?'affairsCorrectionClass':isGender?'affairsCorrectionGender':'affairsCorrectionValue';
    var correctionPending=sources.corrections.some(function(r){return r.fieldKey===field&&r.status==='pending';});
    $('affairsCorrectionSubmit').disabled=correctionBlocked||correctionPending||!options.teachers.length;$('affairsCorrectionSubmit').textContent=correctionPending?'该字段已有待处理申请':'提交纠错申请';
    if(!options.teachers.length)$('affairsCorrectionCurrent').textContent+='（暂无可受理教师，请联系学校）';
  }
  function startCreate(type,opener,field){
    createOpener=opener;
    say('');
    creating=type;
    category=type;
    page=1;
    selected=null;
    if(field)$('affairsCorrectionField').value=field;
    params.set('tab',category);
    history.replaceState(null,'','affairs.html?'+params);
    render();
    $('affairsCreateTitle').focus();
  }

  function openProfileCorrection(){
    if(!params.has('field')&&!params.has('request'))return;
    var field=params.get('field'),requestId=params.get('request');
    params.delete('field');
    params.delete('request');
    history.replaceState(null,'','affairs.html?'+params);
    if(category!=='corrections'||creating||user.role!=='STUDENT')return;
    if(!Object.hasOwn(fields,field)){
      say('该字段无法从个人信息页发起纠错，已返回资料纠错列表。');
      return;
    }
    if(failures.corrections){
      say('无法读取资料纠错申请，请在纠错列表刷新重试。');
      return;
    }

    var request=sources.corrections.find(function(row){
      return row.fieldKey===field&&(requestId===null ? row.status==='pending' : String(row.id)===requestId);
    });
    if(request||requestId!==null){
      showStudentApplication('corrections',request?.id,true);
      return;
    }
    if(studentFailures.options||!options?.profile){
      say('无法读取本人档案或纠错选项，请在纠错列表刷新重试。');
      return;
    }
    startCreate('corrections',document.querySelector('[data-create="corrections"]'),field);
  }

  document.querySelectorAll('[data-create]').forEach(function(b){b.addEventListener('click',function(){
    if(!user||isTeacher()||busy)return;
    startCreate(b.dataset.create,b);
  });});
  function closeCreate(){if(busy)return;creating=null;syncCreate();if(createOpener){createOpener.focus();createOpener=null;}}
  $('affairsCreateClose').addEventListener('click',closeCreate);
  $('affairsCreate').addEventListener('cancel',function(e){e.preventDefault();closeCreate();});
  $('affairsCreate').addEventListener('keydown',function(e){
    if(e.key!=='Tab')return;
    var controls=Array.from(this.querySelectorAll('button,input,select,textarea,[tabindex="0"]')).filter(function(el){return !el.disabled&&el.getClientRects().length;});
    var index=controls.indexOf(document.activeElement);
    if(!controls.length){e.preventDefault();$('affairsCreateTitle').focus();}
    else if(e.shiftKey&&index<=0){e.preventDefault();controls[controls.length-1].focus();}
    else if(!e.shiftKey&&(index<0||index===controls.length-1)){e.preventDefault();controls[0].focus();}
  });
  $('affairsCreate').addEventListener('close',function(){if(!$('affairsCreate').open){creating=null;syncCreate();}});
  $('affairsDialogRefresh').addEventListener('click',function(){if(!busy&&!loading)load();});
  $('affairsReviewCourse').addEventListener('change',syncCreate);$('affairsCorrectionField').addEventListener('change',syncCreate);
  function finishCreate(type){creating=null;category=type;course=null;params.delete('course');params.set('tab',type);history.replaceState(null,'','affairs.html?'+params);$('affairsSearch').value='';$('affairsState').value='all';page=1;selected=null;}
  $('affairsReviewForm').addEventListener('submit',function(e){
    e.preventDefault();syncCreate();if(!user||isTeacher()||$('affairsReviewSubmit').disabled)return;
    var id=Number($('affairsReviewCourse').value),message=$('affairsReviewMessage').value.trim();
    if(!id||!message){say('请选择课程并填写复核说明');return;}
    write('reviews',{courseId:id,message:message},null,'申请已提交，请等待任课教师答复',function(){$('affairsReviewMessage').value='';finishCreate('reviews');});
  });
  $('affairsCorrectionForm').addEventListener('submit',function(e){
    e.preventDefault();syncCreate();if(!user||isTeacher()||$('affairsCorrectionSubmit').disabled)return;
    var field=$('affairsCorrectionField').value,value=field==='classId'?$('affairsCorrectionClass').value:field==='gender'?$('affairsCorrectionGender').value:$('affairsCorrectionValue').value.trim(),reason=$('affairsCorrectionReason').value.trim(),teacher=Number($('affairsCorrectionTeacher').value);
    if(!value||!reason||!teacher){say('请填写建议值、受理教师和纠错说明');return;}
    write('profile-requests',{fieldKey:field,value:value,teacherId:teacher,reason:reason},null,'纠错申请已送达指定教师',function(){$('affairsCorrectionValue').value='';$('affairsCorrectionReason').value='';finishCreate('corrections');});
  });
  function initialize(){
    loading=true;$('affairsRefresh').disabled=true;
    return API.get('me').then(function(me){user=me;$('affairsRole').textContent=isTeacher()?'教师端':'学生端';$('affairsSubtitle').textContent=isTeacher()?'集中查看通知、处理成绩复核与资料纠错':'集中查看通知、提交申请与跟进教师处理结果';$('affairsSearch').placeholder=isTeacher()?'搜索学生、课程或申请内容':'搜索课程或申请内容';return load().then(openProfileCorrection);}).catch(function(e){loading=false;say(e.message||'身份确认失败，请刷新重试');render();});
  }
  initialize();
})();

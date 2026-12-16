(function(){
  'use strict';
  var $=function(id){return document.getElementById(id);},esc=window.APP.esc;
  var current=null,draft=null,busy=false,stale=false,dialog=$('contactDialog'),host=$('profileBody');
  function value(v){return v||'未填写';}
  var pending=new Map(),requestsFailed=false,loadVersion=0;
  function field(label,v,key){
    var link=key?'<a class="profile-field-action" data-correction-field="'+key+'" data-field-label="'+esc(label)+'" href="'+correctionUrl(key)+'">申请纠错</a>':'';
    return '<div class="profile-field"><dt>'+esc(label)+'</dt><dd>'+esc(value(v))+'</dd>'+link+'</div>';
  }
  function correctionUrl(key,requestId){
    var params=new URLSearchParams({tab:'corrections',field:key});
    if(requestId!=null)params.set('request',requestId);
    return 'affairs.html?'+params;
  }
  function showCorrectionLinks(){
    host.querySelectorAll('[data-correction-field]').forEach(function(link){
      var key=link.dataset.correctionField,id=pending.get(key);
      link.href=correctionUrl(key,id);
      link.textContent=id!=null?'查看处理进度':'申请纠错';
      link.setAttribute('aria-label',link.dataset.fieldLabel+' · '+link.textContent);
    });
    var status=$('profileCorrectionStatus');
    if(status)status.hidden=!requestsFailed;
  }
  function paint(p){
    current=p;$('relatedCard').hidden=false;
    host.innerHTML='<section class="card profile-record-card"><div class="profile-summary"><span class="avatar-lg">'+esc((p.name||'学').charAt(0))+'</span><div><div class="profile-name">'+esc(p.name)+'</div><div class="profile-role">'+esc(p.className)+' · 学生</div></div></div>'+
      '<section class="profile-section"><div class="card-head"><h2 class="card-title">基本信息</h2><a href="affairs.html?tab=corrections">资料有误？申请纠错</a></div><dl class="profile-fields profile-basic-fields">'+field('姓名',p.name,'name')+field('性别',p.gender,'gender')+field('学号',p.studentNo,'studentNo')+field('当前班级',p.className,'classId')+field('登录账号',p.loginName)+'</dl><p class="profile-contact-note">基本信息由教师维护；学号更正后，登录账号保持不变。</p><p id="profileCorrectionStatus" class="profile-contact-note" role="status" hidden>待处理申请读取失败，可进入<a href="affairs.html?tab=corrections">资料纠错列表</a>刷新重试。</p></section>'+
      '<section class="profile-section"><div class="card-head"><h2 class="card-title">联系方式</h2><button type="button" class="btn btn-ghost btn-sm" id="editContacts" aria-haspopup="dialog" aria-controls="contactDialog">编辑联系方式</button></div><dl class="profile-fields profile-contact-fields">'+field('联系电话',p.phone)+field('电子邮箱',p.email)+'</dl><p class="profile-contact-note">'+(p.contactUpdatedAt?'最近更新：'+esc(p.contactUpdatedAt)+' · ':'')+'本人可修改，保存后将通知当前任课教师。</p></section></section>';
    showCorrectionLinks();
  }
  function message(text){$('contactMessage').textContent=text||'';$('contactMessage').hidden=!text;}
  function setBusy(state){busy=state;dialog.setAttribute('aria-busy',String(state));dialog.querySelectorAll('input,button').forEach(function(el){el.disabled=state;});$('contactSave').disabled=state||stale;}
  function close(){if(busy)return;dialog.close();document.body.classList.remove('contact-dialog-open');var opener=$('editContacts');if(opener)opener.focus();}
  function open(){
    if(!current||busy)return;
    if(!draft){draft={phone:current.phone||'',email:current.email||'',version:Number(current.contactVersion)||0};stale=false;message('');$('contactLatest').hidden=true;$('contactReload').hidden=true;}
    $('contactPhone').value=draft.phone;$('contactEmail').value=draft.email;setBusy(false);dialog.showModal();document.body.classList.add('contact-dialog-open');$('contactDialogTitle').focus();
  }
  host.addEventListener('click',function(e){if(e.target.closest('#editContacts'))open();if(e.target.closest('#profileRetry'))load();});
  $('contactClose').addEventListener('click',close);
  dialog.addEventListener('cancel',function(e){e.preventDefault();close();});
  dialog.addEventListener('close',function(){document.body.classList.remove('contact-dialog-open');});
  dialog.addEventListener('keydown',function(e){
    if(e.key!=='Tab')return;var controls=Array.from(dialog.querySelectorAll('button,input')).filter(function(el){return !el.disabled&&el.getClientRects().length;}),index=controls.indexOf(document.activeElement);
    if(!controls.length){e.preventDefault();$('contactDialogTitle').focus();}
    else if(e.shiftKey&&index<=0){e.preventDefault();controls[controls.length-1].focus();}
    else if(!e.shiftKey&&(index<0||index===controls.length-1)){e.preventDefault();controls[0].focus();}
  });
  $('contactPhone').addEventListener('input',function(){draft.phone=this.value;});$('contactEmail').addEventListener('input',function(){draft.email=this.value;});
  $('contactReload').addEventListener('click',function(){
    if(busy)return;setBusy(true);message('正在读取最新资料…');
    API.get('profile').then(function(p){paint(p);draft.version=Number(p.contactVersion)||0;stale=false;$('contactLatest').hidden=false;$('contactLatest').textContent='最新联系电话：'+value(p.phone)+'；最新电子邮箱：'+value(p.email)+'。你的输入已保留，请核对后再保存。';$('contactReload').hidden=true;message('');}).catch(function(e){message(e.message||'读取失败，请重试');}).then(function(){setBusy(false);});
  });
  $('contactForm').addEventListener('submit',function(e){
    e.preventDefault();if(busy||stale||!draft)return;
    var phone=$('contactPhone').value.trim(),email=$('contactEmail').value.trim(),digits=phone.replace(/[^0-9]/g,'').length;
    if(phone&&(!/^[+0-9() -]+$/.test(phone)||digits<7||digits>15||phone.length>20)){message('联系电话须包含7至15位数字，可包含+、空格、括号或短横线，总长度不超过20位');$('contactPhone').focus();return;}
    draft.phone=phone;draft.email=email;setBusy(true);message('正在保存…');
    API.put('profile/contacts',{phone:phone,email:email,version:draft.version}).then(function(result){
      paint(result.profile);draft=null;stale=false;dialog.close();document.body.classList.remove('contact-dialog-open');
      var notice=$('profileNotice');if(!notice){notice=document.createElement('p');notice.id='profileNotice';notice.setAttribute('role','status');host.prepend(notice);}
      notice.textContent=result.changed?'联系方式已保存'+(result.notifiedTeachers?'，已通知'+result.notifiedTeachers+'位任课教师':'，当前没有需要通知的任课教师'):'联系方式没有变化';
    }).catch(function(err){message(err.message||'保存失败，请重试');if(err.code==='CONTACT_CHANGED'){stale=true;$('contactReload').hidden=false;}}).then(function(){setBusy(false);if(!dialog.open){var opener=$('editContacts');if(opener)opener.focus();}});
  });
  function load(){
    var version=++loadVersion;
    pending.clear();
    requestsFailed=false;
    host.innerHTML='<section class="card"><p class="list-hint">正在读取个人资料…</p></section>';
    API.get('profile').then(function(profile){
      if(version===loadVersion)paint(profile);
    }).catch(function(err){
      if(version!==loadVersion||err.code==='UNAUTHORIZED'||err.code==='PWD_CHANGE_REQUIRED')return;
      $('relatedCard').hidden=true;
      host.innerHTML='<section class="card"><h2 class="card-title">个人资料读取失败</h2><p class="profile-contact-note">'+
        esc(err.message||'请稍后重试')+'</p><div class="card-actions"><button type="button" class="btn btn-primary" id="profileRetry">重试</button>'+
        '<a href="affairs.html?tab=corrections">查看资料纠错列表</a></div></section>';
    });
    API.get('profile-requests').then(function(rows){
      if(version!==loadVersion)return;
      (rows||[]).forEach(function(row){
        if(row.status==='pending')pending.set(row.fieldKey,row.id);
      });
      showCorrectionLinks();
    }).catch(function(err){
      if(version!==loadVersion||err.code==='UNAUTHORIZED'||err.code==='PWD_CHANGE_REQUIRED')return;
      requestsFailed=true;
      showCorrectionLinks();
    });
  }
  window.addEventListener('pageshow',function(event){
    if(event.persisted&&!busy&&!dialog.open)load();
  });
  load();
})();

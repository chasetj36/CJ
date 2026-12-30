(function(){
  'use strict';
  var $=function(id){return document.getElementById(id);},esc=window.APP.esc;
  var current=null,draft=null,busy=false,stale=false,dialog=$('contactDialog'),host=$('profileBody');
  function value(v){return v||'未填写';}
  var pending=new Map(),requestsFailed=false,loadVersion=0;

  const icons = window.APP.ICON;
  const labels = {name:'姓名',gender:'性别',studentNo:'学号',classId:'当前班级'};
  const paths = {
    gender:'M22 12a10 10 0 1 1-20 0 10 10 0 0 1 20 0M8 14q4 5 8 0M9 9h.1M15 9h.1',
    studentNo:'M2 5h20v14H2zM14 10h4M14 14h3M6 15q3-4 6 0M11 10a2 2 0 1 1-4 0 2 2 0 1 1 4 0',
    classId:'M2 20v-2q0-5 6-5t6 5v2M12 7a4 4 0 1 1-8 0 4 4 0 1 1 8 0M16 4q6 3 0 6M17 13q5 1 5 7',
    login:'M5 10h14v11H5zM8 10V7a4 4 0 0 1 8 0v3M12 14v3',
    phone:'M4 3h5l1 5-3 2q2 5 7 7l2-3 5 1v5q0 2-4 1Q4 18 3 6q0-3 1-3Z',
    email:'M2 5h20v14H2zM2 6l10 8L22 6',
    history:'M3 4v6h6M3 10a9 9 0 1 1 2 9M12 7v6l4 2'
  };
  function icon(key) {
    return key === 'name' ? icons.user : '<svg aria-hidden="true" viewBox="0 0 24 24"><path d="'+paths[key]+'"/></svg>';
  }
  let recent = null;
  function field(label,v,key){
    const action = key ? '<a class="profile-field-action" data-correction-field="'+key+'" data-field-label="'+label+'" href="'+correctionUrl(key)+'">申请纠错</a>' : '<small>固定账号</small>';
    return '<div class="profile-field"><dt>'+icon(key || 'login')+label+'</dt><dd>'+esc(value(v))+'</dd>'+action+'</div>';
  }
  function showRecent(){
    const node=$('recentRequests');
    if(!node)return;
    if(requestsFailed || !recent?.length){
      node.textContent=requestsFailed?'暂时无法读取申请，请在纠错列表重试。':recent?'暂无纠错申请':'正在读取申请…';
      return;
    }
    node.innerHTML=recent.slice(0,2).map(r=>{
      const status={pending:'待处理',approved:'已批准',rejected:'已驳回'}[r.status] || '查看记录';
      return `<a href="${correctionUrl(r.fieldKey,r.id)}">${icon(r.fieldKey)}
        <span>${labels[r.fieldKey] || '资料'}更正申请<time>${esc(r.createdAt)}</time></span>
        <small class="state-${esc(r.status)}">${status}</small>${icons.chevron}</a>`;
    }).join('');
  }
  function showContacts(visible){
    const phone=current.phone || '', email=current.email || '', digits=phone.replace(/\D/g,'');
    const at=email.indexOf('@');
    $('phoneValue').textContent=value(visible || !phone ? phone : digits.slice(0,3)+' **** '+digits.slice(digits.length>=10?-4:-2));
    $('emailValue').textContent=value(visible || !email ? email : at<1?'***':email.slice(0,Math.min(2,at-1))+'***'+email.slice(at));
    const toggle=$('toggleContacts');
    toggle.hidden=!phone&&!email;
    toggle.setAttribute('aria-pressed',String(visible));
    toggle.innerHTML=icons.eye+(visible?'隐藏完整信息':'显示完整信息');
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
    showRecent();
    var status=$('profileCorrectionStatus');
    if(status)status.hidden=!requestsFailed;
  }
  function paint(p){

    current=p;
    host.innerHTML=`<section class="profile-summary">
      <span class="avatar-lg">${esc(Array.from(p.name||'学')[0])}</span>
      <div><h2>${esc(p.name)} <small>学生</small></h2><p>${esc(value(p.className))}　·　学号 ${esc(value(p.studentNo))}</p></div>
    </section>
    <div class="profile-columns">
      <section class="card profile-basic">
        <header><h2>${icon('studentNo')}基本信息</h2><small>由教师维护</small></header>
        <dl>${field('姓名',p.name,'name')}${field('性别',p.gender,'gender')}${field('学号',p.studentNo,'studentNo')}${field('当前班级',p.className,'classId')}${field('登录账号',p.loginName)}</dl>
        <p class="profile-contact-note">学号更正后，登录账号保持不变。转班不会改变已加入课程的班级分组和已有成绩。</p>
        <p id="profileCorrectionStatus" role="status" hidden>申请读取失败，请进入<a href="affairs.html?tab=corrections">资料纠错列表</a>重试。</p>
      </section>
      <section class="card">
        <header><h2>${icon('phone')}联系方式</h2><button class="btn btn-sm" id="editContacts" aria-haspopup="dialog" aria-controls="contactDialog">${icons.pencil}编辑联系方式</button></header>
        <div class="contact-line">${icon('phone')}<div>联系电话<strong id="phoneValue"></strong></div></div>
        <div class="contact-line">${icon('email')}<div>电子邮箱<strong id="emailValue"></strong></div></div>
        <footer><small>${p.contactUpdatedAt?'最近更新　'+esc(p.contactUpdatedAt):'本人可修改'}</small>
          <button id="toggleContacts"></button></footer>
      </section>
      <section class="card">
        <header><h2>${icon('history')}最近纠错申请</h2><a href="affairs.html?tab=corrections">查看全部 ›</a></header>
        <div id="recentRequests"></div>
      </section>
    </div>`;
    showContacts(false);
    $('toggleContacts').onclick=function(){showContacts(this.getAttribute('aria-pressed')!=='true');};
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
  $('contactDiscard').onclick=function(){if(!busy){draft=null;close();}};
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
    recent=null;
    requestsFailed=false;
    host.innerHTML='<section class="card"><p class="list-hint">正在读取个人资料…</p></section>';
    API.get('profile').then(function(profile){
      if(version===loadVersion)paint(profile);
    }).catch(function(err){
      if(version!==loadVersion||err.code==='UNAUTHORIZED'||err.code==='PWD_CHANGE_REQUIRED')return;

      host.innerHTML='<section class="card"><h2 class="card-title">个人资料读取失败</h2><p class="profile-contact-note">'+
        esc(err.message||'请稍后重试')+'</p><div class="card-actions"><button type="button" class="btn btn-primary" id="profileRetry">重试</button>'+
        '<a href="affairs.html?tab=corrections">查看资料纠错列表</a></div></section>';
    });
    API.get('profile-requests').then(function(rows){
      if(version!==loadVersion)return;
      recent=(rows||[]).slice().sort((a,b)=>b.id-a.id);
      recent.forEach(function(row){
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

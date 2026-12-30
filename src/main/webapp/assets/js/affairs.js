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
  var inbox, priority, mobileDetail = false;
  var narrow = window.matchMedia('(max-width: 900px)');
  var quickReplies = {
    reviews: [
      ['核对无误','经核对，已公布的成绩无误。'],
      ['需要更正','经核对，成绩需要更正。请以更正后重新公布的成绩为准。'],
      ['补充材料','请补充需要核对的作业或考试信息，以便进一步核实。']
    ],
    corrections: [
      ['资料相符','经核对，申请内容与所提供的材料相符。'],
      ['信息不符','申请内容与现有材料不符，请核实后重新提交。'],
      ['补充材料','请补充能够证明该项信息的材料后重新提交。']
    ]
  };

  function initInbox() {
    if (inbox) return;
    inbox = document.querySelector('.main');
    inbox.classList.add('a1-inbox', isTeacher() ? 'teacher-inbox' : 'student-inbox');
    pageSize = 5;
    var controls = $('teacherInboxControls').content.cloneNode(true);
    if (!isTeacher()) {
      controls.querySelector('[data-scope=draft]').remove();
      const pending = controls.querySelector('[data-scope=pending]');
      pending.firstChild.textContent = '待教师处理 ';
      pending.parentNode.append(pending);
    }
    $('affairsSubtitle').replaceWith(controls.querySelector('.inbox-counts'));
    $('affairsRole').hidden = $('affairsCounts').hidden = true;
    var readAll = $('affairsReadAll');
    readAll.textContent = '全部通知标为已读';
    $('affairsRefresh').before(readAll);
    $('affairsRefresh').innerHTML = '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M20 11a8 8 0 1 0-2 6M20 4v7h-7"/></svg>刷新';
    var toolbar = inbox.querySelector('.affairs-toolbar');
    toolbar.prepend(inbox.querySelector('.affairs-tabs'));
    var search = document.createElement('div');
    search.className = 'inbox-search';
    search.innerHTML = window.APP.ICON.search;
    $('affairsSearch').before(search);
    search.append($('affairsSearch'));
    $('affairsSearch').type = 'search';
    $('affairsSearch').placeholder = '搜索姓名、课程或内容';
    const listHead = controls.querySelector('.inbox-list-head');
    $('affairsList').before(listHead);
    if (isTeacher()) {
      $('affairsState').add(new Option('有草稿','draft'));
      priority = $('inboxPriority');
      priority.addEventListener('change', resetResults);
    } else {
      listHead.querySelector('label').remove();
      listHead.append(readAll, $('affairsRefresh'));
      readAll.textContent = '全部标为已读';
      const actions = $('affairsStudentActions');
      inbox.querySelector('.card-actions').append(actions);
      const review = actions.querySelector('[data-create=reviews]');
      review.classList.replace('btn-ghost','btn-primary');
      actions.append(review);
      $('affairsSearch').placeholder = '搜索课程、通知或申请内容';
    }
    narrow.addEventListener('change', () => showOnPhone(false));
    inbox.querySelector('.inbox-counts').addEventListener('click', function (event) {
      var button = event.target.closest('[data-scope]');
      if (!button || busy) return;
      var scope = button.dataset.scope;
      $('affairsState').value = $('affairsState').value === scope ? 'all' : scope;
      $('affairsSearch').value = '';
      inbox.querySelector('[data-category="all"]').click();
    });
    $('affairsDetail').tabIndex = -1;
  }

  function pendingItem(item) {
    return item.type !== 'notifications' && item.data.status === 'pending';
  }
  function hasDraft(item) {
    return pendingItem(item) && !!(drafts[item.key] || '').trim();
  }
  // 草稿只留在当前页面。临时进入账号设置时保留原页，避免丢失未发送的答复。
  document.addEventListener('notifications:loaded', function () {
    if (inbox && isTeacher()) updateDraftCount(Object.values(drafts).filter(v => v.trim()).length);
  });
  function updateDraftCount(count) {
    $('inboxDrafts').textContent = count;
    document.querySelectorAll('.side-user, #navNotices a').forEach(function (link) {
      if (count) {
        link.target = '_blank';
        link.rel = 'noopener';
        link.title = '在新标签页打开，保留本页草稿';
      } else {
        link.removeAttribute('target');
        link.removeAttribute('rel');
        link.title = link.classList.contains('side-user') ? link.getAttribute('aria-label') : '';
      }
    });
  }
  function updateInboxCounts() {
    var items = allItems();
    $('inboxPending').textContent = items.filter(pendingItem).length;
    $('inboxUnread').textContent = unread;
    if (priority) {
      updateDraftCount(items.filter(hasDraft).length);
      priority.disabled = busy;
    }
    inbox.querySelectorAll('[data-scope]').forEach(function (button) {
      button.disabled = busy;
      button.setAttribute('aria-pressed', String(button.dataset.scope === $('affairsState').value));
    });
  }

  function showOnPhone(open) {
    if (!inbox) return;
    if (!open && !mobileDetail) return;
    mobileDetail = open && !!selected && narrow.matches;
    inbox.classList.toggle('reading', mobileDetail);
    if (!narrow.matches) return;
    var focus = mobileDetail ? $('affairsDetail') : $('affairsList').querySelector('.is-selected');
    if (focus) focus.focus({preventScroll:true});
    window.scrollTo(0, 0);
  }

  function badge(item) {
    var label = status(item);
    if (label === '未读') return '<span class="inbox-new">未读</span>';
    var tone = label === '待处理' ? 'draft' : label === '已答复' || label === '已批准' ? 'done' : label === '已驳回' ? 'danger' : 'plain';
    return '<span class="chip chip-' + tone + '">' + label + '</span>';
  }

  function listEntry(item) {
    var active = item.key === selected;
    var stamp = item.data.createdAt || '';
    var date = new Date(), today = [date.getFullYear(),String(date.getMonth()+1).padStart(2,'0'),String(date.getDate()).padStart(2,'0')].join('-');
    var shortDate = stamp.startsWith(today) ? stamp.slice(11,16) : stamp.slice(0,10);
    var heading = title(item);
    if (isTeacher() && item.type === 'reviews') heading = item.data.studentName + ' · ' + courseName(item.data);
    return `<button type="button" class="affairs-item${active?' is-selected':''}" data-select="${esc(item.key)}"
      aria-pressed="${active}" ${busy?'disabled':''}>
      <span class="inbox-line"><span class="affairs-kind">${names[item.type]}</span>
        <span class="inbox-draft" ${hasDraft(item)?'':'hidden'}>草稿</span>
        <time title="${esc(stamp)}">${esc(shortDate)}</time></span>
      <span class="inbox-line"><strong>${esc(heading)}</strong>${badge(item)}</span>
      <span class="affairs-preview">${esc(text(item))}</span>
    </button>`;
  }

  function courseName(row) {
    var label = row.courseLabel || '';
    var split = label.indexOf(' · ');
    return split < 0 ? label : label.slice(split+3);
  }

  function renderInbox(items, visible, pages, problems) {
    updateInboxCounts();
    var done = !loading && !problems.length && !Number($('inboxPending').textContent);
    var empty = loading ? '正在读取事项…' : problems.length ? '部分事项未能加载，请刷新重试' :
      done && $('affairsState').value==='pending' ? '全部申请已处理' :
      $('affairsSearch').value.trim() || $('affairsState').value !== 'all' ? '暂无符合条件的事项' :
      category === 'notifications' ? '暂无通知' : category === 'all' ? '暂无通知与申请' : '暂无申请';
    $('affairsList').innerHTML = visible.map(listEntry).join('') || '<div class="affairs-empty">'+empty+'</div>';
    $('affairsPager').innerHTML = `<span>共 ${items.length} 条</span>
      <button type="button" data-page="-1" aria-label="上一页" ${page===1||busy?'disabled':''}>‹</button>
      <span class="current" aria-live="polite">${page} / ${pages}</span>
      <button type="button" data-page="1" aria-label="下一页" ${page===pages||busy?'disabled':''}>›</button>`;
    var item = visible.find(function (entry) { return entry.key===selected; });
    if (!item) {
      $('affairsDetail').innerHTML = '<div class="affairs-empty">'+(loading?'正在加载…':problems.length?'请刷新后重新读取事项':empty==='全部申请已处理'?'没有待处理的申请了':'请调整筛选条件或选择其他分类')+'</div>';
      if (mobileDetail) showOnPhone(false);
      return;
    }
    if (isTeacher()) renderTeacherDetail(item, items, done);
    else renderStudentDetail(item);
  }

  function replyEditor(item) {
    var review = item.type === 'reviews';
    var draft = drafts[item.key] || '';
    var tools = quickReplies[item.type].map(function (pair, index) {
      return '<button type="button" data-action="quick" data-index="'+index+'" title="'+esc(pair[1])+'">'+pair[0]+'</button>';
    }).join('');
    var actions = review
      ? `<a href="workspace.html?course=${Number(item.data.courseId)}" class="btn btn-ghost" target="_blank" rel="noopener">进入课程工作台 ↗</a>
        <button type="button" class="btn btn-primary" data-action="reply">发送答复</button>`
      : `<button type="button" class="btn btn-ghost" data-action="reject">驳回申请</button>
        <button type="button" class="btn btn-primary" data-action="approve">批准并更正</button>`;
    return `<div class="inbox-editor">
      <label for="affairsReply">处理说明${review?'':'（驳回时必填）'}</label>
      <div class="inbox-templates">快捷答复 ${tools}</div>
      <div class="inbox-field">
        <textarea class="input" id="affairsReply" maxlength="1000" aria-describedby="replyHelp" placeholder="${review?'填写核对结果，说明核对了哪些分项。':'填写核对结果或驳回原因。'}">${esc(draft)}</textarea>
        <span id="replyLength">${draft.length} / 1000</span>
      </div>
      <p id="replyHelp">${review?'答复不会改动成绩。如需改分，请前往课程工作台。':'更正仅影响学生档案，登录名、历史课程分组和成绩不变。'}</p>
      <p id="replyError" role="alert" hidden></p>
    </div><div class="affairs-actions">${actions}</div>`;
  }

  function renderTeacherDetail(item, items, done) {
    var r = item.data, review = item.type === 'reviews', notice = item.type === 'notifications';
    var heading = notice ? r.title : review ? '成绩复核申请' : (fields[r.fieldKey] || '资料')+'更正申请';
    var html = `<button type="button" class="inbox-back" data-action="back">‹ 返回事项列表</button>
      <header class="inbox-detail-head">
        <div class="inbox-line"><span>${names[item.type]}</span>${badge(item)}</div>
        <h2>${esc(heading)}</h2>
        <p>${notice?'通知时间 ':'申请人 '+esc(r.studentName)+'　·　'}${esc(r.createdAt)}</p>
      </header>`;
    if (notice) {
      html += `<div class="message-text">${esc(r.message)}</div>
        <p class="affairs-note">共 ${noticeTotal} 条通知，最多展示最近 200 条。全部标为已读也会处理更早的通知。</p>
        <div class="affairs-actions">${isRead(r)?'':'<button type="button" class="btn btn-ghost" data-action="read">标为已读</button>'}
        <button type="button" class="btn btn-primary" data-action="related">查看相关事项</button></div>`;
    } else {
      html += review
        ? `<div class="inbox-course"><div><strong>${esc(courseName(r))}</strong><small>${AcademicTerm.label(r.termCode)}</small></div>
          <div>申请时已公布成绩<strong>${r.publishedScore == null ? '未留存' : esc(r.publishedScore)+' 分'}</strong></div></div>`
        : `<div class="affairs-diff"><div><span>申请时资料</span><strong>${esc(r.beforeLabel)}</strong></div>
          <b aria-hidden="true">→</b><div><span>建议更正为</span><strong>${esc(r.requestedLabel)}</strong></div></div>`;
      html += '<div><h3>学生说明</h3><p class="message-text">'+esc(text(item))+'</p></div>';
      if (pendingItem(item)) {
        html += replyEditor(item);
      } else {
        var next = items.some(pendingItem);
        html += `<div class="review-reply"><h3>处理记录</h3>
          <p>${esc(r.createdAt)}　提交申请</p><p>${esc(r.repliedAt || r.processedAt)}　${status(item)}</p>
          <p class="message-text">${esc(r.reply || '未填写处理说明')}</p></div>
          <div class="affairs-actions">${done ? '全部申请已处理' : next ?
            '<button type="button" class="btn btn-primary" data-action="next">下一条待办 →</button>' : '当前筛选下没有其他待办'}</div>`;
      }
    }
    $('affairsDetail').innerHTML = html;
    $('affairsDetail').querySelectorAll('button,textarea').forEach(function (el) {
      el.disabled = busy || loading || (!!failures[item.type] && el.dataset.action !== 'back');
    });
  }

  function appendTemplate(item, index) {
    var input = $('affairsReply'), value = input.value;
    var result = value + (value && !value.endsWith('\n') ? '\n' : '') + quickReplies[item.type][index][1];
    if (result.length > input.maxLength) {
      $('replyError').textContent = '追加后将超过 1000 字，原文已保留。';
      $('replyError').hidden = false;
    } else {
      input.value = result;
      input.dispatchEvent(new Event('input', {bubbles:true}));
    }
    input.focus();
  }

  function selectInResults(item) {
    var items = shownItems();
    page = Math.floor(items.findIndex(function (row) { return row.key === item.key; })/pageSize)+1;
    selected = item.key;
    render();
    showOnPhone(true);
  }

  function allItems(){var out=[];Object.keys(sources).forEach(function(type){sources[type].forEach(function(r){out.push({key:type+':'+r.id,type:type,data:r});});});return out.sort(function(a,b){if(priority?.checked && pendingItem(a)!==pendingItem(b))return pendingItem(a)?-1:1;return String(b.data.createdAt||'').localeCompare(String(a.data.createdAt||''))||b.data.id-a.data.id;});}
  function shownItems(){var q=$('affairsSearch').value.trim().toLowerCase(),state=$('affairsState').value;return allItems().filter(function(i){return (category==='all'||i.type===category)&&(!course||i.type!=='reviews'||String(i.data.courseId)===course)&&(!q||(title(i)+' '+text(i)+' '+(i.data.beforeLabel||'')+' '+(i.data.requestedLabel||'')).toLowerCase().includes(q))&&(state==='all'||state==='draft'&&hasDraft(i)||state==='pending'&&i.type!=='notifications'&&i.data.status==='pending'||state==='unread'&&i.type==='notifications'&&!isRead(i.data)||state==='processed'&&(i.type==='notifications'?isRead(i.data):i.data.status!=='pending'));});}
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
    if (inbox && selected) {
      var index = items.findIndex(function (item) { return item.key === selected; });
      if (index >= 0) page = Math.floor(index/pageSize)+1;
    }
    if (mobileDetail && !items.some(i => i.key === selected)) showOnPhone(false);
    var visible=items.slice((page-1)*pageSize,page*pageSize);
    if(!visible.some(function(i){return i.key===selected;}))selected=visible.length?visible[0].key:null;
    if (inbox) {
      renderInbox(items, visible, pages, problems);
      return;
    }
  }

  function reviewScores(review) {
    const grade = !studentFailures.grades && eligible.find(c => String(c.courseId) === String(review.courseId));
    return `<div class="inbox-course">
      <div><strong>${esc(review.courseLabel)}</strong><small>${esc(AcademicTerm.label(review.termCode))}</small>
      <small>申请时成绩　${esc(review.publishedScore ?? '未留存')}</small></div>
      <div>当前公布成绩<strong>${esc(grade?.score ?? '—')}</strong></div></div>`;
  }

  function renderStudentDetail(item) {
    const r = item.data, notice = item.type === 'notifications', review = item.type === 'reviews';
    const heading = notice ? r.title : review ? '成绩复核申请' : (fields[r.fieldKey] || '资料') + '更正申请';
    const linked = notice && r.targetType === 'reviews' && !failures.reviews
      ? sources.reviews.find(row => String(row.id) === String(r.targetId)) : null;
    const result = linked || (!notice && !pendingItem(item) ? r : null);
    const back = document.createElement('button');
    back.className = 'inbox-back';
    back.textContent = '‹ 返回事项列表';
    back.onclick = () => showOnPhone(false);
    let html = `<header class="inbox-detail-head">
      <div class="inbox-line"><span>${names[item.type]}</span>${badge(item)}</div>
      <h2>${esc(heading)}</h2><p>${notice ? '通知时间' : '提交时间'}　${esc(r.createdAt)}
      ${item.type === 'corrections' ? ' · 受理教师 ' + esc(r.teacherName) : ''}</p></header>`;
    if (review || linked) html += reviewScores(linked || r);
    if (item.type === 'corrections') html += `<div class="affairs-diff">
      <div><span>申请时资料</span><strong>${esc(r.beforeLabel)}</strong></div><b>→</b>
      <div><span>建议更正为</span><strong>${esc(r.requestedLabel)}</strong></div></div>`;
    html += `<div>${notice ? '' : '<h3>我的说明</h3>'}<p class="message-text">${esc(text(item))}</p></div>`;
    if (result && result.status !== 'pending') {
      html += `<div class="review-reply"><h3>${review || linked ? '教师答复' : '处理说明'}</h3>
        <p class="message-text">${esc(result.reply || '未填写处理说明')}</p>
        <small>${esc(result.repliedAt || result.processedAt)}</small></div>`;
      if (review || linked) html += '<p class="cell-sub">教师答复不会直接修改成绩，请以正式公布结果为准。</p>';
    }
    if (pendingItem(item)) html += '<p class="affairs-note">' + (review ? '申请已送达任课教师，请等待答复。' : '等待指定教师核对，档案尚未变更。') + '</p>';
    if (notice) html += `<p class="cell-sub">共 ${noticeTotal} 条通知，最多展示最近 200 条。全部标为已读也会处理更早的通知。</p>
      <div class="affairs-actions">${isRead(r) ? '' : '<button class="btn btn-ghost" data-action="read">标为已读</button>'}
      <button class="btn btn-primary" data-action="related">查看相关事项</button></div>`;
    if (review) html += '<div class="affairs-actions"><a class="btn btn-primary" href="my-grades.html?course=' + encodeURIComponent(r.courseId) + '">查看单科成绩</a></div>';
    const detail = $('affairsDetail');
    detail.innerHTML = html;
    detail.prepend(back);
    detail.querySelectorAll('[data-action]').forEach(b => b.disabled = busy || loading || !!failures[item.type]);
  }
  function sourcePath(type) {
    return type==='corrections'?'profile-requests':type;
  }

  function openApplication(type, id) {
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
      showApplication(type,id,loaded);
    });
  }

  function showApplication(type,id,loaded){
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

    if (inbox) {
      showOnPhone(index>=0);
      return;
    }
    if(index>=0){
      var reply=$('affairsDetail').querySelector('.review-reply')||$('affairsDetail');
      reply.tabIndex=-1;
      reply.focus();
    }
  }

  function openRelated(notice) {
    if(/^[1-9][0-9]*$/.test(notice.targetId||'')){
      if(!isTeacher()&&notice.targetType==='publication'){
        var targetParams=new URLSearchParams({publication:notice.targetId});
        if(notice.targetCourseId)targetParams.set('course',notice.targetCourseId);
        location.href='my-grades.html?'+targetParams;
        return;
      }
      if(!isTeacher()&&notice.targetType==='grades'){
        location.href='my-grades.html?'+new URLSearchParams({course:notice.targetId});
        return;
      }
      if(notice.targetType==='reviews'||notice.targetType==='profile'){
        openApplication(notice.targetType==='reviews'?'reviews':'corrections', notice.targetId);
        return;
      }
    }
    var studentTarget=/^student:([1-9][0-9]*)$/.exec(notice.destination||'');
    if(studentTarget&&isTeacher()){location.href='classes.html?studentId='+studentTarget[1];return;}
    if(notice.destination==='grades'){location.href=isTeacher()?'courses.html':'my-grades.html';return;}
    category=notice.destination==='profile'?'corrections':'reviews';
    if (inbox) {
      $('affairsSearch').value = '';
      params.delete('course');
      params.set('tab',category);
      history.replaceState(null,'','affairs.html?'+params);
      showOnPhone(false);
      say('这条通知未关联具体申请，已打开对应分类。');
    }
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
    return Promise.all(jobs).then(function(){
      if (inbox) {
        var pending = new Set(allItems().filter(pendingItem).map(function (item) { return item.key; }));
        Object.keys(drafts).forEach(function (key) {
          if (!failures[key.split(':')[0]] && !pending.has(key)) delete drafts[key];
        });
      }
      loading=false;
      window.APP.renderNotices(failures.notifications ? null : { unread, items: sources.notifications });
      render();
    });
  }
  function write(path,body,key,message,success){
    if(busy||loading)return;busy=true;say('正在提交…');render();
    API.post(path,body).then(function(){
      if(key)delete drafts[key];
      if(success)success();
      say(message);
      return load().then(function () {
        if (!inbox || !key || failures[key.split(':')[0]]) return;
        if ($('affairsState').value === 'pending' && !shownItems().length) {
          say(message + (allItems().some(pendingItem) || Object.keys(failures).length ? '。当前筛选下没有其他待办。' : '。全部申请已处理。'));
        }
        if (mobileDetail && narrow.matches) window.scrollTo(0,0);
      });
    }).catch(function(e){
      say(e.message||'提交失败，请重试');
      if(path==='profile-requests'&&e.code==='PROFILE_PENDING')return load();
    }).then(function(){busy=false;render();if(!creating&&createOpener){createOpener.focus();createOpener=null;}});
  }
  $('affairsRefresh').addEventListener('click',function(){if(!busy){if(user)load();else initialize();}});
  function resetResults() {
    page=1;
    selected=null;
    if (inbox) say('');
    render();
  }
  $('affairsSearch').addEventListener('input',resetResults);
  $('affairsState').addEventListener('change',resetResults);
  document.querySelector('.affairs-tabs').addEventListener('click',function(e){var b=e.target.closest('[data-category]');if(!b||busy)return;category=b.dataset.category;
    if (inbox) {
      var filter = $('affairsState');
      if ((category==='notifications' && ['pending','draft'].includes(filter.value)) ||
          (['reviews','corrections'].includes(category) && filter.value==='unread')) filter.value='all';
      showOnPhone(false);
      say('');
    }
    page=1;selected=null;course=null;params.delete('course');params.set('tab',category);history.replaceState(null,'','affairs.html?'+params);render();});
  $('affairsList').addEventListener('click',function(e){var b=e.target.closest('[data-select]');if(b&&!busy){selected=b.dataset.select;if(inbox)say('');render();showOnPhone(true);}});
  $('affairsPager').addEventListener('click',function(e){var b=e.target.closest('[data-page]');if(b&&!b.disabled){page+=Number(b.dataset.page);selected=null;render();}});
  $('affairsDetail').addEventListener('input',function(e){
    if(e.target.id!=='affairsReply')return;
    drafts[selected]=e.target.value;
    $('replyLength').textContent=e.target.value.length+' / 1000';
    $('replyError').hidden=true;
    var marker=$('affairsList').querySelector('.is-selected .inbox-draft');
    if(marker)marker.hidden=!e.target.value.trim();
    updateDraftCount(Object.values(drafts).filter(function (v) {return v.trim();}).length);
  });
  $('affairsReadAll').addEventListener('click',function(){write('notifications/read-all',{},null,'通知已全部标为已读');});
  $('affairsDetail').addEventListener('click',function(e){
    var button=e.target.closest('[data-action]'),item=allItems().find(function(i){return i.key===selected;});if(!button||!item||busy||loading||failures[item.type])return;
    var action=button.dataset.action,r=item.data,message=(drafts[item.key]||'').trim();
    if (action==='back') { showOnPhone(false); return; }
    if (action==='quick' && isTeacher() && pendingItem(item)) {
      appendTemplate(item, Number(button.dataset.index));
      return;
    }
    if (action==='next' && isTeacher()) {
      var next = shownItems().find(pendingItem);
      if(next) { say(''); selectInResults(next); }
      return;
    }
    if(action==='related'){openRelated(r);return;}
    if(action==='read'){write('notifications/'+r.id+'/read',{},null,'已标为已读');return;}
    if(!isTeacher())return;
    if((action==='reply'||action==='reject')&&!message){
      $('replyError').textContent=action==='reply'?'请先填写处理说明':'驳回时请填写处理说明';
      $('replyError').hidden=false;
      $('affairsReply').focus();
      return;
    }
    if(action==='reply'){write('reviews/'+r.id+'/reply',{message:message},item.key,'答复已发送，学生将收到站内通知');return;}
    if(action!=='approve'&&action!=='reject')return;
    function submitDecision(){
      write('profile-requests/'+r.id+'/process',{decision:action,reply:message},item.key,action==='approve'?'资料已更正，学生将收到通知':'已驳回并发送处理说明');
    }
    if(action==='approve') return window.GKFeedback.confirmCorrection(fields[r.fieldKey]||'资料',r,submitDecision);
    submitDecision();
  });
  // 按开课隔离输入，仅保留到本页关闭。
  const reviewDrafts = new Map();
  const reviewText = $('affairsReviewMessage');
  function countReview(){
    $('reviewCount').textContent = reviewText.value.length + ' / 1000';
  }
  reviewText.addEventListener('input',function(){
    reviewDrafts.set($('affairsReviewCourse').value,reviewText.value);
    countReview();
  });
  window.addEventListener('beforeunload',function(event){
    if (Array.from(reviewDrafts.values()).some(text=>text.trim()) || $('affairsCorrectionReason').value.trim()) {
      event.preventDefault();
      event.returnValue='';
    }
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
    const chosenCourse = eligible.find(c=>String(c.courseId)===courses.value);
    if (reviewText.dataset.course !== courses.value) {
      reviewText.value = reviewDrafts.get(courses.value) || '';
      reviewText.dataset.course = courses.value;
    }
    countReview();
    var reviewBlocked=loading||busy||!!failures.reviews||!!studentFailures.grades||!eligible.length;
    $('affairsReviewForm').querySelectorAll('input,select,textarea,button').forEach(function(el){el.disabled=reviewBlocked;});
    var reviewPending=sources.reviews.some(function(r){return r.status==='pending'&&String(r.courseId)===courses.value;});
    $('affairsReviewSubmit').disabled=reviewBlocked||reviewPending;$('affairsReviewSubmit').textContent=reviewPending?'该课程已有待处理申请':'提交复核申请';
    $('affairsReviewHint').textContent=studentFailures.grades?'课程读取失败，请刷新重试':!eligible.length?'已有公布成绩后，可在这里提交复核申请。':chosenCourse ? '当前正式成绩 · '+(chosenCourse.score ?? '无数值成绩')+(reviewPending?' · 复核处理中':'') : '';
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
      showApplication('corrections',request?.id,true);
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
    write('reviews',{courseId:id,message:message},null,'申请已提交，请等待任课教师答复',function(){reviewDrafts.delete(String(id));reviewText.value='';countReview();finishCreate('reviews');});
  });
  $('affairsCorrectionForm').addEventListener('submit',function(e){
    e.preventDefault();syncCreate();if(!user||isTeacher()||$('affairsCorrectionSubmit').disabled)return;
    var field=$('affairsCorrectionField').value,value=field==='classId'?$('affairsCorrectionClass').value:field==='gender'?$('affairsCorrectionGender').value:$('affairsCorrectionValue').value.trim(),reason=$('affairsCorrectionReason').value.trim(),teacher=Number($('affairsCorrectionTeacher').value);
    if(!value||!reason||!teacher){say('请填写建议值、受理教师和纠错说明');return;}
    write('profile-requests',{fieldKey:field,value:value,teacherId:teacher,reason:reason},null,'纠错申请已送达指定教师',function(){$('affairsCorrectionValue').value='';$('affairsCorrectionReason').value='';finishCreate('corrections');});
  });
  function initialize(){
    loading=true;$('affairsRefresh').disabled=true;
    return API.get('me').then(function(me) {
      user=me;
      initInbox();
      return load().then(function () {
        var id = params.get('notice');
        if (!id || category !== 'notifications') return openProfileCorrection();
        var item = shownItems().find(row => row.key === 'notifications:' + id);
        if (item) selectInResults(item);
        else say('暂时无法查看该通知，请刷新通知列表。');
      });
    }).catch(function(e) {
      loading=false;
      window.APP.renderNotices(null);
      say(e.message||'身份确认失败，请刷新重试');
      render();
    });
  }
  // 看板快捷入口仅接受已有状态，后续筛选沿用事项页自身行为。
  if (['pending','unread'].includes(params.get('state'))) {
    $('affairsState').value = params.get('state');
    params.delete('state');
  }
  initialize();
})();

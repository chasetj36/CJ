(function () {
  'use strict';
  var API=window.API, esc=window.APP.esc;
  function $(id){return document.getElementById(id);}
  function number(n){return Number(n)||0;}
  function link(c,g,filter){
    return 'workspace.html?course='+c.id+(g?'&group='+g.classId:'')+(filter?'&filter='+filter:'');
  }
  function groupData(courses){
    var groups=[];
    courses.forEach(function(c){(c.sheets||[]).forEach(function(g){groups.push({course:c,group:g});});});
    return groups;
  }
  function render(courses){
    var groups=groupData(courses),total=0,missing=0,draft=0,confirmed=0;
    groups.forEach(function(x){
      var g=x.group, entered=number(g.enteredCount), members=number(g.memberCount);
      total+=members; missing+=members-entered;
      if(g.status==='confirmed')confirmed+=entered;else draft+=entered;
    });
    var segments=[{label:'未录入',value:missing,cls:'missing'},{label:'已录未确认',value:draft,cls:'draft'},{label:'已确认',value:confirmed,cls:'confirmed'}];
    $('entryCount').textContent=(confirmed+draft)+' / '+total;
    $('journeyCount').textContent=total+' 选课人次';
    $('entryJourney').innerHTML='<div class="journey-track" aria-hidden="true">'+segments.map(function(s){
      return '<span class="journey-segment '+s.cls+'" style="width:'+(total?s.value*100/total:0)+'%"></span>';
    }).join('')+'</div><div class="journey-labels">'+segments.map(function(s){
      return '<div><i class="'+s.cls+'"></i><span>'+s.label+'</span><strong>'+s.value+'</strong></div>';
    }).join('')+'</div><p class="insight-note">同一学生选多门课分别计数；按成绩单当前状态统计，解锁更正不代表撤销上次公布。</p>';
    var byClass = {};
    groups.forEach(function (x) {
      var key = String(x.group.classId);
      if (!byClass[key]) byClass[key] = { id: x.group.classId, name: x.group.className, courses: [] };
      byClass[key].courses.push(x);
    });
    var classes = Object.keys(byClass).map(function (key) { return byClass[key]; });
    classes.forEach(function (item) {
      item.done = item.courses.filter(function (x) { return x.group.status === 'confirmed'; });
      item.pending = item.courses.filter(function (x) { return x.group.status !== 'confirmed'; });
    });
    classes.sort(function (a, b) {
      return Number(b.pending.length > 0) - Number(a.pending.length > 0) || a.id - b.id;
    });
    $('groupMapCount').textContent = classes.length + ' 个班级 · ' + groups.length + ' 个课程分组';
    $('groupProgressMap').innerHTML = classes.map(function (item) {
      var ratio = Math.round(item.done.length * 100 / item.courses.length);
      var pending = item.pending.slice().sort(function (a, b) {
        function ready(x) { return x.group.sheetId && number(x.group.memberCount) > 0 && number(x.group.enteredCount) === number(x.group.memberCount); }
        return Number(ready(b)) - Number(ready(a)) || a.course.id - b.course.id;
      });
      return '<article class="class-overview' + (pending.length ? '' : ' is-finished') + '" data-class-id="' + item.id + '">' +
        '<div class="class-overview-heading"><span class="class-overview-icon" aria-hidden="true">' + window.APP.ICON.folder + '</span>' +
        '<div><h3>' + esc(item.name) + '</h3><p>已确认 <strong>' + item.done.length + '</strong> / ' + item.courses.length + ' 门课程</p></div>' +
        '<span class="class-overview-flag">' + (pending.length ? '待办 ' + pending.length : '全部完成') + '</span></div>' +
        '<div class="class-confirmation-track" aria-hidden="true"><span style="width:' + ratio + '%"></span></div>' +
        (pending.length ? '<div class="class-task-list">' + pending.map(function (x) {
          var c = x.course, g = x.group, missing = Math.max(0, number(g.memberCount) - number(g.enteredCount));
          var task = window.APP.sheetLabel(g);
          if (missing && g.sheetId) task += ' · 待补录 ' + missing + ' 项';
          return '<a class="class-task" href="' + link(c, g, missing && g.sheetId ? 'missing' : '') + '">' +
            '<span><strong>' + esc(c.name || c.code) + '</strong><small>' + esc(c.code + ' · ' + AcademicTerm.label(c.termCode)) + '</small></span>' +
            '<span class="class-task-action">' + task + ' <b aria-hidden="true">→</b></span></a>';
        }).join('') + '</div>' :
          '<p class="class-overview-clear"><span aria-hidden="true">✓</span> 本班各门课程已确认，暂无登记待办</p>') +
        (item.done.length ? '<details class="class-completed"><summary>已确认课程（' + item.done.length + '）</summary><ul>' +
          item.done.map(function (x) {
            return '<li><a href="' + link(x.course, x.group) + '">' + esc(x.course.name || x.course.code) +
              '<small>' + esc(x.course.code + ' · ' + AcademicTerm.label(x.course.termCode)) + '</small></a></li>';
          }).join('') + '</ul></details>' : '') + '</article>';
    }).join('') || '<p class="list-hint">课程加入成员后，会按班级归拢登记任务。</p>';
    var suggestions=[];
    courses.filter(function(c){return !number(c.memberCount);}).forEach(function(c){
      suggestions.push({tone:'blue',title:c.name+' 尚未加入成员',why:'先建立登记范围，再开始录入。',href:link(c),action:'加入成员'});
    });
    groups.forEach(function(x){
      var c=x.course,g=x.group,m=number(g.memberCount),e=number(g.enteredCount),f=number(g.failedCount);
      if(g.status!=='confirmed'&&m>0&&m===e) suggestions.push({tone:'green',title:g.className+(g.confirmedAt?' 更正已录齐，待重新确认':' 已录齐，待确认'),why:c.code+' · '+m+' 人已录入，核对后即可公布。',href:link(c,g),action:'核对并确认'});
      else if(!g.sheetId) suggestions.push({tone:'blue',title:g.className+' 尚未建单',why:c.code+' · 已有 '+m+' 名成员，建立成绩单后可录入。',href:link(c,g),action:'建立成绩单'});
      if(f>0) suggestions.push({tone:'amber',title:g.className+' 有 '+f+' 人低于及格线',why:c.code+' · 按已保存成绩计数，包含未确认成绩；建议核对录入与教学情况。',href:link(c,g,'failed'),action:'定位核对'});
    });
    $('attentionList').innerHTML=suggestions.slice(0,3).map(function(s){
      return '<article class="attention-item '+s.tone+'"><strong>'+esc(s.title)+'</strong><p>'+esc(s.why)+'</p><a href="'+s.href+'">'+s.action+' →</a></article>';
    }).join('')||'<div class="insight-calm">当前没有额外核对建议。可继续处理待办，或查看近期操作。</div>';
  }
  function activity(){
    $('activityRefresh').disabled=true;
    return API.get('dashboard/insights').then(function(data){
      var names={stage:'暂存成绩',update:'修正成绩',clear:'清空成绩',confirm:'最终确认',unlock:'解锁改分',setting:'调整录分口径'};
      $('recentActivity').innerHTML=(data.recent||[]).map(function(r){
        return '<li><span class="activity-dot"></span><div><strong>'+esc(names[r.action]||'更新成绩单')+'</strong>'+
          '<p>'+esc(r.code)+' · '+esc(r.className||'课程设置')+'</p><small>'+esc(r.operatorName||'教师')+' · '+esc(r.occurredAt)+'</small></div>'+
          '<a href="workspace.html?course='+r.courseId+(r.classId?'&group='+r.classId:'')+'">查看</a></li>';
      }).join('')||'<li class="list-hint">暂无成绩操作记录，录入和确认后会在这里显示。</li>';
      var count=number(data.pendingReviewCount);
      $('requestCount').textContent=$('taskRequests').textContent=data.pendingCorrectionCount == null
        ? '—' : (count+number(data.pendingCorrectionCount))+' 条';
      $('reviewInboxCount').textContent=count+' 条待处理';
      $('reviewInbox').innerHTML=(data.pendingReviews||[]).map(function(r){
        return '<a class="review-inbox-item" href="affairs.html?tab=reviews&state=pending&course='+r.courseId+'"><strong>'+esc(r.studentName)+'</strong><span>'+esc(r.courseLabel)+'</span><small>'+esc(r.createdAt)+'</small></a>';
      }).join('')||'<p class="insight-note">暂无待处理复核，学生提交申请后会在这里提醒。</p>';
    }).catch(function(){
      $('recentActivity').innerHTML='<li class="list-hint">近期动态读取失败，请点击刷新。</li>';
      $('requestCount').textContent=$('taskRequests').textContent='—';
      $('reviewInboxCount').textContent='读取失败';
      $('reviewInbox').innerHTML='<p class="insight-note">复核待办暂时无法读取。</p>';
    }).then(function(){$('activityRefresh').disabled=false;});
  }
  document.addEventListener('dashboard:data',function(e){render(e.detail.courses||[]);});
  document.addEventListener('DOMContentLoaded',function(){
    $('activityRefresh').addEventListener('click',activity);
    activity();
  });
})();

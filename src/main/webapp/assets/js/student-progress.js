(function(){
 'use strict';
 var host=document.getElementById('resultCard'),esc=window.APP.esc;
 if(!host)return;
 function load(details){
  if(details.dataset.loading==='true')return;
  details.dataset.loading='true';
  var list=details.querySelector('.publication-list');
  list.innerHTML='<p class="insight-note">正在读取正式公布记录…</p>';
  window.API.get('my/publications',{courseId:details.dataset.courseId}).then(function(rows){
   details.dataset.loaded='true';
   list.innerHTML=(rows||[]).map(function(r,index){
    var precision=Math.max(0,Math.min(2,Number(r.decimalPlaces)||0));
    var score=Number(r.score).toFixed(precision);
    return '<article class="publication-item"><div><strong>'+esc(score)+'</strong><span class="chip '+(r.source==='baseline'?'chip-plain':'chip-blue')+'">'+
     (r.source==='baseline'?'启用时留存':index===0?'最近公布':'正式公布')+'</span></div>'+
     '<p>'+esc(r.teacherName)+' · '+esc(r.publishedAt)+'</p>'+
     '<p class="message-text">'+esc(r.note||(index===(rows.length-1)?'首次留存的正式公布结果':'教师确认公布'))+'</p></article>';
   }).join('')||'<p class="insight-note">暂无留存的公布记录。后续正式确认后会在这里记录。</p>';
  }).catch(function(err){
   list.innerHTML='<p class="insight-note">'+esc(err.message)+'</p><button type="button" class="btn btn-ghost btn-sm" data-retry-publications>重试</button>';
  }).then(function(){details.dataset.loading='false';});
 }
 host.addEventListener('toggle',function(e){
  var details=e.target;
  if(details.matches('details.publication-history')&&details.open&&details.dataset.loaded!=='true')load(details);
 },true);
 host.addEventListener('click',function(e){
  var button=e.target.closest('[data-retry-publications]');
  if(button)load(button.closest('details'));
 });
})();
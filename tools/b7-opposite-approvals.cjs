// 仅适用于 B7 独立库的空白测试课程。Node 18+，服务端需启用 performance_schema。
// 从项目根运行 node tools/b7-opposite-approvals.cjs 11 12。口令由 B7_PASSWORD 提供。
const assert = require('node:assert/strict');
const cp = require('node:child_process');
const fs = require('node:fs');
const path = require('node:path');
const args = ['--no-defaults','--host=127.0.0.1','-P33498','-uroot','--raw','--unbuffered','-N','-B','grade_keeper'];
const mysql = process.env.B7_MYSQL || 'mysql';
const base = 'http://127.0.0.1:18498/grade-keeper/api/';
const dir = path.resolve('target/b7qa');
function sql(query) {
  return cp.execFileSync(mysql, [...args,'-e',query], {encoding:'utf8',windowsHide:true}).trim();
}
async function until(test) {
  for(let i=0; i<60; i++){
    if(test()) return;
    await new Promise(done=>setTimeout(done,40));
  }
  throw Error('未观察到预期的数据库锁等待');
}
async function login(loginName) {
  const login = await fetch(base+'session',{method:'POST',headers:{'Content-Type':'application/json'},
    body:JSON.stringify({loginName,password:process.env.B7_PASSWORD})});
  assert(login.ok);
  const cookie = login.headers.get('set-cookie').split(';')[0];
  return async function request(url,data,raw=false) {
    const res=await fetch(base+url,{method:data?'POST':'GET',headers:{cookie,'Content-Type':'application/json'},
      body:JSON.stringify(data),redirect:'error'});
    const body=await res.json();
    if(raw) return res.status;
    assert(body.success,body.message);
    return body.data;
  };
}
async function main() {
  const ids=process.argv.slice(2).map(Number);
  assert(ids.length===2 && new Set(ids).size===2 && ids.every(i=>Number.isSafeInteger(i)&&i>=5));
  assert(process.env.B7_PASSWORD);
  assert.equal(path.resolve(sql('SELECT @@datadir')),path.join(dir,'data'));
  assert.equal(sql('SELECT @@port'),'33498');
  assert(fs.readFileSync(path.join(dir,'.gradekeeper/db.properties'),'utf8').includes('127.0.0.1:33498/grade_keeper'));
  const [teacher,student,one,two,other]=await Promise.all(
    ['zhangwei','2026010101','b7office','b7office','b7other'].map(login));
  assert.equal(sql('SELECT COUNT(*) FROM grade_sheet WHERE course_id IN ('+ids.join(',')+')'),'0');
  const decisions=new Set();
  for (const [index,course] of ids.entries()) {
    const url='courses/'+course, group=async()=> (await teacher(url)).sheets[0];
    assert.equal((await teacher(url)).memberCount,0);
    await teacher(url+'/members',{studentId:101});
    await teacher(url+'/sheets',{classId:1});
    const sheet=(await group()).sheetId, route='sheets/'+sheet;
    const form=async score=>({version:(await group()).version,rows:[{studentId:101,score}]});
    await teacher(route+'/confirm',await form('72.5'));
    await teacher(route+'/unlock',{version:(await group()).version});
    await teacher(route+'/correction-requests',{...await form('88.5'),publicationNote:'核对登记表'});
    const pending='registrar/corrections';
    const id=(await one(pending)).find(x=>x.courseId===course).id;
    const decide=(session,approve)=>session(pending+'/'+id,
      {approve,note:'office-'+approve,studentNote:'student-'+approve},true);
    assert.equal(await decide(other,true),403);
    const before=(await student('notifications')).items[0]?.id || 0;
    // 持有同一行的锁，确认两个 HTTP 请求确实同时进入数据库等待后才释放。
    const lock=cp.spawn(mysql,args,{windowsHide:true});
    let lines='';
    lock.stdout.on('data',data=>lines+=data);
    const waiting=()=>Number(sql(`SELECT COUNT(DISTINCT w.REQUESTING_THREAD_ID)
      FROM performance_schema.data_lock_waits w JOIN performance_schema.data_locks l
      ON l.engine_lock_id=w.requesting_engine_lock_id
      WHERE l.object_schema='grade_keeper' AND l.object_name='grade_sheet'`));
    let a,b;
    try {
      lock.stdin.write("START TRANSACTION; SELECT id FROM grade_sheet WHERE id="+sheet+" FOR UPDATE; SELECT 'locked';\n");
      await until(()=>lines.includes('locked'));
      a=decide(one,index===0);
      await until(()=>waiting()===1);
      b=decide(two,index!==0);
      await until(()=>waiting()===2);
    } finally {lock.stdin.end('COMMIT;\n')}
    const codes=await Promise.all([a,b]);
    assert.deepEqual([...codes].sort(),[200,409]);
    const win=codes[index]===200, status=win?'approved':'rejected';
    decisions.add(status);
    const records=(await one(pending+'?history=true')).filter(x=>x.id===id);
    assert.equal(records.length,1);
    assert.equal(records[0].status,status);
    assert.equal(records[0].reviewNote,'office-'+win);
    assert.equal((await teacher(route+'/correction-requests'))[0].status,status);
    const state=await student('my/progress?courseId='+course);
    assert.equal(state.course.score,win?'88.5':'72.5');
    assert.equal(state.corrections[0].status,status);
    assert.equal(state.corrections[0].studentNote,'student-'+win);
    assert.equal(state.publications.length,win?2:1);
    assert(!JSON.stringify(state).includes('office-'));
    if(!win) assert(!JSON.stringify(state).includes('88.5'));
    const sent=(await student('notifications')).items.filter(x=>x.id>before);
    assert.equal(sent.length,1);
    assert.equal(sent[0].title,win?'成绩更正已公布':'成绩更正申请未获批准');
    console.log({course,id,codes,status,versions:state.publications.length,notices:sent.length});
  }
  assert.equal(decisions.size,2,'本次调度未覆盖两种获胜结果，请换两门空白课程重跑');
}
main().catch(error=>{console.error(error.message);process.exitCode=1});

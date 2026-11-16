package com.chasetj36.gradekeeper.service;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.dao.*;
import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import java.lang.reflect.*;
import java.sql.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named="gk.integration",matches="true")
class CourseMembershipIntegrationTest {
 Connection db,borrowed; Savepoint point;
 CourseService courses; SheetService sheets;
 long teacher,other,course,a,b,empty,s1,s2,s3;
 @BeforeEach void setup()throws Exception {
  db=DBUtil.getConnection();db.setAutoCommit(false);
  String suffix=UUID.randomUUID().toString().substring(0,10);
  teacher=num("SELECT id FROM account WHERE role='teacher' ORDER BY id LIMIT 1");
  other=num("SELECT id FROM account WHERE role='teacher' AND id<>"+teacher+" LIMIT 1");
  a=insert("INSERT INTO clazz(name) VALUES(?)","CM-A-"+suffix);
  b=insert("INSERT INTO clazz(name) VALUES(?)","CM-B-"+suffix);
  empty=insert("INSERT INTO clazz(name) VALUES(?)","CM-E-"+suffix);
  s1=student(suffix+"1",a);s2=student(suffix+"2",a);s3=student(suffix+"3",b);
  course=insert("INSERT INTO course(code,name,teacher_id,max_score,decimal_places,pass_score) VALUES(?,'Membership test',?,100,1,60)","CM-"+suffix,teacher);
  borrowed=(Connection)Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class<?>[]{Connection.class},(p,m,args)->{
   switch(m.getName()){
    case "close":case "commit":return null;
    case "rollback":db.rollback(point);return null;
    case "setAutoCommit":if(Boolean.FALSE.equals(args[0]))point=db.setSavepoint();return null;
    default:try{return m.invoke(db,args);}catch(InvocationTargetException e){throw e.getCause();}
   }
  });
  courses=new CourseService(new CourseDao(),()->borrowed);sheets=new SheetService(new GradeSheetDao(),()->borrowed);
 }
 @AfterEach void cleanup()throws Exception{if(db!=null){db.rollback();db.close();}}
 long student(String suffix,long clazz)throws Exception{
  long id=insert("INSERT INTO account(login_name,password_hash,role,display_name,must_change_pwd) VALUES(?,'test','student','Membership student',0)","cm-"+suffix);
  update("INSERT INTO student(account_id,student_no,class_id) VALUES(?,?,?)",id,"CM"+suffix,clazz);return id;
 }
 CourseMembersForm one(long id){var f=new CourseMembersForm();f.setStudentId(id);return f;}
 CourseMembersForm batch(Long...ids){var f=new CourseMembersForm();f.setClassIds(List.of(ids));return f;}
 long members()throws Exception{return num("SELECT COUNT(*) FROM course_member WHERE course_id="+course);}
 GradeSubmit scores(long sheet,Map<Long,String> values)throws Exception{
  var f=new GradeSubmit();f.setVersion((int)num("SELECT version FROM grade_sheet WHERE id="+sheet));
  var rows=new ArrayList<GradeSubmit.Row>();for(var entry:values.entrySet()){var r=new GradeSubmit.Row();r.setStudentId(entry.getKey());r.setScore(entry.getValue());rows.add(r);}f.setRows(rows);return f;
 }
 void code(String expected,Runnable action){assertEquals(expected,assertThrows(ApiException.class,action::run).getCode());}
 @Test void batchIsIdempotentAndDeduplicatesClasses()throws Exception{
  assertEquals(3,courses.joinMembers(teacher,course,batch(a,b,a)).get("added"));
  assertEquals(0,courses.joinMembers(teacher,course,batch(a,b)).get("added"));assertEquals(3,members());
 }
 @Test void singleJoinSeedsExistingDraftAndRefreshesSummary()throws Exception{
  courses.joinMembers(teacher,course,one(s1));long sheet=sheets.createSheet(teacher,course,a).getSheetId();
  courses.joinMembers(teacher,course,one(s2));
  assertEquals(2,num("SELECT COUNT(*) FROM grade WHERE sheet_id="+sheet));
  assertEquals(2,num("SELECT member_count FROM grade_summary WHERE sheet_id="+sheet));
 }
 @Test void batchJoinSeedsExistingDraftWithoutChangingScores()throws Exception{
  courses.joinMembers(teacher,course,one(s1));long sheet=sheets.createSheet(teacher,course,a).getSheetId();
  sheets.saveDraft(teacher,sheet,scores(sheet,Map.of(s1,"0")));
  courses.joinMembers(teacher,course,batch(a));
  assertEquals(2,num("SELECT COUNT(*) FROM grade WHERE sheet_id="+sheet));
  assertEquals(0,num("SELECT score FROM grade WHERE sheet_id="+sheet+" AND student_id="+s1));
  assertEquals(2,num("SELECT member_count FROM grade_summary WHERE sheet_id="+sheet));
 }
 @Test void removingUnscoredMemberRemovesGradeRowAndUpdatesSummary()throws Exception{
  courses.joinMembers(teacher,course,batch(a));long sheet=sheets.createSheet(teacher,course,a).getSheetId();
  courses.leaveMember(teacher,course,s2);
  assertEquals(1,num("SELECT COUNT(*) FROM grade WHERE sheet_id="+sheet));assertEquals(1,num("SELECT member_count FROM grade_summary WHERE sheet_id="+sheet));assertEquals(1,members());
 }
 @Test void transferKeepsSnapshotAndLastMemberCleanupKeepsStudent()throws Exception{
  courses.joinMembers(teacher,course,one(s1));sheets.createSheet(teacher,course,a);
  update("UPDATE student SET class_id=? WHERE account_id=?",b,s1);
  assertEquals(a,num("SELECT class_snapshot_id FROM course_member WHERE course_id="+course));
  courses.leaveMember(teacher,course,s1);
  assertEquals(0,members());assertEquals(0,num("SELECT COUNT(*) FROM grade_sheet WHERE course_id="+course));assertEquals(b,num("SELECT class_id FROM student WHERE account_id="+s1));
 }
 @Test void lockedClassSkippedWhileOtherClassJoins()throws Exception{
  courses.joinMembers(teacher,course,one(s1));long sheet=sheets.createSheet(teacher,course,a).getSheetId();
  sheets.confirm(teacher,sheet,scores(sheet,Map.of(s1,"0")));
  var result=courses.joinMembers(teacher,course,batch(a,b));assertEquals(1,result.get("added"));assertEquals(2,members());
  code("GROUP_CONFIRMED",()->courses.joinMembers(teacher,course,one(s2)));
  code("GROUP_CONFIRMED",()->courses.leaveMember(teacher,course,s1));
 }
 @Test void zeroScoreBlocksRemovalAndEmptyClassAddsNobody()throws Exception{
  courses.joinMembers(teacher,course,one(s1));long sheet=sheets.createSheet(teacher,course,a).getSheetId();sheets.saveDraft(teacher,sheet,scores(sheet,Map.of(s1,"0")));
  code("HAS_SCORE",()->courses.leaveMember(teacher,course,s1));assertEquals(0,courses.joinMembers(teacher,course,batch(empty)).get("added"));
 }
 @Test void invalidClassRollsBackWholeBatch()throws Exception{
  assertEquals(404,assertThrows(ApiException.class,()->courses.joinMembers(teacher,course,batch(a,99999999L))).getStatus());assertEquals(0,members());
 }
 @Test void ownershipDuplicateAndMixedInputAreRejected()throws Exception{
  assertEquals(403,assertThrows(ApiException.class,()->courses.joinMembers(other,course,one(s1))).getStatus());
  courses.joinMembers(teacher,course,one(s1));code("DUPLICATE_MEMBER",()->courses.joinMembers(teacher,course,one(s1)));
  assertEquals(403,assertThrows(ApiException.class,()->courses.leaveMember(other,course,s1)).getStatus());
  var f=one(s2);f.setClassIds(List.of(a));assertEquals(400,assertThrows(ApiException.class,()->courses.joinMembers(teacher,course,f)).getStatus());assertEquals(1,members());
 }
 @Test void studentSeesOnlyOwnPublishedGradesAndDraftStaysPrivate()throws Exception{
  courses.joinMembers(teacher,course,batch(a,b));long sheet=sheets.createSheet(teacher,course,a).getSheetId();
  var my=new MyDao(()->borrowed);
  sheets.saveDraft(teacher,sheet,scores(sheet,Map.of(s1,"0",s2,"88.5")));
  assertFalse(my.listCourses(s1).get(0).isPublished());
  sheets.confirm(teacher,sheet,scores(sheet,Map.of(s1,"0",s2,"88.5")));
  assertEquals("0.0",my.listCourses(s1).get(0).getScore());assertEquals("88.5",my.listCourses(s2).get(0).getScore());assertFalse(my.listCourses(s3).get(0).isPublished());
  sheets.unlock(teacher,sheet,scores(sheet,Map.of()));sheets.saveDraft(teacher,sheet,scores(sheet,Map.of(s1,"99")));
  assertEquals("0.0",my.listCourses(s1).get(0).getScore());
 }
 @Test void membershipChangeInvalidatesPreviouslyOpenedSheet()throws Exception{
  courses.joinMembers(teacher,course,one(s1));long sheet=sheets.createSheet(teacher,course,a).getSheetId();
  var stale=scores(sheet,Map.of(s1,"80"));courses.joinMembers(teacher,course,one(s2));
  code("VERSION_CONFLICT",()->sheets.saveDraft(teacher,sheet,stale));
  assertEquals(0,num("SELECT COUNT(*) FROM grade WHERE sheet_id="+sheet+" AND score IS NOT NULL"));
 }
 @Test void summaryFailureRollsBackTheMemberInsertion()throws Exception{
  courses.joinMembers(teacher,course,one(s1));long sheet=sheets.createSheet(teacher,course,a).getSheetId();
  var failing=new CourseService(new CourseDao(){@Override public int syncDraftGradeRows(Connection c,long courseId,long classId){throw new IllegalStateException("Simulated summary failure");}},()->borrowed);
  assertThrows(IllegalStateException.class,()->failing.joinMembers(teacher,course,one(s2)));
  assertEquals(1,members());assertEquals(1,num("SELECT COUNT(*) FROM grade WHERE sheet_id="+sheet));
 }
 @Test void publicationTimeIsReturnedAcrossConfirmUnlockAndSave()throws Exception{
  courses.joinMembers(teacher,course,one(s1));var created=sheets.createSheet(teacher,course,a);long sheet=created.getSheetId();
  assertNull(created.getConfirmedAt());
  var confirmed=sheets.confirm(teacher,sheet,scores(sheet,Map.of(s1,"0")));assertNotNull(confirmed.getConfirmedAt());
  var unlocked=sheets.unlock(teacher,sheet,scores(sheet,Map.of()));assertEquals("draft",unlocked.getStatus());assertEquals(confirmed.getConfirmedAt(),unlocked.getConfirmedAt());
  var cleared=sheets.saveDraft(teacher,sheet,scores(sheet,Map.of(s1,"")));assertEquals(0,cleared.getEnteredCount());assertEquals(confirmed.getConfirmedAt(),cleared.getConfirmedAt());
 }
 @Test void newlyCreatedStudentDoesNotRequireFirstLoginPasswordChange()throws Exception{
  long id=new AccountDao().insertStudent(db,"home-"+UUID.randomUUID(),"test-hash","Home test student");
  assertEquals(0,num("SELECT must_change_pwd FROM account WHERE id="+id));
 }
 long insert(String sql,Object...values)throws Exception{try(var p=db.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){for(int i=0;i<values.length;i++)p.setObject(i+1,values[i]);p.executeUpdate();try(var r=p.getGeneratedKeys()){r.next();return r.getLong(1);}}}
 void update(String sql,Object...values)throws Exception{try(var p=db.prepareStatement(sql)){for(int i=0;i<values.length;i++)p.setObject(i+1,values[i]);p.executeUpdate();}}
 long num(String sql)throws Exception{try(var s=db.createStatement();var r=s.executeQuery(sql)){r.next();return r.getLong(1);}}
}

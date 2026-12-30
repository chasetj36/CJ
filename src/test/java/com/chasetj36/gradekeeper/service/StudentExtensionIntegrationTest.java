package com.chasetj36.gradekeeper.service;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.dao.*;
import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import java.lang.reflect.*;
import java.math.BigDecimal;
import java.sql.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named="gk.integration",matches="true")
class StudentExtensionIntegrationTest {
 Connection physical,borrowed;
 Savepoint point;
 StudentExtensionService service;
 SheetService sheets;
 SessionUser student,teacher,otherTeacher,otherStudent;
 long studentId,teacherId,clazz,course,sheet;
 String login,no;
 @BeforeEach void setup()throws Exception{
  physical=DBUtil.getConnection();physical.setAutoCommit(false);
  String suffix=UUID.randomUUID().toString().substring(0,12);
  login="ext-"+suffix;no="S"+suffix;
  studentId=insert("INSERT INTO account(login_name,password_hash,role,display_name,must_change_pwd) VALUES(?,'test-hash','student','Test Student',0)",login);
  teacherId=number("SELECT id FROM account WHERE role='teacher' ORDER BY id LIMIT 1");
  clazz=number("SELECT id FROM clazz ORDER BY id LIMIT 1");
  update("INSERT INTO student(account_id,student_no,class_id) VALUES(?,?,?)",studentId,no,clazz);
  course=insert("INSERT INTO course(code,name,teacher_id) VALUES(?,?,?)","E-"+suffix,"Extension test",teacherId);
  update("INSERT INTO course_member(course_id,student_id,class_snapshot_id) VALUES(?,?,?)",course,studentId,clazz);
  sheet=insert("INSERT INTO grade_sheet(course_id,class_id) VALUES(?,?)",course,clazz);
  update("INSERT INTO grade(sheet_id,student_id,score) VALUES(?,?,80)",sheet,studentId);
  student=new SessionUser(studentId,login,"Test Student",Role.STUDENT,false);
  teacher=new SessionUser(teacherId,"teacher","Teacher",Role.TEACHER,false);
  otherTeacher=new SessionUser(999999,"other","Other",Role.TEACHER,false);
  otherStudent=new SessionUser(999999,"other","Other",Role.STUDENT,false);
  // Each service operation has its own savepoint, while the outer test transaction never commits.
  borrowed=(Connection)Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class<?>[]{Connection.class},(p,m,a)->{
   switch(m.getName()){
    case "close":case "commit":return null;
    case "rollback":physical.rollback(point);return null;
    case "setAutoCommit":if(Boolean.FALSE.equals(a[0]))point=physical.setSavepoint();return null;
    default:try{return m.invoke(physical,a);}catch(InvocationTargetException e){throw e.getCause();}
   }
  });
  service=new StudentExtensionService(()->borrowed);
  sheets=new SheetService(new GradeSheetDao(),()->borrowed);
 }
 @AfterEach void cleanup()throws Exception{if(physical!=null){physical.rollback();physical.close();}}
 StudentExtensionService.Form request(String field,String value){
  var f=new StudentExtensionService.Form();f.fieldKey=field;f.value=value;f.reason="Please verify";f.teacherId=teacherId;return f;
 }
 StudentExtensionService.Form decision(String value,String reply){
  var f=new StudentExtensionService.Form();f.decision=value;f.reply=reply;return f;
 }
 long requestId(){return ((Number)service.requests(student).get(0).get("id")).longValue();}
 GradeSubmit grade(String value)throws Exception{
  var b=new GradeSubmit();b.setVersion((int)number("SELECT version FROM grade_sheet WHERE id="+sheet));
  var r=new GradeSubmit.Row();r.setStudentId(studentId);r.setScore(value);b.setRows(List.of(r));return b;
 }
 @Test void onlyAssignedTeacherCanApproveAndLoginIsPreserved()throws Exception{
  service.submit(student,request("name","Corrected Name"));
  assertTrue(service.requests(otherStudent).isEmpty());
  assertTrue(service.requests(otherTeacher).isEmpty());
  assertEquals(403,assertThrows(ApiException.class,()->service.process(student,requestId(),decision("approve",""))).getStatus());
  assertEquals(404,assertThrows(ApiException.class,()->service.process(otherTeacher,requestId(),decision("approve",""))).getStatus());
  assertEquals("PROFILE_PENDING",assertThrows(ApiException.class,()->service.submit(student,request("name","Another"))).getCode());
  long targetId = requestId();
  var teacherNotices = (List<?>)new CommunicationService(() -> borrowed).notifications(teacher).get("items");
  var teacherNotice = (Map<?, ?>)teacherNotices.get(0);
  assertEquals("profile", teacherNotice.get("targetType"));
  assertEquals(String.valueOf(targetId), teacherNotice.get("targetId"));
  service.process(teacher,targetId,decision("approve","Verified"));
  var notices = (List<?>)new CommunicationService(() -> borrowed).notifications(student).get("items");
  var resultNotice = (Map<?, ?>)notices.get(0);
  assertEquals("profile", resultNotice.get("targetType"));
  assertEquals(String.valueOf(targetId), resultNotice.get("targetId"));
  assertEquals("Corrected Name",string("SELECT display_name FROM account WHERE id="+studentId));
  assertEquals("Corrected Name",new MyDao(()->borrowed).profile(studentId).getName());
  assertEquals(login,string("SELECT login_name FROM account WHERE id="+studentId));
  assertEquals(no,string("SELECT student_no FROM student WHERE account_id="+studentId));
  assertEquals(1,number("SELECT COUNT(*) FROM notification WHERE recipient_id="+studentId));
  assertEquals("PROFILE_PROCESSED",assertThrows(ApiException.class,()->service.process(teacher,requestId(),decision("approve",""))).getCode());
 }
 @Test void approvingClassDoesNotMoveHistoricalCourseGroup()throws Exception{
  String targetName="Temp-"+UUID.randomUUID();
  long target=insert("INSERT INTO clazz(name) VALUES(?)",targetName);
  service.submit(student,request("classId",String.valueOf(target)));
  service.process(teacher,requestId(),decision("approve",""));
  assertEquals(target,number("SELECT class_id FROM student WHERE account_id="+studentId));
  assertEquals(targetName,new MyDao(()->borrowed).profile(studentId).getClassName());
  assertEquals(clazz,number("SELECT class_snapshot_id FROM course_member WHERE course_id="+course));
  assertEquals(80,number("SELECT score FROM grade WHERE sheet_id="+sheet));
 }
 @Test void rejectingRequiresExplanationAndDoesNotChangeProfile()throws Exception{
  service.submit(student,request("name","New Name"));
  assertEquals(400,assertThrows(ApiException.class,()->service.process(teacher,requestId(),decision("reject",""))).getStatus());
  service.process(teacher,requestId(),decision("reject","Please verify your document"));
  assertEquals("rejected",service.requests(student).get(0).get("status"));
  assertEquals("Test Student",string("SELECT display_name FROM account WHERE id="+studentId));
 }
 @Test void staleApplicationCannotOverwriteNewerTeacherCorrection()throws Exception{
  service.submit(student,request("name","Requested Name"));
  update("UPDATE account SET display_name='Newer Name' WHERE id=?",studentId);
  assertEquals("PROFILE_CHANGED",assertThrows(ApiException.class,()->service.process(teacher,requestId(),decision("approve",""))).getCode());
  assertEquals("Newer Name",string("SELECT display_name FROM account WHERE id="+studentId));
  assertEquals("pending",service.requests(student).get(0).get("status"));
 }
 @Test void approvedStudentNumberAppearsInProfileWithoutChangingLogin()throws Exception{
  String revisedNo="C"+no;
  service.submit(student,request("studentNo",revisedNo));
  service.process(teacher,requestId(),decision("approve","Verified"));
  var updated=new MyDao(()->borrowed).profile(studentId);
  assertEquals(revisedNo,updated.getStudentNo());
  assertEquals(login,updated.getLoginName());
  assertEquals("approved",service.requests(student).get(0).get("status"));
 }
 @Test void duplicateStudentNumberDoesNotPartiallyApprove()throws Exception{
  String taken=string("SELECT student_no FROM student WHERE account_id<>"+studentId+" LIMIT 1");
  service.submit(student,request("studentNo",taken));
  assertEquals("STUDENT_NO_TAKEN",assertThrows(ApiException.class,()->service.process(teacher,requestId(),decision("approve",""))).getCode());
  assertEquals(no,string("SELECT student_no FROM student WHERE account_id="+studentId));
  assertEquals("pending",service.requests(student).get(0).get("status"));
 }
 @Test void invalidFieldsAndWrongRolesCannotSubmit(){
  assertEquals(403,assertThrows(ApiException.class,()->service.submit(teacher,request("name","A"))).getStatus());
  assertEquals(403,assertThrows(ApiException.class,()->service.options(teacher)).getStatus());
  assertEquals(400,assertThrows(ApiException.class,()->service.submit(student,request("loginName","A"))).getStatus());
  assertEquals(400,assertThrows(ApiException.class,()->service.submit(student,request("name","Test Student"))).getStatus());
  assertEquals(400,assertThrows(ApiException.class,()->service.submit(student,request("studentNo","contains space"))).getStatus());
 }
 @Test void canonicalClassIdentifierCannotCreateANoopRequest(){
  assertEquals(400,assertThrows(ApiException.class,()->service.submit(student,request("classId","000"+clazz))).getStatus());
 }
 @Test void historyContainsOnlyFormalPublicationsAndRequiresCorrectionNote()throws Exception{
  assertTrue(service.publications(student,course).isEmpty());
  sheets.confirm(teacherId,sheet,grade("80"));
  assertEquals(1,service.publications(student,course).size());
  GradeSubmit unlock=new GradeSubmit();unlock.setVersion((int)number("SELECT version FROM grade_sheet WHERE id="+sheet));
  sheets.unlock(teacherId,sheet,unlock);
  sheets.saveDraft(teacherId,sheet,grade("90"));
  assertEquals(new BigDecimal("80.00"),service.publications(student,course).get(0).score());
  assertEquals(400,assertThrows(ApiException.class,()->sheets.confirm(teacherId,sheet,grade("90"))).getStatus());
  assertEquals("draft",string("SELECT status FROM grade_sheet WHERE id="+sheet));
  assertEquals(80,number("SELECT published_score FROM grade WHERE sheet_id="+sheet));
  GradeSubmit confirmed=grade("90");confirmed.setPublicationNote("Question 2 marking correction");
  sheets.confirm(teacherId,sheet,confirmed);
  var history=service.publications(student,course);
  assertEquals(2,history.size());assertEquals(new BigDecimal("90.00"),history.get(0).score());
  assertEquals("Question 2 marking correction",history.get(0).note());
  assertEquals(new BigDecimal("80.00"),history.get(1).score());
  assertNull(history.get(0).components());
  assertNull(history.get(1).components());
 }
 @Test void otherStudentsAndTeachersCannotReadStudentHistory()throws Exception{
  sheets.confirm(teacherId,sheet,grade("80"));
  assertEquals(403,assertThrows(ApiException.class,()->service.publications(otherStudent,course)).getStatus());
  assertEquals(403,assertThrows(ApiException.class,()->service.publications(teacher,course)).getStatus());
  var registrar = new SessionUser(studentId, login, "Registrar", Role.REGISTRAR, false);
  assertEquals(403, assertThrows(ApiException.class, () -> service.publications(registrar, course)).getStatus());
  update("DELETE FROM course_member WHERE course_id=?",course);
  assertEquals(403,assertThrows(ApiException.class,()->service.publications(student,course)).getStatus());
 }
 @Test void zeroIsPublishedAndOverlongNoteRollsBack()throws Exception{
  GradeSubmit bad=grade("0");bad.setPublicationNote("x".repeat(501));
  assertEquals(400,assertThrows(ApiException.class,()->sheets.confirm(teacherId,sheet,bad)).getStatus());
  assertTrue(service.publications(student,course).isEmpty());
  assertEquals("draft",string("SELECT status FROM grade_sheet WHERE id="+sheet));
  sheets.confirm(teacherId,sheet,grade("0"));
  assertEquals(new BigDecimal("0.00"),service.publications(student,course).get(0).score());
 }
 @Test void frozenDisplayPrecisionSurvivesCourseSettingChange()throws Exception{
  sheets.confirm(teacherId,sheet,grade("59.9"));
  update("UPDATE course SET decimal_places=0 WHERE id=?",course);
  assertEquals(1,service.publications(student,course).get(0).decimalPlaces());
  assertEquals("59.9",new MyDao(()->borrowed).listCourses(studentId).get(0).getScore());
 }
 @Test void courseCardsReceiveLatestReviewState()throws Exception{
  sheets.confirm(teacherId,sheet,grade("80"));
  var comm=new CommunicationService(()->borrowed);
  var f=new CommunicationService.Form();f.courseId=course;f.message="Review";
  comm.submit(student,f);
  assertEquals("pending",new MyDao(()->borrowed).listCourses(studentId).get(0).getReviewStatus());
  long id=number("SELECT MAX(id) FROM grade_review WHERE student_id="+studentId);
  comm.reply(teacher,id,f);
  assertEquals("replied",new MyDao(()->borrowed).listCourses(studentId).get(0).getReviewStatus());
 }
 @Test void snapshotFailureRollsBackStatePublicationAndNotifications()throws Exception{
  var broken=new GradeSheetDao(){
   @Override public void recordPublication(Connection c,long id,String note){super.recordPublication(c,id,note);throw new IllegalStateException("Injected snapshot failure");}
  };
  var isolated=new SheetService(broken,()->borrowed);
  assertThrows(IllegalStateException.class,()->isolated.confirm(teacherId,sheet,grade("80")));
  assertTrue(service.publications(student,course).isEmpty());
  assertEquals("draft",string("SELECT status FROM grade_sheet WHERE id="+sheet));
  assertNull(nullable("SELECT published_score FROM grade WHERE sheet_id="+sheet));
  assertEquals(0,number("SELECT COUNT(*) FROM notification WHERE recipient_id="+studentId));
 }
 ContactProfileService.Form contact(String phone,String email,int version){var f=new ContactProfileService.Form();f.phone=phone;f.email=email;f.version=version;return f;}
 ContactProfileService contacts(){return new ContactProfileService(()->borrowed);}
 long contactNotices()throws Exception{return number("SELECT COUNT(*) FROM notification WHERE destination='student:"+studentId+"'");}
 @Test void contactChangesNotifyDistinctCurrentTeachersAndDetailsMatch()throws Exception{
  long second=number("SELECT id FROM account WHERE role='teacher' AND id<>"+teacherId+" ORDER BY id LIMIT 1");
  for(long owner:new long[]{teacherId,second}){long id=insert("INSERT INTO course(code,name,teacher_id) VALUES(?,?,?)","CONTACT-"+UUID.randomUUID().toString().substring(0,8),"Contact test",owner);update("INSERT INTO course_member(course_id,student_id,class_snapshot_id) VALUES(?,?,?)",id,studentId,clazz);}
  var result=contacts().update(student,contact("13800138000","test@example.com",0));
  assertEquals(true,result.get("changed"));assertEquals(2,result.get("notifiedTeachers"));assertEquals(2,contactNotices());
  assertEquals(1,number("SELECT COUNT(*) FROM notification WHERE destination='student:"+studentId+"' AND recipient_id="+teacherId));
  assertEquals(1,number("SELECT COUNT(*) FROM notification WHERE destination='student:"+studentId+"' AND recipient_id="+second));
  String notice=string("SELECT message FROM notification WHERE destination='student:"+studentId+"' LIMIT 1");assertTrue(notice.contains("联系电话、电子邮箱"));assertFalse(notice.contains("13800138000"));
  var own=new MyDao(()->borrowed).profile(studentId);var teacherView=new StudentDao().findBriefById(borrowed,studentId);
  assertEquals("13800138000",own.getPhone());assertEquals(own.getEmail(),teacherView.getEmail());assertEquals(1,own.getContactVersion());assertNotNull(own.getContactUpdatedAt());
  assertEquals(login,own.getLoginName());assertEquals(80,number("SELECT score FROM grade WHERE sheet_id="+sheet));
 }
 @Test void unchangedContactsDoNotWriteTimestampOrSendNotifications()throws Exception{
  var result=contacts().update(student,contact("  ","",0));assertEquals(false,result.get("changed"));assertEquals(0,contactNotices());
  assertEquals(0,number("SELECT contact_version FROM student WHERE account_id="+studentId));assertNull(nullable("SELECT contact_updated_at FROM student WHERE account_id="+studentId));
  contacts().update(student,contact("13800138000","test@example.com",0));
  result=contacts().update(student,contact(" 13800138000 "," test@example.com ",1));assertEquals(false,result.get("changed"));assertEquals(1,contactNotices());
 }
 @Test void clearingContactsPersistsAndNotifies()throws Exception{
  contacts().update(student,contact("+86 13800138000","test@example.com",0));
  contacts().update(student,contact("","",1));assertEquals("",string("SELECT phone FROM student WHERE account_id="+studentId));assertEquals("",string("SELECT email FROM student WHERE account_id="+studentId));assertEquals(2,contactNotices());
 }
 @Test void invalidContactsAndMissingVersionDoNotWrite()throws Exception{
  for(var f:List.of(contact("abc","",0),contact("123","",0),contact("13800138000","bad email",0),contact("13800138000","test@localhost",0))){assertEquals(400,assertThrows(ApiException.class,()->contacts().update(student,f)).getStatus());}
  var missing=contact("","",0);missing.version=null;assertEquals(400,assertThrows(ApiException.class,()->contacts().update(student,missing)).getStatus());
  assertEquals(0,contactNotices());assertEquals("",string("SELECT phone FROM student WHERE account_id="+studentId));
 }
 @Test void staleContactVersionCannotOverwriteNewValue()throws Exception{
  contacts().update(student,contact("13800138000","test@example.com",0));
  assertEquals("CONTACT_CHANGED",assertThrows(ApiException.class,()->contacts().update(student,contact("13900139000","other@example.com",0))).getCode());
  assertEquals("13800138000",string("SELECT phone FROM student WHERE account_id="+studentId));assertEquals(1,contactNotices());
 }
 @Test void failureOfSecondNotificationRollsBackContactAndFirstNotice()throws Exception{
  long second=number("SELECT id FROM account WHERE role='teacher' AND id<>"+teacherId+" ORDER BY id LIMIT 1");long id=insert("INSERT INTO course(code,name,teacher_id) VALUES(?,?,?)","FAIL-"+UUID.randomUUID().toString().substring(0,8),"Fail test",second);update("INSERT INTO course_member(course_id,student_id,class_snapshot_id) VALUES(?,?,?)",id,studentId,clazz);
  int[] attempts={0};Connection broken=(Connection)Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class<?>[]{Connection.class},(proxy,method,args)->{
   if(method.getName().equals("prepareStatement")&&args[0].toString().startsWith("INSERT INTO notification")&&++attempts[0]==2)throw new SQLException("Injected second notification failure");
   try{return method.invoke(borrowed,args);}catch(InvocationTargetException e){throw e.getCause();}
  });
  assertThrows(IllegalStateException.class,()->new ContactProfileService(()->broken).update(student,contact("13800138000","test@example.com",0)));
  assertEquals(0,contactNotices());assertEquals("",string("SELECT phone FROM student WHERE account_id="+studentId));assertEquals(0,number("SELECT contact_version FROM student WHERE account_id="+studentId));
 }
 @Test void onlyStudentOwnerCanUpdateContacts(){
  assertEquals(403,assertThrows(ApiException.class,()->contacts().update(teacher,contact("13800138000","test@example.com",0))).getStatus());
  assertEquals(404,assertThrows(ApiException.class,()->contacts().update(otherStudent,contact("13800138000","test@example.com",0))).getStatus());
 }
 @Test void contactsWithoutCourseSaveWithoutNotifyingUnrelatedTeachers()throws Exception{
  update("DELETE FROM course_member WHERE student_id=?",studentId);var result=contacts().update(student,contact("13800138000","test@example.com",0));
  assertEquals(true,result.get("changed"));assertEquals(0,result.get("notifiedTeachers"));assertEquals(0,contactNotices());
 }
 @Test void teacherCanApproveGenderCorrectionWithoutChangingContacts()throws Exception{
  contacts().update(student,contact("13800138000","test@example.com",0));service.submit(student,request("gender","女"));
  var item=service.requests(student).get(0);assertEquals("未填写",item.get("beforeLabel"));assertEquals("女",item.get("requestedLabel"));
  service.process(teacher,requestId(),decision("approve","Verified gender"));assertEquals("女",string("SELECT gender FROM student WHERE account_id="+studentId));assertEquals("13800138000",string("SELECT phone FROM student WHERE account_id="+studentId));assertEquals(1,number("SELECT contact_version FROM student WHERE account_id="+studentId));
  assertEquals("女",new MyDao(()->borrowed).profile(studentId).getGender());
 }
 @Test void genderCorrectionRejectsInvalidNoopAndStaleRequests()throws Exception{
  assertEquals(400,assertThrows(ApiException.class,()->service.submit(student,request("gender","invalid"))).getStatus());assertEquals(400,assertThrows(ApiException.class,()->service.submit(student,request("gender","未填写"))).getStatus());
  service.submit(student,request("gender","男"));update("UPDATE student SET gender='女' WHERE account_id=?",studentId);
  assertEquals("PROFILE_CHANGED",assertThrows(ApiException.class,()->service.process(teacher,requestId(),decision("approve",""))).getCode());assertEquals("女",string("SELECT gender FROM student WHERE account_id="+studentId));
 }
 Object nullable(String sql)throws Exception{try(Statement s=physical.createStatement();ResultSet r=s.executeQuery(sql)){r.next();return r.getObject(1);}}
 long number(String sql)throws Exception{return ((Number)nullable(sql)).longValue();}
 String string(String sql)throws Exception{return String.valueOf(nullable(sql));}
 void update(String sql,Object...args)throws Exception{try(PreparedStatement p=physical.prepareStatement(sql)){for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);p.executeUpdate();}}
 long insert(String sql,Object...args)throws Exception{try(PreparedStatement p=physical.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);p.executeUpdate();try(ResultSet r=p.getGeneratedKeys()){r.next();return r.getLong(1);}}}
}

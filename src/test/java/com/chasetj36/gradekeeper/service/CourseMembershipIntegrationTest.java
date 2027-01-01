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
 @Test void officialVersionsKeepTheirScoresAndComponentsDuringCorrection() throws Exception {
  courses.joinMembers(teacher,course,one(s1));
  long sheet = sheets.createSheet(teacher,course,a).getSheetId();
  assertTrue(sheets.publications(teacher,sheet,null,null).versions().isEmpty());
  var form = scores(sheet,Map.of(s1,"80"));
  form.getRows().get(0).setComponents(parts("50","100",40));
  var first = sheets.confirm(teacher,sheet,form);
  sheets.unlock(teacher,sheet,scores(sheet,Map.of()));
  var corrected = scores(sheet,Map.of(s1,"0"));
  corrected.getRows().get(0).setComponents(parts("0",null,100));
  sheets.saveDraft(teacher,sheet,corrected);
  var draftHistory = sheets.publications(teacher,sheet,null,null);
  assertEquals(first.getVersion(),draftHistory.snapshot().version());
  assertEquals("80.0",draftHistory.snapshot().rows().get(0).score());
  assertEquals(parts("50.00","100.00",40),draftHistory.snapshot().rows().get(0).components());

  var confirm = scores(sheet,Map.of());
  confirm.setPublicationNote("核对后更正");
  sheets.confirm(teacher,sheet,confirm);
  var latest = sheets.publications(teacher,sheet,null,null);
  assertEquals(2,latest.versions().size());
  assertEquals("0.0",latest.snapshot().rows().get(0).score());
  assertEquals(parts("0.00",null,100),latest.snapshot().rows().get(0).components());
  assertEquals("核对后更正",latest.snapshot().note());
  assertEquals("80.0",sheets.publications(teacher,sheet,null,(long)first.getVersion()).snapshot().rows().get(0).score());
  assertEquals(403,assertThrows(ApiException.class,()->sheets.publications(other,sheet,null,null)).getStatus());
  assertEquals(404,assertThrows(ApiException.class,()->sheets.publications(teacher,sheet,null,999L)).getStatus());
 }

 @Test void examRecordsPreserveAttemptsAndExposeOnlyRegistrarDecisions() throws Exception {
  long registrar = insert("INSERT INTO account(login_name,password_hash,role,display_name,must_change_pwd) VALUES(?,'test','registrar','教务测试',0)", "exam-reg-"+course);
  update("UPDATE course SET registrar_id=? WHERE id=?",registrar,course);
  courses.joinMembers(teacher,course,one(s1)); courses.joinMembers(teacher,course,one(s2));
  long sheet = sheets.createSheet(teacher,course,a).getSheetId();
  var exams = new ExamAssessmentService(()->borrowed);
  var grade = new java.math.BigDecimal("75");
  var initial = scores(sheet,Map.of(s1,grade.toPlainString()));
  var absent = new ExamAssessmentService.Entry(s2,"absent",null,"缺考登记");
  assertEquals(403,assertThrows(ApiException.class,()->exams.record(other,sheet,absent)).getStatus());
  exams.record(teacher,sheet,absent);
  assertFalse(ownCourse(s2).isPublished());
  code("INCOMPLETE_SHEET",()->sheets.confirm(teacher,sheet,initial));
  var old = exams.records(registrar,sheet,true).stream().filter(row->row.studentId()==s2).findFirst().orElseThrow().attempts().get(0);
  var absence = new ExamAssessmentService.Decision(old.id(),null,null,"审批");
  assertEquals(403,assertThrows(ApiException.class,()->exams.publish(other,sheet,absence)).getStatus());
  exams.publish(registrar,sheet,absence);
  assertEquals(1, num("SELECT COUNT(*) FROM notification WHERE recipient_id=" + s2
      + " AND destination='grades:" + course + "'"));
  assertTrue(ownCourse(s2).isPublished());
  assertNull(ownCourse(s2).getScore());
  assertEquals("absent",ownCourse(s2).getExamSource());
  sheets.confirm(teacher,sheet,initial);
  assertEquals("75.0",ownCourse(s1).getScore());

  exams.record(teacher,sheet,new ExamAssessmentService.Entry(s1,"makeup",java.math.BigDecimal.ZERO,"补考"));
  exams.record(teacher,sheet,new ExamAssessmentService.Entry(s1,"retake",new java.math.BigDecimal("90"),"重修"));
  assertEquals("75.0",ownCourse(s1).getScore());
  var student = exams.records(registrar,sheet,true).stream().filter(row->row.studentId()==s1).findFirst().orElseThrow();
  exams.publish(registrar,sheet,new ExamAssessmentService.Decision(student.attempts().get(1).id(),null,java.math.BigDecimal.ZERO,"核定补考分"));
  assertEquals("0.0",ownCourse(s1).getScore());
  assertEquals("makeup",ownCourse(s1).getExamSource());
  assertEquals(1,ownCourse(s1).getClassRank().participants());
  var current = exams.records(registrar,sheet,true).stream().filter(row->row.studentId()==s1).findFirst().orElseThrow();
  var retake = new ExamAssessmentService.Decision(student.attempts().get(0).id(),current.decisions().get(0).id(),
      new java.math.BigDecimal("86.5"),"核定重修分");
  exams.publish(registrar,sheet,retake);
  code("EXAM_RESULT_CHANGED",()->exams.publish(registrar,sheet,retake));
  assertEquals("86.5",ownCourse(s1).getScore());
  assertEquals("retake",ownCourse(s1).getExamSource());
  var history = exams.records(teacher,sheet,false).stream().filter(row->row.studentId()==s1).findFirst().orElseThrow();
  assertEquals(2,history.attempts().size());
  assertEquals(new java.math.BigDecimal("90.00"),history.attempts().get(0).score());
  assertEquals(2,history.decisions().size());
  assertEquals(new java.math.BigDecimal("75.00"),history.original());
 }

 private long reviewer;
 private long pendingChange() throws Exception {
  reviewer=insert("INSERT INTO account(login_name,password_hash,role,display_name,must_change_pwd) VALUES(?,'test','registrar','教务',0)", "b7-"+course);
  update("UPDATE course SET registrar_id=? WHERE id=?",reviewer,course);
  courses.joinMembers(teacher,course,batch(a));
  long sheet=sheets.createSheet(teacher,course,a).getSheetId();
  sheets.confirm(teacher,sheet,scores(sheet,Map.of(s1,"72.5",s2,"68")));
  sheets.unlock(teacher,sheet,scores(sheet,Map.of()));
  var request=scores(sheet,Map.of(s1,"88.5",s2,"68"));
  request.setPublicationNote("private-request");
  return sheets.requestCorrection(teacher,sheet,request);
 }
 String progressOf(long student){
  return com.chasetj36.gradekeeper.common.JsonUtil.toJson(new StudentExtensionService(()->borrowed)
    .progress(new SessionUser(student,"student","测试",Role.STUDENT,false),course));
 }
 @Test void rejectionNeedsBothNotesAndNotifiesOnlyAffectedStudent() throws Exception {
  long id=pendingChange();
  for(String text:new String[]{null,"   ","　","长".repeat(501)}){
   assertEquals(400,assertThrows(ApiException.class,()->sheets.resolveCorrection(reviewer,id,
    new GradeCorrectionDao.Decision(false,"private",text))).getStatus());
  }
  assertEquals(400,assertThrows(ApiException.class,()->sheets.resolveCorrection(reviewer,id,
   new GradeCorrectionDao.Decision(false," ","说明"))).getStatus());
  assertFalse(progressOf(s1).contains("88.5"));
  sheets.resolveCorrection(reviewer,id,new GradeCorrectionDao.Decision(false,"private","公开说明"));
  String json=progressOf(s1);
  assertTrue(json.contains("公开说明"));
  assertFalse(json.contains("private")||json.contains("88.5"));
  assertFalse(progressOf(s2).contains("公开说明"));
  assertEquals(1,num("SELECT COUNT(*) FROM notification WHERE title='成绩更正申请未获批准' AND recipient_id="+s1));
  assertEquals(0,num("SELECT COUNT(*) FROM notification WHERE title='成绩更正申请未获批准' AND recipient_id="+s2));
  assertEquals(2,num("SELECT COUNT(*) FROM grade_publication WHERE course_id="+course));
  update("UPDATE grade_correction SET student_note=NULL WHERE id=?",id);
  assertTrue(progressOf(s1).contains("rejected"));
  assertFalse(progressOf(s1).contains("private"));
 }
 @Test void approvalNotesDoNotLeakToUnchangedStudents() throws Exception {
  long id=pendingChange();
  sheets.resolveCorrection(reviewer,id,new GradeCorrectionDao.Decision(true,"private","已核算"));
  String json=progressOf(s1);
  assertTrue(json.contains("已核算")&&json.contains("88.5"));
  assertFalse(json.contains("private"));
  assertFalse(progressOf(s2).contains("已核算"));
  assertEquals(0,num("SELECT COUNT(*) FROM grade_publication WHERE course_id="+course+" AND note LIKE '%private%'"));
  assertThrows(ApiException.class,()->progressOf(s3));
  assertThrows(ApiException.class,()->new StudentExtensionService(()->borrowed)
    .progress(new SessionUser(teacher,"teacher","教师",Role.TEACHER,false),course));
 }
 @Test void failedPublicationRollsBackDecisionAndNotice() throws Exception {
  long id=pendingChange();
  update("UPDATE grade_sheet SET version=version+1 WHERE course_id=?",course);
  assertThrows(ApiException.class,()->sheets.resolveCorrection(reviewer,id,new GradeCorrectionDao.Decision(true,"private","说明")));
  assertEquals(1,num("SELECT COUNT(*) FROM grade_correction WHERE status='pending' AND student_note IS NULL AND id="+id));
  assertEquals(0,num("SELECT COUNT(*) FROM notification WHERE title='成绩更正已公布' AND recipient_id="+s1));
  assertEquals(2,num("SELECT COUNT(*) FROM grade_publication WHERE course_id="+course));
 }
 @Test void registrarControlsDeadlineCorrectionAndArchiveInItsCourseScope() throws Exception {
  long registrar = insert("INSERT INTO account(login_name,password_hash,role,display_name,must_change_pwd) VALUES(?,'test','registrar','教务测试',0)", "reg-"+course);
  long outside = insert("INSERT INTO account(login_name,password_hash,role,display_name,must_change_pwd) VALUES(?,'test','registrar','范围外教务',0)", "reg-out-"+course);
  update("UPDATE course SET registrar_id=? WHERE id=?",registrar,course);
  var office = new RegistrarService(()->borrowed);
  assertEquals(List.of(course), office.listCourses(registrar).stream().map(RegistrarService.CourseProgress::courseId).toList());
  assertTrue(office.listCourses(outside).isEmpty());
  String prior = "2020-01-01 08:00:00";
  assertEquals(403,assertThrows(ApiException.class,()->office.setDeadline(outside,course,new RegistrarService.DeadlineChange(null,prior))).getStatus());
  office.setDeadline(registrar,course,new RegistrarService.DeadlineChange(null,prior));
  courses.joinMembers(teacher,course,one(s1));
  long sheet = sheets.createSheet(teacher,course,a).getSheetId();
  var first = scores(sheet,Map.of(s1,"75"));
  code("ENTRY_DEADLINE_PASSED",()->sheets.saveDraft(teacher,sheet,first));
  code("ENTRY_DEADLINE_PASSED",()->sheets.confirm(teacher,sheet,first));
  code("DEADLINE_CONFLICT",()->office.setDeadline(registrar,course,new RegistrarService.DeadlineChange(null,"2040-01-01 08:00:00")));
  office.setDeadline(registrar,course,new RegistrarService.DeadlineChange(prior,null));
  code("ARCHIVE_NOT_READY",()->office.setArchive(registrar,course,new RegistrarService.ArchiveChange(true,null)));
  sheets.confirm(teacher,sheet,first);
  sheets.unlock(teacher,sheet,scores(sheet,Map.of()));
  var amendment = scores(sheet,Map.of(s1,"88"));
  amendment.setPublicationNote("核对实验加分");
  code("CORRECTION_REVIEW_REQUIRED",()->sheets.confirm(teacher,sheet,amendment));
  var preview = sheets.correctionPreview(teacher,sheet,amendment);
  assertEquals("75.00",preview.get(0).before());
  assertEquals("88.00",preview.get(0).after());
  long firstRequest = sheets.requestCorrection(teacher,sheet,amendment);
  String correctionNotices = "SELECT COUNT(*) FROM notification WHERE recipient_id="+s1+" AND title='成绩更正已公布'";
  assertEquals(0,num(correctionNotices));
  assertEquals("75.0",ownCourse(s1).getScore());
  code("CORRECTION_PENDING",()->sheets.saveDraft(teacher,sheet,amendment));
  assertEquals(1,sheets.pendingCorrections(registrar,false).size());
  assertTrue(sheets.pendingCorrections(outside,false).isEmpty());
  assertEquals(403,assertThrows(ApiException.class,()->sheets.resolveCorrection(outside,firstRequest,new GradeCorrectionDao.Decision(true,null))).getStatus());
  sheets.resolveCorrection(registrar,firstRequest,new GradeCorrectionDao.Decision(false,"请再复查","依据不足"));
  assertEquals(0,num(correctionNotices));
  assertEquals("75.0",ownCourse(s1).getScore());
  long secondRequest = sheets.requestCorrection(teacher,sheet,amendment);
  sheets.resolveCorrection(registrar,secondRequest,new GradeCorrectionDao.Decision(true,null));
  assertEquals("88.0",ownCourse(s1).getScore());
  long publication = num("SELECT id FROM grade_publication WHERE sheet_id="+sheet+" AND student_id="+s1+" AND score=88");
  assertEquals(1,num(correctionNotices+" AND destination='publication:"+publication+"'"));
  assertEquals(List.of("approved","rejected"),sheets.teacherCorrections(teacher,sheet).stream().map(GradeCorrectionDao.Review::status).toList());
  code("CORRECTION_RESOLVED",()->sheets.resolveCorrection(registrar,secondRequest,new GradeCorrectionDao.Decision(true,null)));
  office.setArchive(registrar,course,new RegistrarService.ArchiveChange(true,null));
  assertNotNull(office.listCourses(registrar).get(0).archivedAt());
  var archivedVersion = scores(sheet,Map.of());
  code("COURSE_ARCHIVED",()->sheets.unlock(teacher,sheet,archivedVersion));
  office.setArchive(registrar,course,new RegistrarService.ArchiveChange(true,null));
  assertEquals(400,assertThrows(ApiException.class,()->office.setArchive(registrar,course,new RegistrarService.ArchiveChange(false,"  "))).getStatus());
  office.setArchive(registrar,course,new RegistrarService.ArchiveChange(false,"复查"));
  var events = office.archiveEvents(registrar);
  assertEquals(List.of(false,true),events.stream().map(RegistrarService.ArchiveEvent::archived).toList());
  assertEquals("复查",events.get(0).reason());
  assertEquals("教务测试",events.get(0).operator());
  assertTrue(office.archiveEvents(teacher).isEmpty());
  sheets.unlock(teacher,sheet,scores(sheet,Map.of()));
  assertEquals("88.0",ownCourse(s1).getScore());
 }

 @Test void customSchemesRespectOwnershipAndFreezeEachPublishedVersion() throws Exception {
  var first = List.of(new GradeComponents.Weight("平时",20),new GradeComponents.Weight("实验",30),new GradeComponents.Weight("期末",50));
  var later = List.of(new GradeComponents.Weight("平时",30),new GradeComponents.Weight("实训",40),
      new GradeComponents.Weight("期末",20),new GradeComponents.Weight("展示",10));
  var incorrect = List.of(first.get(0),first.get(1));
  assertEquals(400,assertThrows(ApiException.class,()->courses.setComponentScheme(teacher,course,new GradeComponents.SchemeChange(null,incorrect))).getStatus());
  assertEquals(403,assertThrows(ApiException.class,()->courses.setComponentScheme(other,course,new GradeComponents.SchemeChange(null,first))).getStatus());
  assertEquals(first,courses.setComponentScheme(teacher,course,new GradeComponents.SchemeChange(null,first)));
  assertEquals(first,new CourseDao().findById(borrowed,course).getComponentScheme());
  code("SCHEME_CONFLICT",()->courses.setComponentScheme(teacher,course,new GradeComponents.SchemeChange(null,later)));
  courses.joinMembers(teacher,course,one(s1));
  long sheet = sheets.createSheet(teacher,course,a).getSheetId();
  var entered = new GradeComponents(null,null,null,List.of(
      new GradeComponents.Part("平时",20,new java.math.BigDecimal("80.00")),
      new GradeComponents.Part("实验",30,new java.math.BigDecimal("90.00")),
      new GradeComponents.Part("期末",50,new java.math.BigDecimal("70.00"))));
  var draft = scores(sheet,Map.of(s1,"99"));
  draft.getRows().get(0).setComponents(entered);
  code("INVALID_SCORES",()->sheets.saveDraft(teacher,sheet,draft));
  draft.getRows().get(0).setScore("78");
  sheets.saveDraft(teacher,sheet,draft);
  assertNull(ownCourse(s1).getComponents());
  var original = sheets.confirm(teacher,sheet,scores(sheet,Map.of()));
  assertEquals("78.0",ownCourse(s1).getScore());
  assertEquals(entered,ownCourse(s1).getComponents());
  assertEquals(later,courses.setComponentScheme(teacher,course,new GradeComponents.SchemeChange(first,later)));
  sheets.unlock(teacher,sheet,scores(sheet,Map.of()));
  var stale = scores(sheet,Map.of(s1,"78"));
  stale.getRows().get(0).setComponents(entered);
  code("INVALID_SCORES",()->sheets.saveDraft(teacher,sheet,stale));
  var redo = scores(sheet,Map.of(s1,"74"));
  var updated = new GradeComponents(null,null,null,List.of(
      new GradeComponents.Part("平时",30,new java.math.BigDecimal("80.00")),
      new GradeComponents.Part("实训",40,new java.math.BigDecimal("90.00")),
      new GradeComponents.Part("期末",20,new java.math.BigDecimal("70.00")),
      new GradeComponents.Part("展示",10,new java.math.BigDecimal("0.00"))));
  redo.getRows().get(0).setComponents(updated);
  sheets.saveDraft(teacher,sheet,redo);
  assertEquals(entered,ownCourse(s1).getComponents());
  var draftHistory = ownPublications(s1);
  assertEquals(1, draftHistory.size());
  assertEquals(entered, draftHistory.get(0).components());
  var publish = scores(sheet,Map.of());
  publish.setPublicationNote("按新方案复核");
  sheets.confirm(teacher,sheet,publish);
  assertEquals("74.0",ownCourse(s1).getScore());
  assertEquals(updated,ownCourse(s1).getComponents());
  assertEquals(entered,sheets.publications(teacher,sheet,null,(long)original.getVersion()).snapshot().rows().get(0).components());
  assertNull(courses.setComponentScheme(teacher,course,new GradeComponents.SchemeChange(later,List.of())));
  assertEquals(updated,ownCourse(s1).getComponents());
  var history = ownPublications(s1);
  assertEquals(2, history.size());
  assertEquals(updated, history.get(0).components());
  assertEquals(entered, history.get(1).components());
  assertEquals(74, history.get(0).score().intValueExact());
  assertEquals(78, history.get(1).score().intValueExact());
 }

 @Test void studentComponentsFollowOnlyTheirLatestOfficialPublication() throws Exception {
  courses.joinMembers(teacher, course, batch(a,b));
  long sheet = sheets.createSheet(teacher, course, a).getSheetId();
  var initial = scores(sheet, Map.of(s1, "80", s2, "0"));
  initial.getRows().stream().filter(row -> row.getStudentId() == s1).findFirst().orElseThrow()
      .setComponents(parts("50", "100", 40));
  sheets.saveDraft(teacher, sheet, initial);
  assertFalse(ownCourse(s1).isPublished());
  assertNull(ownCourse(s1).getComponents());

  sheets.confirm(teacher, sheet, scores(sheet, Map.of()));
  assertEquals("80.0", ownCourse(s1).getScore());
  assertEquals(parts("50.00", "100.00", 40), ownCourse(s1).getComponents());
  assertEquals("0.0", ownCourse(s2).getScore());
  assertNull(ownCourse(s2).getComponents());
  assertNull(ownCourse(s3).getComponents());
  assertEquals(1, ownPublications(s2).size());
  assertEquals(0, ownPublications(s2).get(0).score().intValueExact());
  assertNull(ownPublications(s2).get(0).components());
  assertTrue(ownPublications(s3).isEmpty());

  sheets.unlock(teacher, sheet, scores(sheet, Map.of()));
  var draft = scores(sheet, Map.of(s1, "0"));
  draft.getRows().get(0).setComponents(parts("0", null, 100));
  sheets.saveDraft(teacher, sheet, draft);
  assertEquals("80.0", ownCourse(s1).getScore());
  assertEquals(parts("50.00", "100.00", 40), ownCourse(s1).getComponents());

  var publish = scores(sheet, Map.of());
  publish.setPublicationNote("分项复核");
  sheets.confirm(teacher, sheet, publish);
  assertEquals("0.0", ownCourse(s1).getScore());
  assertEquals(parts("0.00", null, 100), ownCourse(s1).getComponents());
  var history = ownPublications(s1);
  assertEquals(2, history.size());
  assertEquals(parts("0.00", null, 100), history.get(0).components());
  assertEquals(parts("50.00", "100.00", 40), history.get(1).components());
  var unchangedStudentHistory = ownPublications(s2);
  assertEquals(2, unchangedStudentHistory.size());
  for (var publication : unchangedStudentHistory) {
   assertEquals(0, publication.score().intValueExact());
   assertNull(publication.components());
  }

  sheets.unlock(teacher, sheet, scores(sheet, Map.of()));
  var totalOnly = scores(sheet, Map.of(s1, "91"));
  totalOnly.setPublicationNote("总评重新核定");
  sheets.confirm(teacher, sheet, totalOnly);
  assertEquals("91.0", ownCourse(s1).getScore());
  assertNull(ownCourse(s1).getComponents());
  var totalOnlyHistory = ownPublications(s1);
  assertEquals(3, totalOnlyHistory.size());
  assertNull(totalOnlyHistory.get(0).components());
  assertEquals(parts("0.00", null, 100), totalOnlyHistory.get(1).components());
 }

 @Test void publicationPagesIncludeDistinctVersionsAndTheLegacyBaseline() throws Exception {
  courses.joinMembers(teacher,course,one(s1));
  long sheet = sheets.createSheet(teacher,course,a).getSheetId();
  for (int version = 1; version <= 22; version++) {
   update("INSERT INTO grade_publication(sheet_id,course_id,student_id,sheet_version,course_label,teacher_name,score,decimal_places) VALUES(?,?,?,?,'课程','老师',57,1)",sheet,course,s1,version);
  }
  update("INSERT INTO grade_publication(sheet_id,course_id,student_id,course_label,teacher_name,score,decimal_places,source) VALUES(?,?,?,'课程','老师',50,0,'baseline')",sheet,course,s1);
  var first = sheets.publications(teacher,sheet,null,null);
  assertEquals(20,first.versions().size());
  assertEquals(3,first.nextBefore());
  var second = sheets.publications(teacher,sheet,first.nextBefore(),null);
  assertEquals(List.of(2L,1L,0L),second.versions().stream().map(v->v.version()).toList());
  assertNull(second.nextBefore());
  var baseline = sheets.publications(teacher,sheet,null,0L).snapshot();
  assertEquals("baseline",baseline.source());
  assertEquals("50",baseline.rows().get(0).score());
  assertNull(baseline.rows().get(0).components());
 }

 @Test void componentsPersistWithWeightAndFreezeAtPublication() throws Exception {
  courses.joinMembers(teacher, course, batch(a));
  long sheet = sheets.createSheet(teacher, course, a).getSheetId();
  var form = scores(sheet, Map.of(s1, "86.5", s2, "0"));
  form.setUsualWeight(35);
  form.getRows().stream().filter(row -> row.getStudentId() == s1).findFirst().orElseThrow().setComponents(parts("80", "90", 35));
  var saved = sheets.saveDraft(teacher, sheet, form);
  assertEquals(35, saved.getUsualWeight());
  var graded = saved.getRows().stream().filter(row -> row.getStudentId() == s1).findFirst().orElseThrow();
  assertEquals(parts("80.00", "90.00", 35), graded.getComponents());
  assertEquals(35, new CourseDao().findById(borrowed, course).getUsualWeight());
  sheets.confirm(teacher, sheet, scores(sheet, Map.of(s1,"86.50",s2,"0")));
  assertEquals(1, num("SELECT COUNT(*) FROM grade_publication WHERE sheet_id="+sheet+
      " AND score=86.5 AND usual_score=80 AND exam_score=90 AND usual_weight=35"));
  assertEquals(1, num("SELECT COUNT(*) FROM grade_publication WHERE sheet_id="+sheet+" AND score=0 AND usual_weight IS NULL"));
  sheets.unlock(teacher, sheet, scores(sheet, Map.of()));
  sheets.saveDraft(teacher, sheet, scores(sheet, Map.of(s1,"91")));
  assertEquals(1, num("SELECT COUNT(*) FROM grade WHERE sheet_id="+sheet+" AND score=91 AND usual_weight IS NULL AND published_score=86.5"));
  assertEquals(1, num("SELECT COUNT(*) FROM grade_publication WHERE sheet_id="+sheet+" AND usual_weight=35"));
  assertTrue(sheets.historyPage(teacher,sheet,null,25).items().stream()
      .anyMatch(item -> item.getReason() != null && item.getReason().contains("平时 80.00（35%）")));
 }

 @Test void forgedTotalsAndInvalidPartsCannotWriteAnyRowsOrDefault() throws Exception {
  courses.joinMembers(teacher, course, batch(a));
  long sheet = sheets.createSheet(teacher, course, a).getSheetId();
  var form = scores(sheet, Map.of(s1, "0", s2, "20"));
  form.setUsualWeight(0);
  form.getRows().stream().filter(row -> row.getStudentId() == s1).findFirst().orElseThrow().setComponents(parts(null,"0",0));
  var second = form.getRows().stream().filter(row -> row.getStudentId() == s2).findFirst().orElseThrow();
  second.setComponents(parts(null,"-1",0));
  code("INVALID_SCORES", () -> sheets.saveDraft(teacher,sheet,form));
  second.setComponents(parts(null,"10",0));
  code("INVALID_SCORES", () -> sheets.confirm(teacher,sheet,form));
  assertEquals(0, num("SELECT COUNT(*) FROM grade WHERE sheet_id="+sheet+" AND (score IS NOT NULL OR usual_weight IS NOT NULL)"));
  assertEquals(40, new CourseDao().findById(borrowed, course).getUsualWeight());
  assertEquals(403, assertThrows(ApiException.class, () -> sheets.saveDraft(other,sheet,form)).getStatus());
 }

 @Test void directConfirmationUsesServerRoundingAndRejectsStaleVersions() throws Exception {
  update("UPDATE course SET max_score=80.95 WHERE id=?",course);
  courses.joinMembers(teacher,course,batch(a));
  long sheet = sheets.createSheet(teacher,course,a).getSheetId();
  var form = scores(sheet,Map.of(s1,"80.9",s2,"12.4"));
  form.setUsualWeight(50);
  form.getRows().stream().filter(row -> row.getStudentId() == s1).findFirst().orElseThrow().setComponents(parts("80.95","80.95",50));
  form.getRows().stream().filter(row -> row.getStudentId() == s2).findFirst().orElseThrow().setComponents(parts("12.35","12.35",50));
  assertEquals("confirmed",sheets.confirm(teacher,sheet,form).getStatus());
  assertEquals(2,num("SELECT COUNT(*) FROM grade_publication WHERE sheet_id="+sheet+" AND usual_weight=50 AND score IN (80.9,12.4)"));
  sheets.unlock(teacher,sheet,scores(sheet,Map.of()));
  code("VERSION_CONFLICT", () -> sheets.saveDraft(teacher,sheet,form));
 }

 private List<StudentPublication> ownPublications(long studentId) {
  var user = new SessionUser(studentId, "student", "Test Student", Role.STUDENT, false);
  return new StudentExtensionService(() -> borrowed).publications(user, course);
 }

 private GradeComponents parts(String usual, String exam, int weight) {
  return new GradeComponents(usual == null ? null : new java.math.BigDecimal(usual),
      exam == null ? null : new java.math.BigDecimal(exam),weight);
 }

 @Test void sameCourseCodeInTwoTermsKeepsSeparateMembershipGradesAndHistory() throws Exception {
  var oldCourse = new CourseDao().findById(borrowed, course);
  assertEquals("", oldCourse.getTermCode());
  courses.joinMembers(teacher, course, one(s1));
  long firstSheet = sheets.createSheet(teacher, course, a).getSheetId();
  sheets.confirm(teacher, firstSheet, scores(firstSheet, Map.of(s1, "0")));

  var form = new CourseCreate();
  form.setCode(oldCourse.getCode().toUpperCase(Locale.ROOT));
  form.setName(oldCourse.getName());
  form.setTermCode("2026-2027-1");
  assertEquals(403, assertThrows(ApiException.class, () -> courses.renameCourse(other, course, form)).getStatus());
  var labelled = courses.renameCourse(teacher, course, form);
  assertEquals(course, labelled.getId());
  assertEquals("2026-2027-1", labelled.getTermCode());
  code("COURSE_CODE_TAKEN", () -> courses.createCourse(teacher, form));

  form.setTermCode("2026-2027-2");
  var next = courses.createCourse(teacher, form);
  assertNotEquals(course, next.getId());
  assertEquals(0, next.getMemberCount());
  courses.joinMembers(teacher, next.getId(), one(s1));
  long secondSheet = sheets.createSheet(teacher, next.getId(), a).getSheetId();
  sheets.saveDraft(teacher, secondSheet, scores(secondSheet, Map.of(s1, "88.5")));
  var my = new MyDao(() -> borrowed);
  assertFalse(my.listCourses(s1).stream().filter(c -> c.getCourseId() == next.getId()).findFirst().orElseThrow().isPublished());
  sheets.confirm(teacher, secondSheet, scores(secondSheet, Map.of(s1, "88.5")));

  var mine = my.listCourses(s1);
  assertEquals(2, mine.size());
  var first = mine.stream().filter(c -> c.getCourseId() == course).findFirst().orElseThrow();
  var second = mine.stream().filter(c -> c.getCourseId() == next.getId()).findFirst().orElseThrow();
  assertEquals("2026-2027-1", first.getTermCode());
  assertEquals("0.0", first.getScore());
  assertEquals("2026-2027-2", second.getTermCode());
  assertEquals("88.5", second.getScore());
  assertEquals(1, num("SELECT COUNT(*) FROM notification WHERE recipient_id=" + s1
      + " AND destination='grades:" + first.getCourseId() + "'"));
  assertEquals(1, num("SELECT COUNT(*) FROM notification WHERE recipient_id=" + s1
      + " AND destination='grades:" + second.getCourseId() + "'"));
  assertTrue(my.listCourses(s2).isEmpty());
  assertEquals(1, num("SELECT COUNT(*) FROM grade_publication WHERE sheet_id=" + firstSheet + " AND score=0"));
  assertEquals(1, num("SELECT COUNT(*) FROM grade_publication WHERE sheet_id=" + secondSheet + " AND score=88.5"));

  form.setTermCode("2026-2027-1");
  code("COURSE_CODE_TAKEN", () -> courses.renameCourse(teacher, next.getId(), form));
  form.setTermCode("2026-2028-2");
  assertEquals(400, assertThrows(ApiException.class, () -> courses.renameCourse(teacher, next.getId(), form)).getStatus());
  form.setTermCode(null);
  form.setName("Edited course");
  assertEquals("2026-2027-2", courses.renameCourse(teacher, next.getId(), form).getTermCode());
 }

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
 @Test void fullHistoryPaginatesSameTimeEntriesAndRejectsOtherGroups() throws Exception {
  courses.joinMembers(teacher, course, batch(a,b));
  long sheet = sheets.createSheet(teacher, course, a).getSheetId();
  long otherSheet = sheets.createSheet(teacher, course, b).getSheetId();
  assertTrue(sheets.historyPage(teacher, sheet, null, 25).items().isEmpty());

  String batchId = UUID.randomUUID().toString();
  String addLog = "INSERT INTO change_log(course_id,class_id,sheet_id,batch_id,operator_id,action,created_at)"
      + " VALUES(?,?,?,?,?,'stage',?)";
  Map<Long,Integer> input = new HashMap<>();
  for (int i = 0; i < 237; i++) {
   int second = i % 3;
   long id = insert(addLog, course, a, sheet, batchId, teacher, "2026-01-01 00:00:0" + second);
   input.put(id, second);
  }
  long forbiddenCursor = insert(addLog, course, b, otherSheet, batchId, teacher, "2026-01-01 00:00:00");
  List<Long> expected = input.keySet().stream()
      .sorted(Comparator.<Long>comparingInt(input::get).thenComparingLong(Long::longValue).reversed()).toList();
  assertEquals(expected.subList(0,200), sheets.history(teacher, sheet).stream().map(ChangeEntry::getId).toList());

  List<Long> visited = new ArrayList<>();
  Long cursor = null;
  do {
   var page = sheets.historyPage(teacher, sheet, cursor, 25);
   assertFalse(page.items().isEmpty());
   assertTrue(page.items().size() <= 25);
   visited.addAll(page.items().stream().map(ChangeEntry::getId).toList());
   cursor = page.nextBefore() == null ? null : Long.valueOf(page.nextBefore());
   assertTrue(visited.size() <= expected.size());
  } while (cursor != null);
  assertEquals(expected, visited);
  assertEquals(403, assertThrows(ApiException.class,
      () -> sheets.historyPage(other, sheet, null, 25)).getStatus());
  assertEquals(400, assertThrows(ApiException.class,
      () -> sheets.historyPage(teacher, sheet, forbiddenCursor, 25)).getStatus());
 }

 @Test void settingHistorySurvivesEmptyCourseAndNewCourseUsesGlobalDefaults() {
  var limits = new CourseSettings();
  limits.setMaxScore(new java.math.BigDecimal("90"));
  limits.setDecimalPlaces(0);
  limits.setPassScore(new java.math.BigDecimal("50"));
  courses.setSettings(teacher, course, limits);

  var form = new CourseCreate();
  form.setCode("NEW-" + UUID.randomUUID().toString().substring(0,8).toUpperCase(Locale.ROOT));
  form.setName("Global default test");
  Course created = courses.createCourse(teacher, form);
  assertEquals(new java.math.BigDecimal("100.00"), created.getMaxScore());
  assertEquals(1, created.getDecimalPlaces());
  assertEquals(new java.math.BigDecimal("60.00"), created.getPassScore());

  courses.joinMembers(teacher, course, one(s1));
  long sheet = sheets.createSheet(teacher, course, a).getSheetId();
  limits.setDecimalPlaces(1);
  courses.setSettings(teacher, course, limits);
  var history = sheets.historyPage(teacher, sheet, null, 25).items();
  assertEquals(List.of("setting", "setting"), history.stream().map(ChangeEntry::getAction).toList());
  assertTrue(history.get(0).getNewValue().contains("小数1位"));
  assertTrue(history.get(1).getNewValue().contains("小数0位"));
 }

 @Test void lowerPrecisionPreservesPublishedFractionWithoutRounding() throws Exception {
  courses.joinMembers(teacher, course, batch(a));
  long sheet = sheets.createSheet(teacher, course, a).getSheetId();
  sheets.saveDraft(teacher, sheet, scores(sheet, Map.of(s1,"59.9",s2,"80")));

  var limits = new CourseSettings();
  limits.setMaxScore(new java.math.BigDecimal("100"));
  limits.setDecimalPlaces(0);
  limits.setPassScore(new java.math.BigDecimal("60"));
  courses.setSettings(teacher, course, limits);
  var invalid = scores(sheet, Map.of(s2,"80.5"));
  code("INVALID_SCORES", () -> sheets.saveDraft(teacher, sheet, invalid));
  sheets.confirm(teacher, sheet, scores(sheet, Map.of(s1,"59.90",s2,"81")));
  assertEquals("59.9", new MyDao(()->borrowed).listCourses(s1).stream()
      .filter(c -> c.getCourseId() == course).findFirst().orElseThrow().getScore());
 }

 @Test void classRanksUsePublishedScoresAndAllowTiesIncludingZero() throws Exception {
  String suffix = UUID.randomUUID().toString().substring(0,8);
  long top = student(suffix+"top",a), zero = student(suffix+"zero",a);
  courses.joinMembers(teacher,course,batch(a,b));
  long sheet = sheets.createSheet(teacher,course,a).getSheetId();
  long otherSheet = sheets.createSheet(teacher,course,b).getSheetId();
  sheets.saveDraft(teacher,sheet,scores(sheet,Map.of(s1,"81",s2,"81",top,"99",zero,"0")));
  assertNull(ownCourse(s1).getClassRank());
  sheets.confirm(teacher,sheet,scores(sheet,Map.of()));
  sheets.confirm(teacher,otherSheet,scores(otherSheet,Map.of(s3,"100")));

  update("UPDATE student SET class_id=? WHERE account_id=?",b,s1);
  assertEquals(new MyCourse.ClassRank(2,4,true,false),ownCourse(s1).getClassRank());
  assertEquals(new MyCourse.ClassRank(2,4,true,false),ownCourse(s2).getClassRank());
  assertEquals(new MyCourse.ClassRank(4,4,false,false),ownCourse(zero).getClassRank());
  assertEquals("0.0",ownCourse(zero).getScore());
  assertEquals(new MyCourse.ClassRank(1,1,false,false),ownCourse(s3).getClassRank());
 }

 @Test void namedLeaderboardIsOptInAndRestrictedToItsPublishedClass() throws Exception {
  courses.joinMembers(teacher,course,batch(a,b));
  long sheet = sheets.createSheet(teacher,course,a).getSheetId();
  long otherSheet = sheets.createSheet(teacher,course,b).getSheetId();
  MyDao my = new MyDao(()->borrowed);
  var on = new SheetService.LeaderboardSetting(true);
  var off = new SheetService.LeaderboardSetting(false);
  code("LEADERBOARD_UNPUBLISHED",()->sheets.setLeaderboardVisibility(teacher,sheet,on));

  sheets.confirm(teacher,sheet,scores(sheet,Map.of(s1,"88",s2,"88")));
  sheets.confirm(teacher,otherSheet,scores(otherSheet,Map.of(s3,"99")));
  code("LEADERBOARD_UNAVAILABLE",()->my.classLeaderboard(s1,course));
  assertEquals(403,assertThrows(ApiException.class,
      ()->sheets.setLeaderboardVisibility(other,sheet,on)).getStatus());
  assertEquals(400,assertThrows(ApiException.class,
      ()->sheets.setLeaderboardVisibility(teacher,sheet,new SheetService.LeaderboardSetting(null))).getStatus());

  long version = num("SELECT version FROM grade_sheet WHERE id="+sheet);
  sheets.setLeaderboardVisibility(teacher,sheet,on);
  assertEquals(version,num("SELECT version FROM grade_sheet WHERE id="+sheet));
  assertEquals(new MyCourse.ClassRank(1,2,true,true),ownCourse(s1).getClassRank());
  var board = my.classLeaderboard(s1,course);
  assertEquals(2,board.rows().size());
  assertTrue(board.rows().stream().allMatch(r->r.position()==1 && r.tied() && r.score().equals("88.0")));
  assertEquals(1,board.rows().stream().filter(ClassLeaderboard.Row::ownResult).count());
  code("LEADERBOARD_UNAVAILABLE",()->my.classLeaderboard(s3,course));
  code("LEADERBOARD_UNAVAILABLE",()->my.classLeaderboard(99999999,course));
  sheets.setLeaderboardVisibility(teacher,sheet,off);
  code("LEADERBOARD_UNAVAILABLE",()->my.classLeaderboard(s1,course));
  assertFalse(ownCourse(s1).getClassRank().leaderboardAvailable());
 }

 @Test void draftCorrectionsAndNewMembersDoNotChangeThePublishedBoard() throws Exception {
  courses.joinMembers(teacher,course,batch(a));
  long sheet = sheets.createSheet(teacher,course,a).getSheetId();
  sheets.confirm(teacher,sheet,scores(sheet,Map.of(s1,"91",s2,"82")));
  sheets.setLeaderboardVisibility(teacher,sheet,new SheetService.LeaderboardSetting(true));
  MyDao my = new MyDao(()->borrowed);
  var published = my.classLeaderboard(s1,course);
  sheets.unlock(teacher,sheet,scores(sheet,Map.of()));
  long newcomer = student(UUID.randomUUID().toString().substring(0,8)+"new",a);
  courses.joinMembers(teacher,course,one(newcomer));
  sheets.saveDraft(teacher,sheet,scores(sheet,Map.of(s1,"65",newcomer,"100")));
  assertEquals(published,my.classLeaderboard(s1,course));
  assertEquals(new MyCourse.ClassRank(1,2,false,true),ownCourse(s1).getClassRank());
  assertNull(ownCourse(newcomer).getClassRank());
  code("LEADERBOARD_UNAVAILABLE",()->my.classLeaderboard(newcomer,course));

  var next = scores(sheet,Map.of());
  next.setPublicationNote("确认更正测试");
  sheets.confirm(teacher,sheet,next);
  assertEquals(new MyCourse.ClassRank(3,3,false,true),ownCourse(s1).getClassRank());
  assertEquals(List.of("100.0","82.0","65.0"),
      my.classLeaderboard(s1,course).rows().stream().map(ClassLeaderboard.Row::score).toList());
 }

 private MyCourse ownCourse(long studentId) {
  return new MyDao(()->borrowed).listCourses(studentId).stream()
      .filter(item->item.getCourseId()==course).findFirst().orElseThrow();
 }

 long insert(String sql,Object...values)throws Exception{try(var p=db.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){for(int i=0;i<values.length;i++)p.setObject(i+1,values[i]);p.executeUpdate();try(var r=p.getGeneratedKeys()){r.next();return r.getLong(1);}}}
 void update(String sql,Object...values)throws Exception{try(var p=db.prepareStatement(sql)){for(int i=0;i<values.length;i++)p.setObject(i+1,values[i]);p.executeUpdate();}}
 long num(String sql)throws Exception{try(var s=db.createStatement();var r=s.executeQuery(sql)){r.next();return r.getLong(1);}}
}

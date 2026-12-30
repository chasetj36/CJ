package com.chasetj36.gradekeeper.dao;

import com.chasetj36.gradekeeper.db.DBUtil;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import java.lang.reflect.*;
import java.sql.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named="gk.integration",matches="true")
class DashboardInsightsIntegrationTest {
 Connection physical;
 DashboardInsightsDao dao;
 long teacher,course,clazz;
 @BeforeEach void setup() throws Exception {
  physical=DBUtil.getConnection();physical.setAutoCommit(false);
  teacher=number("SELECT id FROM account WHERE role='teacher' ORDER BY id LIMIT 1");
  clazz=number("SELECT id FROM clazz ORDER BY id LIMIT 1");
  course=insert("INSERT INTO course(code,name,teacher_id) VALUES(?,?,?)","D-"+UUID.randomUUID().toString().substring(0,12),"Dashboard temporary course",teacher);
  Connection borrowed=(Connection)Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class<?>[]{Connection.class},(p,m,a)->{
   if(Set.of("close","setReadOnly").contains(m.getName()))return null;
   try{return m.invoke(physical,a);}catch(InvocationTargetException e){throw e.getCause();}
  });
  dao=new DashboardInsightsDao(()->borrowed);
 }
 @AfterEach void cleanup() throws Exception {if(physical!=null){physical.rollback();physical.close();}}
 @Test void activityBatchesAreGroupedAndDoNotExposeScores() throws Exception {
  String batch=UUID.randomUUID().toString();
  for(int i=0;i<2;i++)insert("INSERT INTO change_log(course_id,class_id,batch_id,operator_id,action,old_value,new_value) VALUES(?,?,?,?,'update','33','88')",course,clazz,batch,teacher);
  var result=dao.load(teacher);
  var recent=(List<Map<String,Object>>)result.get("recent");
  var row=recent.stream().filter(r->((Number)r.get("courseId")).longValue()==course).findFirst().orElseThrow();
  assertEquals(2,((Number)row.get("changeCount")).intValue());
  assertFalse(row.containsKey("oldValue"));assertFalse(row.containsKey("newValue"));assertFalse(row.containsKey("score"));
  assertTrue(recent.size()<=5);
 }
 @Test void anotherTeacherCannotSeeActivityOrReviewBacklog() throws Exception {
  insert("INSERT INTO change_log(course_id,class_id,batch_id,operator_id,action) VALUES(?,?,?,?,'confirm')",course,clazz,UUID.randomUUID().toString(),teacher);
  insert("INSERT INTO grade_review(course_id,student_id,teacher_id,course_label,student_name,published_score,message) VALUES(?,999999,?,'Temporary','Student',80,'Check')",course,teacher);
  var result=dao.load(999999);
  assertTrue(((List<?>)result.get("recent")).isEmpty());
  assertTrue(((List<?>)result.get("pendingReviews")).isEmpty());
  assertEquals(0,((Number)result.get("pendingReviewCount")).intValue());
 }
 @Test void pendingCorrectionsExcludeOtherTeachersAndProcessedRequests() throws Exception {
  long baseline=((Number)dao.load(teacher).get("pendingCorrectionCount")).longValue();
  String sql="INSERT INTO profile_request(student_id,teacher_id,field_key,before_value,before_label,requested_value,requested_label,reason,status) VALUES(?,?,'name','Old','Old','New','New','Check',?)";
  long student=number("SELECT COALESCE(MAX(student_id),0)+1 FROM profile_request");
  insert(sql,student,teacher,"pending");
  insert(sql,student+1,teacher+1,"pending");
  insert(sql,student+2,teacher,"rejected");
  assertEquals(baseline+1,((Number)dao.load(teacher).get("pendingCorrectionCount")).longValue());
 }
 @Test void pendingReviewCountIsIndependentOfPreviewLimit() throws Exception {
  long baseline=((Number)dao.load(teacher).get("pendingReviewCount")).longValue();
  for(int i=0;i<4;i++)insert("INSERT INTO grade_review(course_id,student_id,teacher_id,course_label,student_name,published_score,message) VALUES(?,?,?,'Temporary','Student',80,'Check')",course,900000+i,teacher);
  var result=dao.load(teacher);
  assertEquals(baseline+4,((Number)result.get("pendingReviewCount")).longValue());
  assertEquals(3,((List<?>)result.get("pendingReviews")).size());
 }
 long number(String sql)throws Exception{try(Statement s=physical.createStatement();ResultSet r=s.executeQuery(sql)){r.next();return r.getLong(1);}}
 long insert(String sql,Object...args)throws Exception{try(PreparedStatement p=physical.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);p.executeUpdate();try(ResultSet r=p.getGeneratedKeys()){r.next();return r.getLong(1);}}}
}

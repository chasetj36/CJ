import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.common.PasswordUtil;
import com.google.gson.GsonBuilder;
import java.nio.file.*;
import java.sql.*;
import java.util.*;

/** One-time demo teaching allocation; no grade, membership or historical attribution changes. */
public class ReassignTeaching {
 static List<Map<String,Object>> query(Connection c,String sql,Object...args)throws Exception{
  var out=new ArrayList<Map<String,Object>>();try(var p=c.prepareStatement(sql)){for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);try(var r=p.executeQuery()){while(r.next()){var row=new LinkedHashMap<String,Object>();for(int i=1;i<=r.getMetaData().getColumnCount();i++)row.put(r.getMetaData().getColumnLabel(i),r.getString(i));out.add(row);}}}return out;
 }
 static int exec(Connection c,String sql,Object...args)throws Exception{try(var p=c.prepareStatement(sql)){for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);return p.executeUpdate();}}
 public static void main(String[] args)throws Exception{
  var gson=new GsonBuilder().setPrettyPrinting().create();
  try(var c=DBUtil.getConnection()){
   if(args.length!=1||!args[0].equals("--apply")){System.out.println(gson.toJson(query(c,"SELECT a.login_name,a.display_name,c.code,c.name FROM course c JOIN account a ON a.id=c.teacher_id ORDER BY a.id,c.id")));return;}
   c.setAutoCommit(false);
   var snapshot=new LinkedHashMap<String,List<Map<String,Object>>>();
   var tables=List.of("clazz","student","course_member","grade_sheet","grade","grade_summary","grade_publication","grade_review","notification","profile_request","change_log");
   for(String table:tables)snapshot.put(table,query(c,"SELECT * FROM "+table+" ORDER BY "+(table.equals("student")?"account_id":"id".replace("id",table.equals("grade_summary")?"sheet_id":"id"))));
   snapshot.put("accounts",query(c,"SELECT id,login_name,role,display_name,must_change_pwd FROM account ORDER BY id"));
   snapshot.put("courseSettings",query(c,"SELECT id,code,name,max_score,decimal_places,pass_score FROM course ORDER BY id"));
   var before=query(c,"SELECT id,code,teacher_id FROM course ORDER BY id FOR UPDATE");
   Files.writeString(Path.of("target/teaching-allocation-before-"+System.currentTimeMillis()+".json"),gson.toJson(Map.of("courses",before,"preserved",snapshot)),StandardOpenOption.CREATE_NEW);
   var credentials=new ArrayList<Map<String,Object>>();
   try{
    for(String[] teacher:new String[][]{{"wangqiang","王强"},{"chenjing","陈静"},{"liumin","刘敏"}}){
     var existing=query(c,"SELECT id,role,display_name FROM account WHERE login_name=? FOR UPDATE",teacher[0]);
     if(existing.isEmpty()){
      String password=PasswordUtil.generateInitial();if(PasswordUtil.checkPolicy(password)!=null)throw new IllegalStateException("Generated password violates policy");
      exec(c,"INSERT INTO account(login_name,password_hash,role,display_name,must_change_pwd) VALUES(?,?,'teacher',?,0)",teacher[0],PasswordUtil.hash(password),teacher[1]);
      credentials.add(Map.of("loginName",teacher[0],"name",teacher[1],"password",password));
     }else if(!"teacher".equals(existing.get(0).get("role"))||!teacher[1].equals(existing.get(0).get("display_name")))throw new IllegalStateException("Account conflict: "+teacher[0]);
    }
    for(String[] pair:new String[][]{{"JAVA-WEB","zhangwei"},{"DB-PRIN","zhangwei"},{"NET-SEC","lina"},{"PYTHON","lina"},{"DATA-STR","wangqiang"},{"HTML5","wangqiang"},{"SITUATION-POLICY","chenjing"},{"INNOVATION-APP","liumin"}}){
     var owner=query(c,"SELECT id FROM account WHERE login_name=? AND role='teacher'",pair[1]);if(owner.size()!=1)throw new IllegalStateException("Missing teacher "+pair[1]);
     var course=query(c,"SELECT id FROM course WHERE code=?",pair[0]);if(course.size()!=1)throw new IllegalStateException("Missing course "+pair[0]);
     exec(c,"UPDATE course SET teacher_id=? WHERE code=?",owner.get(0).get("id"),pair[0]);
    }
    for(String table:tables){var after=query(c,"SELECT * FROM "+table+" ORDER BY "+(table.equals("student")?"account_id":table.equals("grade_summary")?"sheet_id":"id"));if(!after.equals(snapshot.get(table)))throw new IllegalStateException("Unexpected change in "+table);}
    if(!query(c,"SELECT id,login_name,role,display_name,must_change_pwd FROM account ORDER BY id").containsAll(snapshot.get("accounts")))throw new IllegalStateException("Existing account changed");
    if(!query(c,"SELECT id,code,name,max_score,decimal_places,pass_score FROM course ORDER BY id").equals(snapshot.get("courseSettings")))throw new IllegalStateException("Course settings changed");
    if(!query(c,"SELECT r.id FROM grade_review r JOIN course c ON c.id=r.course_id WHERE r.status='pending' AND r.teacher_id<>c.teacher_id").isEmpty())throw new IllegalStateException("Pending reviews require an explicit transfer; no changes committed");
    if(!query(c,"SELECT a.id FROM account a JOIN course c ON c.teacher_id=a.id GROUP BY a.id HAVING COUNT(*)>2").isEmpty())throw new IllegalStateException("A teacher has more than two courses");
    var allocation=query(c,"SELECT a.login_name,a.display_name,c.code,c.name,(SELECT COUNT(*) FROM course_member cm WHERE cm.course_id=c.id) students FROM course c JOIN account a ON a.id=c.teacher_id ORDER BY a.id,c.id");
    if(!credentials.isEmpty())Files.writeString(Path.of("target/new-teacher-credentials.json"),gson.toJson(credentials),StandardOpenOption.CREATE_NEW);
    c.commit();
    Files.writeString(Path.of("target/teaching-allocation-results.json"),gson.toJson(Map.of("allocation",allocation,"newTeachers",credentials.size(),"existingRecordsPreserved",true,"credentialFile","target/new-teacher-credentials.json")));
    System.out.println(gson.toJson(Map.of("allocation",allocation,"newTeachers",credentials.size(),"existingRecordsPreserved",true)));
   }catch(Exception e){c.rollback();throw e;}
  }finally{DBUtil.shutdown();}
 }
}

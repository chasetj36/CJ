import com.chasetj36.gradekeeper.db.DBUtil;
import com.google.gson.GsonBuilder;
import java.nio.file.*;
import java.sql.*;
import java.util.*;

public class EnableStudentHome {
 public static void main(String[] args)throws Exception {
  if(args.length!=1||!args[0].equals("--apply"))throw new IllegalArgumentException("Use --apply for this reviewed student policy update");
  try(var c=DBUtil.getConnection()){
   c.setAutoCommit(false);var tables=List.of("clazz","student","course","course_member","grade_sheet","grade","grade_summary","grade_publication","grade_review","notification","profile_request","change_log");
   var hashes=new LinkedHashMap<String,String>();for(String t:tables)hashes.put(t,SetDemoPasswords.digest(c,t,t.equals("student")?"account_id":t.equals("grade_summary")?"sheet_id":"id"));
   var before=new LinkedHashMap<Long,List<String>>();try(var p=c.prepareStatement("SELECT id,login_name,password_hash,role,display_name,must_change_pwd FROM account ORDER BY id FOR UPDATE");var r=p.executeQuery()){while(r.next()){var row=new ArrayList<String>();for(int i=2;i<=6;i++)row.add(r.getString(i));before.put(r.getLong(1),row);}}
   int changed;var students=new ArrayList<Map<String,Object>>();
   try{
    try(var p=c.prepareStatement("UPDATE account SET must_change_pwd=0 WHERE role='student' AND must_change_pwd<>0")){changed=p.executeUpdate();}
    try(var p=c.prepareStatement("SELECT id,login_name,password_hash,role,display_name,must_change_pwd FROM account ORDER BY id");var r=p.executeQuery()){while(r.next()){var original=before.get(r.getLong(1));for(int i=2;i<=5;i++)if(!original.get(i-2).equals(r.getString(i)))throw new IllegalStateException("Account identity or password changed");if(r.getString("role").equals("student")){if(r.getBoolean("must_change_pwd"))throw new IllegalStateException("Student remains blocked");students.add(Map.of("id",r.getLong("id"),"loginName",r.getString("login_name"),"name",r.getString("display_name")));}else if(!original.get(4).equals(r.getString("must_change_pwd")))throw new IllegalStateException("Teacher setting changed");}}
    for(var e:hashes.entrySet()){String t=e.getKey();if(!e.getValue().equals(SetDemoPasswords.digest(c,t,t.equals("student")?"account_id":t.equals("grade_summary")?"sheet_id":"id")))throw new IllegalStateException("Business data changed");}c.commit();
   }catch(Exception e){c.rollback();throw e;}
   Files.writeString(Path.of("target/student-home-update.json"),new GsonBuilder().setPrettyPrinting().create().toJson(Map.of("flagsCleared",changed,"students",students,"passwordsUnchanged",true,"teacherFlagsUnchanged",true,"businessDataUnchanged",true)));
   System.out.println("Student flags cleared="+changed+", students="+students.size()+"; passwords and business data unchanged.");
  }finally{DBUtil.shutdown();}
 }
}

import com.chasetj36.gradekeeper.db.DBUtil;
import com.google.gson.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
public class RecoverContactTest {
 static List<Map<String,String>> rows(Connection c,String sql)throws Exception{var out=new ArrayList<Map<String,String>>();try(var p=c.prepareStatement(sql);var r=p.executeQuery()){while(r.next()){var row=new LinkedHashMap<String,String>();for(int i=1;i<=r.getMetaData().getColumnCount();i++)row.put(r.getMetaData().getColumnLabel(i),r.getString(i));out.add(row);}}return out;}
 public static void main(String[] args)throws Exception{
  if(args.length!=1||!args[0].equals("--restore-own-test"))throw new IllegalArgumentException("Reviewed recovery only");
  var gson=new GsonBuilder().setPrettyPrinting().create();var backup=JsonParser.parseString(Files.readString(Path.of("target/teaching-allocation-before-1794753376914.json"))).getAsJsonObject().getAsJsonObject("preserved").getAsJsonArray("student");JsonObject original=null;
  for(var item:backup)if(item.getAsJsonObject().get("account_id").getAsString().equals("101"))original=item.getAsJsonObject();
  if(original==null)throw new IllegalStateException("Original row unavailable");
  try(var c=DBUtil.getConnection()){c.setAutoCommit(false);try{
   var s=rows(c,"SELECT * FROM student WHERE account_id=101 FOR UPDATE").get(0);
   if(!"13800138000".equals(s.get("phone"))||!"student@example.com".equals(s.get("email"))||!"1".equals(s.get("contact_version"))||!"2026-11-16 19:03:59".equals(s.get("contact_updated_at")))throw new IllegalStateException("Contact no longer exactly matches this test write; no recovery performed");
   for(String k:List.of("account_id","student_no","class_id","created_at"))if(!Objects.equals(s.get(k),original.get(k).getAsString()))throw new IllegalStateException("Student identity differs from verified backup");
   var notices=rows(c,"SELECT * FROM notification WHERE destination='student:101' FOR UPDATE");
   if(notices.size()!=5)throw new IllegalStateException("Unexpected number of test notifications");
   for(var n:notices)if(!"学生联系方式已更新".equals(n.get("title"))||!"陈晓阳（软工2501班）更新了联系电话、电子邮箱，请查看学生资料。".equals(n.get("message"))||!"2026-11-16 19:03:59".equals(n.get("created_at"))||n.get("read_at")!=null)throw new IllegalStateException("Notification differs from test evidence");
   var unaffectedNotices=rows(c,"SELECT * FROM notification WHERE destination<>'student:101' ORDER BY id");var otherStudents=rows(c,"SELECT * FROM student WHERE account_id<>101 ORDER BY account_id");var hashes=new LinkedHashMap<String,String>();
   for(String t:List.of("account","clazz","course","course_member","grade_sheet","grade","grade_summary","grade_publication","grade_review","profile_request","change_log"))hashes.put(t,SetDemoPasswords.digest(c,t,"1"));
   Files.writeString(Path.of("target/profile-contacts-test-recovery-before.json"),gson.toJson(Map.of("testStudent",s,"testNotifications",notices)));
   try(var p=c.prepareStatement("UPDATE student SET phone='',email='',contact_version=0,contact_updated_at=NULL,updated_at=? WHERE account_id=101")){p.setString(1,original.get("updated_at").getAsString());if(p.executeUpdate()!=1)throw new IllegalStateException("Recovery update failed");}
   for(var n:notices)try(var p=c.prepareStatement("DELETE FROM notification WHERE id=? AND destination='student:101' AND recipient_id=?")){p.setString(1,n.get("id"));p.setString(2,n.get("recipient_id"));if(p.executeUpdate()!=1)throw new IllegalStateException("Test notice changed during recovery");}
   if(!unaffectedNotices.equals(rows(c,"SELECT * FROM notification WHERE destination<>'student:101' ORDER BY id"))||!otherStudents.equals(rows(c,"SELECT * FROM student WHERE account_id<>101 ORDER BY account_id")))throw new IllegalStateException("Unrelated row changed");
   for(var e:hashes.entrySet())if(!e.getValue().equals(SetDemoPasswords.digest(c,e.getKey(),"1")))throw new IllegalStateException("Unrelated business data changed");
   var restored=rows(c,"SELECT * FROM student WHERE account_id=101").get(0);for(String k:List.of("account_id","student_no","class_id","created_at","updated_at"))if(!Objects.equals(restored.get(k),original.get(k).getAsString()))throw new IllegalStateException("Original row not restored");
   c.commit();Files.writeString(Path.of("target/profile-contacts-test-recovery.json"),gson.toJson(Map.of("studentId",101,"contactsRestoredToEmpty",true,"originalStudentTimestampRestoredFromBackup",true,"testNotificationsRemoved",5,"otherRowsUnchanged",true)));System.out.println("Recovered own test write: empty contacts/version0 restored, original timestamp restored from backup, 5 test notifications removed; all unrelated records unchanged.");
  }catch(Exception e){c.rollback();throw e;}}finally{DBUtil.shutdown();}
 }
}

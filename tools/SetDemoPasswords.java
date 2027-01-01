import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.common.PasswordUtil;
import com.google.gson.*;
import java.nio.file.*;
import java.sql.*;
import java.security.MessageDigest;
import java.util.*;

/** Explicit one-time password reset for current demo teacher/student accounts only. */
public class SetDemoPasswords {
 static String digest(Connection c,String table,String order)throws Exception{
  var md=MessageDigest.getInstance("SHA-256");try(var p=c.prepareStatement("SELECT * FROM "+table+" ORDER BY "+order);var r=p.executeQuery()){
   while(r.next())for(int i=1;i<=r.getMetaData().getColumnCount();i++){String value=r.getString(i);md.update((byte)(value==null?0:1));if(value!=null){byte[] bytes=value.getBytes(java.nio.charset.StandardCharsets.UTF_8);md.update(java.nio.ByteBuffer.allocate(4).putInt(bytes.length).array());md.update(bytes);}}
  }return HexFormat.of().formatHex(md.digest());
 }
 public static void main(String[] args)throws Exception{
  var gson=new GsonBuilder().setPrettyPrinting().create();
  try(var c=DBUtil.getConnection()){
   if(args.length!=1||!args[0].equals("--apply")){try(var s=c.createStatement();var r=s.executeQuery("SELECT role,COUNT(*) total FROM account WHERE role IN ('teacher','student') GROUP BY role")){while(r.next())System.out.println(r.getString(1)+"="+r.getInt(2));}return;}
   var console=System.console();if(console==null)throw new IllegalStateException("Interactive console required");
   String password=new String(console.readPassword("Local demo password: "));if(PasswordUtil.checkPolicy(password)!=null)throw new IllegalArgumentException("Password policy");
   c.setAutoCommit(false);var tables=List.of("clazz","student","course","course_member","grade_sheet","grade","grade_summary","grade_publication","grade_review","notification","profile_request","change_log");var hashes=new LinkedHashMap<String,String>();for(String t:tables)hashes.put(t,digest(c,t,t.equals("student")?"account_id":t.equals("grade_summary")?"sheet_id":"id"));
   var accounts=new ArrayList<Map<String,Object>>();try(var p=c.prepareStatement("SELECT id,login_name,role,display_name,must_change_pwd FROM account WHERE role IN ('teacher','student') ORDER BY id FOR UPDATE");var r=p.executeQuery()){while(r.next())accounts.add(Map.of("id",r.getLong("id"),"loginName",r.getString("login_name"),"role",r.getString("role"),"name",r.getString("display_name"),"mustChangePwd",r.getBoolean("must_change_pwd")));}
   int teachers=0,students=0;var saltedHashes=new HashSet<String>();
   try{
    for(var a:accounts){String hash=PasswordUtil.hash(password);if(!saltedHashes.add(hash))throw new IllegalStateException("Salt collision");try(var p=c.prepareStatement("UPDATE account SET password_hash=? WHERE id=? AND role=?")){p.setString(1,hash);p.setObject(2,a.get("id"));p.setObject(3,a.get("role"));if(p.executeUpdate()!=1)throw new IllegalStateException("Account changed concurrently");}if(a.get("role").equals("teacher"))teachers++;else students++;}
    for(var a:accounts){try(var p=c.prepareStatement("SELECT login_name,role,display_name,must_change_pwd,password_hash FROM account WHERE id=?")){p.setObject(1,a.get("id"));try(var r=p.executeQuery()){if(!r.next()||!PasswordUtil.matches(password,r.getString("password_hash"))||!a.get("loginName").equals(r.getString("login_name"))||!a.get("role").equals(r.getString("role"))||!a.get("name").equals(r.getString("display_name"))||!a.get("mustChangePwd").equals(r.getBoolean("must_change_pwd")))throw new IllegalStateException("Account verification failed");}}}
    for(var e:hashes.entrySet()){String t=e.getKey();if(!e.getValue().equals(digest(c,t,t.equals("student")?"account_id":t.equals("grade_summary")?"sheet_id":"id")))throw new IllegalStateException("Business data changed: "+t);}
    c.commit();
   }catch(Exception e){c.rollback();throw e;}
   var file=Path.of("target/new-teacher-credentials.json");if(Files.exists(file)){JsonArray rows=JsonParser.parseString(Files.readString(file)).getAsJsonArray();for(var entry:rows){var row=entry.getAsJsonObject();if(accounts.stream().anyMatch(a->a.get("role").equals("teacher")&&a.get("loginName").equals(row.get("loginName").getAsString())))row.addProperty("password",password);}Files.writeString(file,gson.toJson(rows));}
   Files.writeString(Path.of("target/unified-password-results.json"),gson.toJson(Map.of("teachers",teachers,"students",students,"accounts",accounts,"passwordHashesVerified",true,"uniqueSaltedHashes",saltedHashes.size(),"businessDataUnchanged",true,"firstLoginFlagsPreserved",true)));
   System.out.println("Committed and verified: teachers="+teachers+", students="+students+", business data unchanged; first-login settings preserved.");
  }finally{DBUtil.shutdown();}
 }
}

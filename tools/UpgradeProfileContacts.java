import com.chasetj36.gradekeeper.db.DBUtil;
import com.google.gson.GsonBuilder;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.security.*;

/** Idempotent additive upgrade; verifies original data without copying contact or password values. */
public class UpgradeProfileContacts {
 static String studentDigest(Connection c)throws Exception{
  var md=MessageDigest.getInstance("SHA-256");
  try(var p=c.prepareStatement("SELECT account_id,student_no,class_id,created_at,updated_at FROM student ORDER BY account_id");var r=p.executeQuery()){
   while(r.next())for(int i=1;i<=5;i++){byte[] b=r.getString(i).getBytes(java.nio.charset.StandardCharsets.UTF_8);md.update(java.nio.ByteBuffer.allocate(4).putInt(b.length).array());md.update(b);}
  }return HexFormat.of().formatHex(md.digest());
 }
 public static void main(String[] args)throws Exception{
  if(args.length!=1||!"--apply".equals(args[0]))throw new IllegalArgumentException("Use --apply for the reviewed additive upgrade");
  try(var c=DBUtil.getConnection()){
   var before=new LinkedHashMap<String,String>();
   try(var p=c.prepareStatement("SELECT table_name FROM information_schema.tables WHERE table_schema=DATABASE() AND table_type='BASE TABLE' ORDER BY table_name");var r=p.executeQuery()){
    while(r.next()){String t=r.getString(1);if(!t.matches("[a-z_]+"))throw new IllegalStateException("Unexpected table name");if(!t.equals("student"))before.put(t,SetDemoPasswords.digest(c,t,"1"));}
   }
   String original=studentDigest(c);var present=new HashSet<String>();
   try(var p=c.prepareStatement("SELECT column_name FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='student'");var r=p.executeQuery()){while(r.next())present.add(r.getString(1));}
   var columns=new LinkedHashMap<String,String>();columns.put("gender","VARCHAR(10) NOT NULL DEFAULT ''");columns.put("phone","VARCHAR(20) NOT NULL DEFAULT ''");columns.put("email","VARCHAR(254) NOT NULL DEFAULT ''");columns.put("contact_updated_at","DATETIME NULL");columns.put("contact_version","INT NOT NULL DEFAULT 0");
   var added=new ArrayList<String>();for(var entry:columns.entrySet())if(!present.contains(entry.getKey())){try(var statement=c.createStatement()){statement.execute("ALTER TABLE student ADD COLUMN "+entry.getKey()+" "+entry.getValue());}added.add(entry.getKey());}
   String clause="";try(var p=c.prepareStatement("SELECT CHECK_CLAUSE FROM information_schema.check_constraints WHERE constraint_schema=DATABASE() AND constraint_name='ck_profile_field'");var r=p.executeQuery()){if(r.next())clause=r.getString(1);}
   if(!clause.contains("gender")){try(var statement=c.createStatement()){statement.execute("ALTER TABLE profile_request "+(clause.isEmpty()?"":"DROP CHECK ck_profile_field, ")+"ADD CONSTRAINT ck_profile_field CHECK (field_key IN ('studentNo','name','classId','gender'))");}}
   if(!original.equals(studentDigest(c)))throw new IllegalStateException("Original student data changed");
   for(var entry:before.entrySet())if(!entry.getValue().equals(SetDemoPasswords.digest(c,entry.getKey(),"1")))throw new IllegalStateException("Data changed: "+entry.getKey());
   long count;try(var p=c.prepareStatement("SELECT COUNT(*) FROM student");var r=p.executeQuery()){r.next();count=r.getLong(1);}
   Files.writeString(Path.of("target/profile-contacts-upgrade.json"),new GsonBuilder().setPrettyPrinting().create().toJson(Map.of("addedColumns",added,"studentCount",count,"originalStudentDataUnchanged",true,"otherBusinessTablesUnchanged",true,"genderCorrectionConstraintUpdated",true)));
   System.out.println("Additive upgrade verified: columns added="+added.size()+", students="+count+", all original business data unchanged.");
  }finally{DBUtil.shutdown();}
 }
}

import com.chasetj36.gradekeeper.db.DBUtil;
import com.google.gson.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
public class VerifyProfileContacts {
 public static void main(String[] args)throws Exception{
  var backup=JsonParser.parseString(Files.readString(Path.of("target/teaching-allocation-before-1794753376914.json"))).getAsJsonObject().getAsJsonObject("preserved").getAsJsonArray("student");var originals=new HashMap<String,JsonObject>();for(var row:backup)originals.put(row.getAsJsonObject().get("account_id").getAsString(),row.getAsJsonObject());
  try(var c=DBUtil.getConnection()){
   int count=0;try(var p=c.prepareStatement("SELECT * FROM student ORDER BY account_id");var r=p.executeQuery()){while(r.next()){count++;var row=originals.get(r.getString("account_id"));if(row==null)throw new IllegalStateException("Unknown student");for(String k:List.of("account_id","student_no","class_id","created_at","updated_at"))if(!Objects.equals(r.getString(k),row.get(k).getAsString()))throw new IllegalStateException("Original student row changed: "+k);if(!r.getString("gender").isEmpty()||!r.getString("phone").isEmpty()||!r.getString("email").isEmpty()||r.getInt("contact_version")!=0||r.getObject("contact_updated_at")!=null)throw new IllegalStateException("Test contact or gender data remains");}}
   long notices;try(var p=c.prepareStatement("SELECT COUNT(*) FROM notification WHERE destination LIKE 'student:%'");var r=p.executeQuery()){r.next();notices=r.getLong(1);}if(notices!=0)throw new IllegalStateException("Test contact notification remains");
   Files.writeString(Path.of("target/profile-contacts-final-data-check.json"),new GsonBuilder().setPrettyPrinting().create().toJson(Map.of("students",count,"originalStudentRowsAndTimestampsMatchBackup",true,"newFieldsRemainUnfilled",true,"contactVersions",0,"testContactNotificationsRemaining",notices)));
   System.out.println("Verified "+count+" original student rows including timestamps; new fields remain unfilled, no test contact notifications remain.");
  }finally{DBUtil.shutdown();}
 }
}

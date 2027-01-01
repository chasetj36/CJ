import com.chasetj36.gradekeeper.common.PasswordUtil;
import com.google.gson.*;
import java.sql.*;
import java.nio.file.*;
import java.util.*;
import java.io.*;

/** Run from the project root with the built web application's classpath. */
public class DemoData {
 static final List<String> tables = List.of("clazz","account","student","course","course_member",
     "grade_sheet","grade","grade_summary","grade_publication","grade_review","grade_correction",
     "grade_exam_attempt","grade_exam_decision","notification","profile_request","change_log");
 static final Gson json = new GsonBuilder().serializeNulls().disableHtmlEscaping().create();
 static class Data extends LinkedHashMap<String,List<Map<String,String>>> {}
 static Connection db;
 static String scalar(String sql) throws Exception {
  try(var s=db.createStatement();var r=s.executeQuery(sql)){if(!r.next())throw new IOException(sql);return r.getString(1);}
 }
 static void check(boolean ok,String message) {if(!ok)throw new IllegalStateException(message);}
 static Data read(boolean lock) throws Exception {
  Data data=new Data();
  for(String t:tables){
   var rows=new ArrayList<Map<String,String>>();
   data.put(t,rows);
   String key=t.equals("student")?"account_id":t.equals("grade_summary")?"sheet_id":"id";
   try(var s=db.createStatement();var r=s.executeQuery("SELECT * FROM "+t+" ORDER BY "+key+(lock?" FOR UPDATE":""))){
    var m=r.getMetaData();
    while(r.next()){
     Map<String,String> row=new TreeMap<>();
     for(int i=1;i<=m.getColumnCount();i++){
      String k=m.getColumnName(i);
      if(!k.startsWith("pending_"))row.put(k,r.getString(i));
     }
     rows.add(row);
    }
   }
  }
  return data;
 }
 static void save(Path path,Data data)throws Exception{
  Files.writeString(path,json.toJson(data).replace("},{","},\n{"),StandardOpenOption.CREATE_NEW);
  check(data.equals(load(path)),"Backup verification failed");
 }
 static Data load(Path path)throws Exception{return json.fromJson(Files.readString(path),Data.class);}
 static void replace(Data data)throws Exception{
  check(data.keySet().equals(new HashSet<>(tables)),"Wrong tables");
  try(var s=db.createStatement()){
   for(int i=tables.size()-1;i>=0;i--)s.executeUpdate("DELETE FROM "+tables.get(i));
  }
  for(String t:tables){
   var rows=data.get(t);
   if(rows.isEmpty())continue;
   var keys=rows.get(0).keySet();
   check(keys.stream().allMatch(k->k.matches("[a-z_]+")),"Invalid column");
   String sql="INSERT INTO "+t+" ("+String.join(",",keys)+") VALUES ("+String.join(",",Collections.nCopies(keys.size(),"?"))+")";
   try(var p=db.prepareStatement(sql)){
    for(var row:rows){
     check(keys.equals(row.keySet()),"Inconsistent columns");
     int i=0;
     for(String k:keys)p.setString(++i,row.get(k));
     p.addBatch();
    }
    p.executeBatch();
   }
  }
  var after=read(false);
  for(String t:tables)check(data.get(t).equals(after.get(t)),"Row verification failed: "+t);
 }
 static void verify()throws Exception{
  check("34".equals(scalar("select count(*) from account where must_change_pwd=0")),"Accounts");
  check("4".equals(scalar("select count(*) from grade where sheet_id=1 and score is null and published_score is null")),"Main");
  for(String t:List.of("grade_publication","grade_review","grade_correction"))
   check("0".equals(scalar("select count(*) from "+t+" where course_id=1")),t);
  check("0".equals(scalar("select count(*) from grade_exam_attempt where sheet_id=1")),"Exam");
  for(String id:List.of("9","10")){
   boolean approved=id.equals("9");
   check((approved?"2":"1").equals(scalar("select count(*) from grade_publication where student_id=101 and course_id="+id)),"Versions");
   check("1".equals(scalar("select count(*) from grade_correction c join grade g on c.sheet_id=g.sheet_id where student_id=101 and student_note is not null and course_id="+id+" and status='"+(approved?"approved":"rejected")+"' and published_score="+(approved?"88.5":"68"))),"Case "+id);
  }
 }
 public static void main(String[] args)throws Exception{
  var props=new Properties();
  for(Path p:List.of(Path.of("target/grade-keeper/WEB-INF/classes/db.properties"),Path.of(System.getProperty("user.home"),".gradekeeper","db.properties")))
   try(var in=Files.newInputStream(p)){props.load(in);}
  String action=args[0],url=props.getProperty("db.url");
  String port=System.getProperty("demo.qa")==null?"3306":"33503";
  check(url.split("[?]")[0].equals("jdbc:mysql://127.0.0.1:"+port+"/grade_keeper"),"Unexpected JDBC target");
  try(Connection c=DriverManager.getConnection(url,props.getProperty("db.username"),props.getProperty("db.password"))){
   db=c;
   check((port+":grade_keeper:"+args[1]).equals(scalar("select concat(@@port,':',database(),':',@@server_uuid)")),"Wrong instance");
   check("16".equals(scalar("select count(*) from information_schema.tables where table_schema=database() and engine='InnoDB'")) &&
     "0".equals(scalar("select count(*) from information_schema.triggers where trigger_schema=database()")) &&
     "0".equals(scalar("select count(*) from information_schema.key_column_usage where referenced_table_schema=database() and table_schema<>database()")),"Unexpected schema");
   scalar("select count(student_note) from grade_correction");
   if(action.equals("check"))return;
   c.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
   c.setAutoCommit(false);
   try{
    Data before=read(true);
    if(action.equals("capture")){verify();save(Path.of(args[2]),before);return;}
    Data data=load(Path.of(args[2]));
    if(action.equals("init")){
     check(before.values().stream().allMatch(List::isEmpty),"Requires empty schema");
     String pw=System.console()!=null?new String(System.console().readPassword("Demo password: ")):new BufferedReader(new InputStreamReader(System.in)).readLine();
     check(PasswordUtil.checkPolicy(pw)==null,"Password policy");
     for(var row:data.get("account"))row.put("password_hash",PasswordUtil.hash(pw));
    }else{
     check(Set.of("restore","rollback").contains(action),"Unknown mode");
     save(Path.of(args[3]),before);
    }
    replace(data);
    if(!action.equals("rollback"))verify();
    c.commit();
    System.out.println("Verified and committed: "+action);
   }finally{c.rollback();}
  }
 }
}

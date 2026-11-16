import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.common.PasswordUtil;
import com.google.gson.Gson;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.*;

/** Read-only export of current login accounts and verifiable known demo passwords. */
public class ExportLoginFiles {
 static String cell(String s){return s==null?"—":s.replace("|","\\|").replace("\r"," ").replace("\n"," ");}
 public static void main(String[] args)throws Exception{
  boolean overwrite=args.length==1&&args[0].equals("--overwrite");
  Path dir=Path.of("登录资料");Files.createDirectories(dir);
  if(!overwrite&&(Files.exists(dir.resolve("教师登录账号.md"))||Files.exists(dir.resolve("学生登录账号.md"))))throw new IllegalStateException("Use --overwrite to refresh existing login files");
  String seed=Files.readString(Path.of("db/seed.sql"));Matcher match=Pattern.compile("统一初始口令：(\\d+)").matcher(seed);if(!match.find())throw new IllegalStateException("Initial password reference not found");String initial=match.group(1);
  Map<String,String> known=new HashMap<>();
  var saved=new Gson().fromJson(Files.readString(Path.of("target/new-teacher-credentials.json")),List.class);
  for(Object entry:saved){Map<?,?> row=(Map<?,?>)entry;known.put((String)row.get("loginName"),(String)row.get("password"));}
  String timestamp=OffsetDateTime.now(ZoneId.of("Asia/Shanghai")).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
  String intro="核对时间："+timestamp+"\n\n登录地址：[绩枢登录页](http://127.0.0.1:8080/grade-keeper/)\n\n登录步骤：打开地址，输入表中的登录账号和口令，点击“登录”。如果页面打不开，先运行项目 tools/open-app.cmd。\n\n";
  StringBuilder teachers=new StringBuilder("# 教师登录账号与口令\n\n"+intro+"| 姓名 | 登录账号 | 口令 | 所教课程 | 登录说明 |\n| --- | --- | --- | --- | --- |\n");
  StringBuilder students=new StringBuilder("# 学生登录账号与口令\n\n"+intro+"学号与登录账号可能不同，请使用“登录账号”列。学生登录成功后进入“我的课程与成绩”，可从侧栏切换其他页面；如需主动改密，新口令至少8位，同时包含字母和数字。\n\n| 姓名 | 当前班级 | 学号 | 登录账号 | 口令 | 已加入课程数 | 登录说明 |\n| --- | --- | --- | --- | --- | --- | --- |\n");
  int teacherCount=0,studentCount=0,unknown=0;
  try(var c=DBUtil.getConnection();var p=c.prepareStatement("SELECT a.id,a.role,a.display_name,a.login_name,a.password_hash,a.must_change_pwd,s.student_no,cl.name class_name,(SELECT COUNT(*) FROM course_member cm WHERE cm.student_id=a.id) course_count,(SELECT GROUP_CONCAT(co.name ORDER BY co.id SEPARATOR '、') FROM course co WHERE co.teacher_id=a.id) courses FROM account a LEFT JOIN student s ON s.account_id=a.id LEFT JOIN clazz cl ON cl.id=s.class_id ORDER BY a.role,cl.id,s.student_no,a.id");var r=p.executeQuery()){
   while(r.next()){
    String role=r.getString("role"),login=r.getString("login_name"),candidate=known.getOrDefault(login,initial);
    boolean verified=PasswordUtil.matches(candidate,r.getString("password_hash"));String password=verified?candidate:"未留存明文（使用本人当前口令）";
    if(!verified)unknown++;
    String instruction=r.getBoolean("must_change_pwd")?"首次登录后须修改口令":"可直接进入系统";
    if(!verified)instruction="现有口令不可从哈希还原；本次未重置";
    if(role.equals("teacher")){teacherCount++;teachers.append("| ").append(cell(r.getString("display_name"))).append(" | ").append(cell(login)).append(" | ").append(cell(password)).append(" | ").append(cell(r.getString("courses"))).append(" | ").append(instruction).append(" |\n");}
    else if(role.equals("student")){studentCount++;students.append("| ").append(cell(r.getString("display_name"))).append(" | ").append(cell(r.getString("class_name"))).append(" | ").append(cell(r.getString("student_no"))).append(" | ").append(cell(login)).append(" | ").append(cell(password)).append(" | ").append(r.getInt("course_count")).append(" | ").append(instruction).append(" |\n");}
   }
  }finally{DBUtil.shutdown();}
  String note="\n表内列出的口令均已与当前数据库哈希核对；没有输出密码哈希。未留存明文的账号不会填入猜测口令，导出操作本身不修改任何账号口令。账号修改口令后，本文件不会自动更新。\n";
  Path teacherFile=dir.resolve("教师登录账号.md"),studentFile=dir.resolve("学生登录账号.md");
  Files.writeString(teacherFile,teachers+"\n教师共 "+teacherCount+" 人。\n"+note,StandardCharsets.UTF_8,StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING);
  Files.writeString(studentFile,students+"\n学生共 "+studentCount+" 人。\n"+note,StandardCharsets.UTF_8,StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING);
  if(Files.readString(teacherFile).isBlank()||Files.readString(studentFile).isBlank())throw new IllegalStateException("Export failed");
  Path ignore=Path.of(".gitignore");String old=Files.readString(ignore);if(!old.lines().anyMatch(line->line.trim().equals("/登录资料/")))Files.writeString(ignore,old+"\n# 本地登录账号与口令资料\n/登录资料/\n",StandardCharsets.UTF_8);
  System.out.println("Files saved and reread. Teachers="+teacherCount+", students="+studentCount+", unknownPasswords="+unknown+". No account or password changes.");
 }
}

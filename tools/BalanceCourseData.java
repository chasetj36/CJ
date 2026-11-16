package com.chasetj36.gradekeeper.service;

import com.chasetj36.gradekeeper.dao.*;
import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.*;
import com.google.gson.GsonBuilder;
import java.lang.reflect.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;

/** Add existing students through normal membership rules; never unlock or publish grades. */
public class BalanceCourseData {
  static List<Map<String,Object>> query(Connection c,String sql)throws Exception {
    var out=new ArrayList<Map<String,Object>>();
    try(var s=c.createStatement();var r=s.executeQuery(sql)){
      while(r.next()){var row=new LinkedHashMap<String,Object>();for(int i=1;i<=r.getMetaData().getColumnCount();i++)row.put(r.getMetaData().getColumnLabel(i),r.getString(i));out.add(row);}
    }
    return out;
  }
  static final Map<String,String> PRESERVE=Map.ofEntries(
    Map.entry("grades","SELECT id,sheet_id,student_id,score,published_score,updated_by FROM grade ORDER BY id"),
    Map.entry("members","SELECT * FROM course_member ORDER BY id"),
    Map.entry("publications","SELECT * FROM grade_publication ORDER BY id"),
    Map.entry("confirmedSheets","SELECT * FROM grade_sheet WHERE status='confirmed' ORDER BY id"),
    Map.entry("students","SELECT * FROM student ORDER BY account_id"),
    Map.entry("accounts","SELECT id,login_name,display_name,role,must_change_pwd FROM account ORDER BY id"),
    Map.entry("courses","SELECT * FROM course ORDER BY id"),
    Map.entry("reviews","SELECT * FROM grade_review ORDER BY id"),
    Map.entry("notifications","SELECT * FROM notification ORDER BY id"),
    Map.entry("logs","SELECT * FROM change_log ORDER BY id")
  );
  static final String DISTRIBUTION="SELECT c.id,c.code,COUNT(cm.student_id) students,COUNT(DISTINCT cm.class_snapshot_id) classes FROM course c LEFT JOIN course_member cm ON cm.course_id=c.id GROUP BY c.id ORDER BY c.id";
  public static void main(String[] args)throws Exception {
    boolean apply=args.length==1&&args[0].equals("--apply");
    var gson=new GsonBuilder().setPrettyPrinting().create();
    try(var physical=DBUtil.getConnection()){
      if(!apply){System.out.println(gson.toJson(query(physical,DISTRIBUTION)));return;}
      physical.setAutoCommit(false);
      var before=new LinkedHashMap<String,List<Map<String,Object>>>();
      for(var e:PRESERVE.entrySet())before.put(e.getKey(),query(physical,e.getValue()));
      var beforeDist=query(physical,DISTRIBUTION);
      Files.writeString(Path.of("target/course-balance-before-"+System.currentTimeMillis()+".json"),gson.toJson(Map.of("distribution",beforeDist,"preservedRecords",before)),StandardOpenOption.CREATE_NEW);
      Savepoint[] point={physical.setSavepoint()};
      Connection borrowed=(Connection)Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class<?>[]{Connection.class},(p,m,a)->{
        switch(m.getName()){
          case "close":case "commit":return null;
          case "rollback":physical.rollback(point[0]);return null;
          case "setAutoCommit":if(Boolean.FALSE.equals(a[0]))point[0]=physical.setSavepoint();return null;
          default:try{return m.invoke(physical,a);}catch(InvocationTargetException e){throw e.getCause();}
        }
      });
      try {
        var courses=new CourseService(new CourseDao(),()->borrowed);
        var sheets=new SheetService(new GradeSheetDao(),()->borrowed);
        var results=new ArrayList<Map<String,Object>>();int createdSheets=0; int repairedRows=0;
        var targets=query(physical,"SELECT id,teacher_id,code FROM course WHERE code IN ('JAVA-WEB','DB-PRIN','DATA-STR','NET-SEC','HTML5','PYTHON','SITUATION-POLICY','INNOVATION-APP') ORDER BY id");
        if(targets.size()!=8)throw new IllegalStateException("Expected the eight reviewed courses");
        for(var course:targets){
          long id=Long.parseLong((String)course.get("id")),teacher=Long.parseLong((String)course.get("teacher_id"));
          var form=new CourseMembersForm();form.setClassIds(List.of(1L,2L,3L));
          results.add(courses.joinMembers(teacher,id,form));
          for(var group:query(physical,"SELECT DISTINCT cm.class_snapshot_id FROM course_member cm LEFT JOIN grade_sheet gs ON gs.course_id=cm.course_id AND gs.class_id=cm.class_snapshot_id WHERE cm.course_id="+id+" AND gs.id IS NULL")){
            sheets.createSheet(teacher,id,Long.parseLong((String)group.get("class_snapshot_id")));createdSheets++;
          }
        }
        for(var row:query(physical,"SELECT course_id,class_id FROM grade_sheet WHERE status='draft' ORDER BY id")){
          repairedRows+=new CourseDao().syncDraftGradeRows(physical,Long.parseLong((String)row.get("course_id")),Long.parseLong((String)row.get("class_id")));
        }
        for(var e:PRESERVE.entrySet()){
          var after=query(physical,e.getValue());
          if(!after.containsAll(before.get(e.getKey())))throw new IllegalStateException("Existing records changed: "+e.getKey());
          if(!List.of("grades","members").contains(e.getKey())&&after.size()!=before.get(e.getKey()).size())throw new IllegalStateException("Unexpected new records: "+e.getKey());
        }
        var afterDist=query(physical,DISTRIBUTION);
        physical.commit();
        Files.writeString(Path.of("target/course-balance-repair-results.json"),gson.toJson(Map.of("before",beforeDist,"after",afterDist,"joins",results,"createdDraftSheets",createdSheets,"repairedRows",repairedRows,"existingRecordsPreserved",true)));
        System.out.println(gson.toJson(Map.of("after",afterDist,"createdDraftSheets",createdSheets,"existingRecordsPreserved",true)));
      } catch(Exception e){physical.rollback();throw e;}
    } finally {DBUtil.shutdown();}
  }
}

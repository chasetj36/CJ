package com.chasetj36.gradekeeper.dao;

import com.chasetj36.gradekeeper.db.DBUtil;
import java.sql.*;
import java.util.*;

/** Teacher-owned activity only; score values are deliberately excluded. */
public class DashboardInsightsDao {
    interface Connections { Connection open() throws SQLException; }
    private final Connections connections;
    public DashboardInsightsDao() { this(DBUtil::getConnection); }
    DashboardInsightsDao(Connections connections) { this.connections=connections; }

    public Map<String,Object> load(long teacherId) {
        try (Connection c=connections.open()) {
            c.setReadOnly(true);
            try {
                Map<String,Object> out=new LinkedHashMap<>();
                out.put("recent", query(c,
                    "SELECT MAX(l.id) AS id,l.course_id AS courseId,l.class_id AS classId,c.code,c.name AS courseName,"
                    + "cl.name AS className,l.action,a.display_name AS operatorName,"
                    + "DATE_FORMAT(MAX(l.created_at),'%Y-%m-%d %H:%i') AS occurredAt,COUNT(*) AS changeCount "
                    + "FROM change_log l JOIN course c ON c.id=l.course_id "
                    + "LEFT JOIN clazz cl ON cl.id=l.class_id LEFT JOIN account a ON a.id=l.operator_id "
                    + "WHERE c.teacher_id=? GROUP BY l.batch_id,l.course_id,l.class_id,l.action,l.operator_id,"
                    + "c.code,c.name,cl.name,a.display_name "
                    + "ORDER BY MAX(l.created_at) DESC,MAX(l.id) DESC LIMIT 5", teacherId));
                // Separate count from list to avoid presenting the first five as the total backlog.
                out.put("pendingReviewCount", query(c,
                    "SELECT COUNT(*) AS count FROM grade_review WHERE teacher_id=? AND status='pending'",teacherId).get(0).get("count"));
                out.put("pendingCorrectionCount", query(c,
                    "SELECT COUNT(*) AS count FROM profile_request WHERE teacher_id=? AND status='pending'",teacherId).get(0).get("count"));
                out.put("pendingReviews",query(c,
                    "SELECT id,course_id AS courseId,course_label AS courseLabel,student_name AS studentName,"
                    + "DATE_FORMAT(created_at,'%Y-%m-%d %H:%i') AS createdAt "
                    + "FROM grade_review WHERE teacher_id=? AND status='pending' ORDER BY id ASC LIMIT 3",teacherId));
                return out;
            } finally { c.setReadOnly(false); }
        } catch (SQLException error) { throw new IllegalStateException("看板动态读取失败",error); }
    }
    private List<Map<String,Object>> query(Connection c,String sql,long teacherId) throws SQLException {
        try(PreparedStatement p=c.prepareStatement(sql)){
            p.setLong(1,teacherId);
            try(ResultSet r=p.executeQuery()){
                List<Map<String,Object>> result=new ArrayList<>();
                while(r.next()){
                    Map<String,Object> row=new LinkedHashMap<>();
                    for(int i=1;i<=r.getMetaData().getColumnCount();i++)
                        row.put(r.getMetaData().getColumnLabel(i),r.getObject(i));
                    result.add(row);
                }
                return result;
            }
        }
    }
}

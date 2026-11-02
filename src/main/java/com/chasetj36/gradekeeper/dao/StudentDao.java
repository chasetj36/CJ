package com.chasetj36.gradekeeper.dao;

import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.StudentBrief;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 学生档案数据访问。
 */
public class StudentDao {

    /**
     * 按当前班级取学生，按学号排序。
     *
     * <p>这里查的是 student.class_id，也就是"学生现在在哪个班"，用于班级目录浏览。
     * 课程里的分组要看 course_member.class_snapshot_id，两者含义不同（BR05），
     * 不要拿这个查询去算课程成员。
     */
    private static final String SQL_BY_CLASS =
            "SELECT s.account_id, s.student_no, a.display_name, s.class_id, c.name AS class_name "
                    + "FROM student s "
                    + "JOIN account a ON a.id = s.account_id "
                    + "JOIN clazz c ON c.id = s.class_id "
                    + "WHERE s.class_id = ? "
                    + "ORDER BY s.student_no ASC";

    public List<StudentBrief> listByClass(long classId) {
        List<StudentBrief> result = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_BY_CLASS)) {
            ps.setLong(1, classId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    StudentBrief s = new StudentBrief();
                    s.setAccountId(rs.getLong("account_id"));
                    s.setStudentNo(rs.getString("student_no"));
                    s.setDisplayName(rs.getString("display_name"));
                    s.setClassId(rs.getLong("class_id"));
                    s.setClassName(rs.getString("class_name"));
                    result.add(s);
                }
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("按班级查询学生失败：" + classId, e);
        }
    }
}

package com.chasetj36.gradekeeper.dao;

import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.MyCourse;
import com.chasetj36.gradekeeper.model.MyProfile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 学生端只读数据：我的课程与成绩、本人档案。
 *
 * <p>与教师端 DAO 分开，是为了让"学生能看到什么"这件事集中在一处。
 * 教师端那些统计口径（人数、平均分、及格人数）在这里一个字都不出现，
 * 以后要给某个字段加限制，也只需要看这一个文件。
 */
public class MyDao {
    public interface ConnectionProvider { Connection open() throws SQLException; }
    private final ConnectionProvider connections;
    public MyDao() { this(DBUtil::getConnection); }
    public MyDao(ConnectionProvider connections) { this.connections=connections; }

    /**
     * 我加入的课程，一门课一行。
     *
     * <p>三处连接都有讲究：
     * <ul>
     *   <li>班级取 {@code cm.class_snapshot_id}，不是 {@code student.class_id}——
     *       学生转班后，已加入课程仍按加入时的班显示（BR05）；</li>
     *   <li>成绩单用左连接：分组可能还没建单，那时这门课就是"未公布"；</li>
     *   <li>分数取 {@code published_score} 而不是 {@code score}——
     *       教师解锁改分但没重新确认时，学生仍应看到上次公布的成绩（BR19）。</li>
     * </ul>
     */
    private static final String SQL_MY_COURSES =
            "SELECT c.id AS course_id, c.code, c.name, c.decimal_places, "
                    + "(SELECT r.status FROM grade_review r WHERE r.course_id=c.id AND r.student_id=cm.student_id ORDER BY r.id DESC LIMIT 1) AS review_status, "
                    + "COALESCE((SELECT p.decimal_places FROM grade_publication p WHERE p.sheet_id=gs.id AND p.student_id=cm.student_id ORDER BY p.id DESC LIMIT 1),c.decimal_places) AS display_decimals, "
                    + "       t.display_name AS teacher_name, cl.name AS class_name, "
                    + "       DATE_FORMAT(cm.joined_at, '%Y-%m-%d') AS joined_at, "
                    + "       DATE_FORMAT(gs.confirmed_at, '%Y-%m-%d') AS published_at, "
                    + "       g.published_score "
                    + "FROM course_member cm "
                    + "JOIN course c    ON c.id = cm.course_id "
                    + "JOIN account t   ON t.id = c.teacher_id "
                    + "JOIN clazz cl    ON cl.id = cm.class_snapshot_id "
                    + "LEFT JOIN grade_sheet gs ON gs.course_id = cm.course_id "
                    + "                        AND gs.class_id = cm.class_snapshot_id "
                    + "LEFT JOIN grade g ON g.sheet_id = gs.id AND g.student_id = cm.student_id "
                    + "WHERE cm.student_id = ? "
                    + "ORDER BY cm.joined_at ASC, c.code ASC";

    /**
     * 本人档案。这里的班级是"现在在哪个班"，与课程分组的快照班级不同，故意取 student.class_id。
     */
    private static final String SQL_PROFILE =
            "SELECT s.student_no, a.display_name, a.login_name, cl.name AS class_name, s.gender,s.phone,s.email,s.contact_version, DATE_FORMAT(s.contact_updated_at,'%Y-%m-%d %H:%i:%s') AS contact_updated_at "
                    + "FROM student s "
                    + "JOIN account a ON a.id = s.account_id "
                    + "JOIN clazz cl  ON cl.id = s.class_id "
                    + "WHERE s.account_id = ?";

    public List<MyCourse> listCourses(long studentId) {
        List<MyCourse> result = new ArrayList<>();
        try (Connection conn = connections.open();
             PreparedStatement ps = conn.prepareStatement(SQL_MY_COURSES)) {
            ps.setLong(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MyCourse c = new MyCourse();
                    c.setCourseId(rs.getLong("course_id"));
                    c.setCode(rs.getString("code"));
                    c.setName(rs.getString("name"));
                    c.setTeacher(rs.getString("teacher_name"));
                    c.setClassName(rs.getString("class_name"));
                    c.setJoinedAt(rs.getString("joined_at"));
                    c.setReviewStatus(rs.getString("review_status"));

                    String publishedAt = rs.getString("published_at");
                    BigDecimal published = rs.getBigDecimal("published_score");
                    // 两个条件都要：确认时间是"曾经公布过"，冻结分数是"这个人有分"。
                    // 只认其中一个，都会出现"已公布但没有分数"的界面。
                    if (publishedAt != null && published != null) {
                        c.setPublished(true);
                        c.setPublishedAt(publishedAt);
                        c.setScore(format(published, rs.getInt("display_decimals")));
                    }
                    result.add(c);
                }
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("查询学生课程失败：" + studentId, e);
        }
    }

    /** @return 学生档案，不存在返回 null */
    public MyProfile profile(long studentId) {
        try (Connection conn = connections.open();
             PreparedStatement ps = conn.prepareStatement(SQL_PROFILE)) {
            ps.setLong(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                MyProfile p = new MyProfile();
                p.setStudentNo(rs.getString("student_no"));
                p.setName(rs.getString("display_name"));
                p.setClassName(rs.getString("class_name"));
                p.setLoginName(rs.getString("login_name"));
                p.setGender(rs.getString("gender"));p.setPhone(rs.getString("phone"));p.setEmail(rs.getString("email"));
                p.setContactVersion(rs.getInt("contact_version"));p.setContactUpdatedAt(rs.getString("contact_updated_at"));
                return p;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询学生档案失败：" + studentId, e);
        }
    }

    /**
     * 按课程的录分口径补足小数位。
     *
     * <p>库里是 DECIMAL(6,2)，0 分读出来是 0.00；0 位小数的课程应该显示 0，
     * 1 位的显示 0.0。0 分必须照常显示，不能当成空（BR08）。
     */
    private String format(BigDecimal value, int decimalPlaces) {
        return value.setScale(decimalPlaces, RoundingMode.HALF_UP).toPlainString();
    }
}

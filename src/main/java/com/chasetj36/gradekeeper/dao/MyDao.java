package com.chasetj36.gradekeeper.dao;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.ClassLeaderboard;
import com.chasetj36.gradekeeper.model.MyCourse;
import com.chasetj36.gradekeeper.model.MyProfile;
import com.chasetj36.gradekeeper.model.StudentPublication;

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
     *       教师解锁改分但没重新确认时，学生仍应看到上次公布的成绩（BR19）。
     *       分项与显示精度同取该学生在该成绩单的最近公布快照。</li>
     * </ul>
     */
    private static final String SQL_MY_COURSES =
            "SELECT c.id AS course_id, c.code, c.name, c.term_code, "
                    + "(SELECT r.status FROM grade_review r WHERE r.course_id=c.id AND r.student_id=cm.student_id ORDER BY r.id DESC LIMIT 1) AS review_status, "
                    + "COALESCE(effective.exam_decimals, pub.decimal_places, c.decimal_places) AS display_decimals, "
                    + "       pub.usual_score, pub.exam_score, pub.usual_weight, pub.component_detail, "
                    + "       t.display_name AS teacher_name, cl.name AS class_name, "
                    + "       DATE_FORMAT(cm.joined_at, '%Y-%m-%d') AS joined_at, "
                    + "       DATE_FORMAT(COALESCE(effective.exam_published_at, gs.confirmed_at), '%Y-%m-%d') AS published_at, "
                    + "       TIME_FORMAT(COALESCE(effective.exam_published_at, gs.confirmed_at), '%H:%i:%s') AS published_time, "
                    + "       effective.score AS published_score, effective.exam_source, gs.leaderboard_visible, "
                    + "       ranking.participants, ranking.higher_scores, ranking.equal_scores "
                    + "FROM course_member cm "
                    + "JOIN course c    ON c.id = cm.course_id "
                    + "JOIN account t   ON t.id = c.teacher_id "
                    + "JOIN clazz cl    ON cl.id = cm.class_snapshot_id "
                    + "LEFT JOIN grade_sheet gs ON gs.course_id = cm.course_id "
                    + "                        AND gs.class_id = cm.class_snapshot_id "
                    + "LEFT JOIN grade_effective effective ON effective.sheet_id = gs.id AND effective.student_id = cm.student_id "
                    + "LEFT JOIN LATERAL ("
                    + "  SELECT p.decimal_places, p.usual_score, p.exam_score, p.usual_weight, p.component_detail "
                    + "  FROM grade_publication p "
                    + "  WHERE p.student_id = cm.student_id AND p.course_id = cm.course_id AND p.sheet_id = gs.id "
                    + "  ORDER BY p.id DESC LIMIT 1 "
                    + ") pub ON effective.decision_id IS NULL AND effective.score IS NOT NULL AND gs.confirmed_at IS NOT NULL "
                    + "LEFT JOIN LATERAL ("
                    + "  SELECT COUNT(*) AS participants,"
                    + "    COUNT(CASE WHEN peer.score > effective.score THEN 1 END) AS higher_scores,"
                    + "    COUNT(CASE WHEN peer.score = effective.score THEN 1 END) AS equal_scores "
                    + "  FROM grade_effective peer "
                    + "  JOIN course_member pm ON pm.student_id = peer.student_id AND pm.course_id = gs.course_id "
                    + "                       AND pm.class_snapshot_id = gs.class_id "
                    + "  WHERE peer.sheet_id = gs.id AND peer.score IS NOT NULL "
                    + ") ranking ON effective.score IS NOT NULL AND gs.confirmed_at IS NOT NULL "
                    + "WHERE cm.student_id = ? "
                    + "ORDER BY cm.joined_at ASC, c.code ASC, c.id ASC";

    /** Membership, publication and teacher opt-in are checked in the same read as the named results. */
    private static final String SQL_CLASS_LEADERBOARD = """
            SELECT c.name AS course_name, cl.name AS class_name, a.display_name, g.score AS published_score,
                   g.student_id = cm.student_id AS own_result,
                   RANK() OVER (ORDER BY g.score DESC) AS rank_position,
                   COUNT(*) OVER (PARTITION BY g.score) > 1 AS is_tied,
                   COALESCE(g.exam_decimals, (SELECT p.decimal_places FROM grade_publication p
                             WHERE p.sheet_id = gs.id AND p.student_id = g.student_id
                             ORDER BY p.id DESC LIMIT 1), c.decimal_places) AS display_decimals
            FROM course_member cm
            JOIN course c ON c.id = cm.course_id
            JOIN grade_sheet gs ON gs.course_id = cm.course_id AND gs.class_id = cm.class_snapshot_id
            JOIN clazz cl ON cl.id = gs.class_id
            JOIN grade_effective own ON own.sheet_id = gs.id AND own.student_id = cm.student_id
            JOIN grade_effective g ON g.sheet_id = gs.id
            JOIN course_member peer ON peer.course_id = cm.course_id AND peer.class_snapshot_id = cm.class_snapshot_id
                                   AND peer.student_id = g.student_id
            JOIN account a ON a.id = g.student_id
            WHERE cm.student_id = ? AND cm.course_id = ? AND gs.leaderboard_visible = TRUE
              AND gs.confirmed_at IS NOT NULL AND own.score IS NOT NULL AND g.score IS NOT NULL
            ORDER BY g.score DESC, g.student_id ASC
            """;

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
        try (Connection conn = connections.open()) {
            return listCourses(conn, studentId);
        } catch (SQLException e) {
            throw new IllegalStateException("读取学生成绩失败", e);
        }
    }

    public static List<MyCourse> listCourses(Connection conn, long studentId) {
        List<MyCourse> result = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(SQL_MY_COURSES)) {
            ps.setLong(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MyCourse c = new MyCourse();
                    c.setCourseId(rs.getLong("course_id"));
                    c.setCode(rs.getString("code"));
                    c.setName(rs.getString("name"));
                    c.setTermCode(rs.getString("term_code"));
                    c.setTeacher(rs.getString("teacher_name"));
                    c.setClassName(rs.getString("class_name"));
                    c.setJoinedAt(rs.getString("joined_at"));
                    c.setReviewStatus(rs.getString("review_status"));

                    String publishedAt = rs.getString("published_at");
                    BigDecimal published = rs.getBigDecimal("published_score");
                    // 两个条件都要：确认时间是"曾经公布过"，冻结分数是"这个人有分"。
                    // 只认其中一个，都会出现"已公布但没有分数"的界面。
                    String source = rs.getString("exam_source");
                    if (publishedAt != null && (published != null || source != null)) {
                        c.setPublished(true);
                        c.setPublishedAt(publishedAt);
                        c.setPublishedTime(rs.getString("published_time"));
                        c.setExamSource(source);
                        if (published != null) c.setScore(format(published, rs.getInt("display_decimals")));
                        if (source == null) c.setComponents(GradeSheetDao.readComponents(rs));
                        int participants = rs.getInt("participants");
                        if (participants > 0) {
                            c.setClassRank(new MyCourse.ClassRank(rs.getInt("higher_scores") + 1, participants,
                                    rs.getInt("equal_scores") > 1, rs.getBoolean("leaderboard_visible")));
                        }
                    }
                    result.add(c);
                }
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("查询学生课程失败：" + studentId, e);
        }
    }

    public ClassLeaderboard classLeaderboard(long studentId, long courseId) {
        try (Connection conn = connections.open();
             PreparedStatement ps = conn.prepareStatement(SQL_CLASS_LEADERBOARD)) {
            ps.setLong(1, studentId);
            ps.setLong(2, courseId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw ApiException.forbidden("LEADERBOARD_UNAVAILABLE", "班级成绩榜未开放或不可查看");
                }
                String courseName = rs.getString("course_name");
                String className = rs.getString("class_name");
                List<ClassLeaderboard.Row> rows = new ArrayList<>();
                do {
                    rows.add(new ClassLeaderboard.Row(rs.getInt("rank_position"), rs.getBoolean("is_tied"),
                            rs.getString("display_name"), format(rs.getBigDecimal("published_score"),
                            rs.getInt("display_decimals")), rs.getBoolean("own_result")));
                } while (rs.next());
                return new ClassLeaderboard(courseName, className, rows);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("读取班级成绩榜失败", e);
        }
    }

    /** 已加入的课程还没有正式公布时，返回空历史。 */
    public static List<StudentPublication> listPublications(Connection conn, long studentId, long courseId)
            throws SQLException {
        String sql = """
                SELECT p.id, p.score, p.decimal_places, p.note, p.source, p.teacher_name,
                       p.usual_score, p.exam_score, p.usual_weight, p.component_detail,
                       DATE_FORMAT(p.published_at, '%Y-%m-%d %H:%i:%s') AS published_at
                FROM course_member cm
                LEFT JOIN grade_publication p ON p.student_id = cm.student_id AND p.course_id = cm.course_id
                WHERE cm.student_id = ? AND cm.course_id = ?
                ORDER BY p.id DESC
                """;
        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            statement.setLong(1, studentId);
            statement.setLong(2, courseId);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw ApiException.forbidden("只能查看本人已加入课程的公布记录");
                }

                List<StudentPublication> history = new ArrayList<>();
                do {
                    long id = rows.getLong("id");
                    if (!rows.wasNull()) {
                        history.add(new StudentPublication(id, rows.getBigDecimal("score"),
                                rows.getInt("decimal_places"), rows.getString("note"), rows.getString("source"),
                                rows.getString("teacher_name"), rows.getString("published_at"),
                                GradeSheetDao.readComponents(rows)));
                    }
                } while (rows.next());
                return history;
            }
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
    private static String format(BigDecimal value, int decimalPlaces) {
        return value.setScale(decimalPlaces, RoundingMode.HALF_UP).toPlainString();
    }
}

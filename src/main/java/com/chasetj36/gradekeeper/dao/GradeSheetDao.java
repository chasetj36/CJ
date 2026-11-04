package com.chasetj36.gradekeeper.dao;

import com.chasetj36.gradekeeper.model.GradeRow;
import com.chasetj36.gradekeeper.model.SheetState;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 成绩单的数据访问，只负责 SQL，不含业务判断。
 *
 * <p>这里的每个方法都要求传入同一个 {@link Connection}：暂存与确认必须在
 * 一个事务里完成，DAO 自己开连接会让"加锁—改分—记日志—重算汇总"散到不同事务里，
 * 中途失败就会留下部分写入的半张单。
 */
public class GradeSheetDao {

    /**
     * 取成绩单并加行锁。
     *
     * <p>锁的是成绩单这一行，不是课程：同一门课的其他班可以并行录分，
     * 只有同一张单的并发保存才会互相排队。这也和 BR12"只锁本班"的说法一致。
     */
    private static final String SQL_LOCK_SHEET =
            "SELECT gs.id, gs.course_id, gs.class_id, gs.status, gs.version, "
                    + "       c.teacher_id, c.name AS course_name, c.max_score, c.decimal_places "
                    + "FROM grade_sheet gs "
                    + "JOIN course c ON c.id = gs.course_id "
                    + "WHERE gs.id = ? FOR UPDATE";

    /** 该分组的成员；用于校验提交的行确实属于这张单的人，防止构造请求改到别班学生 */
    private static final String SQL_MEMBERS =
            "SELECT cm.student_id, s.student_no, a.display_name "
                    + "FROM course_member cm "
                    + "JOIN student s ON s.account_id = cm.student_id "
                    + "JOIN account a ON a.id = cm.student_id "
                    + "WHERE cm.course_id = ? AND cm.class_snapshot_id = ? "
                    + "ORDER BY s.student_no ASC";

    private static final String SQL_SCORES =
            "SELECT student_id, score FROM grade WHERE sheet_id = ?";

    /** 乐观锁：版本号对不上就一行都不改，影响行数 0 即被别人抢先 */
    private static final String SQL_TOUCH_VERSION =
            "UPDATE grade_sheet SET version = version + 1 WHERE id = ? AND version = ?";

    private static final String SQL_CONFIRM =
            "UPDATE grade_sheet "
                    + "SET status = 'confirmed', confirmed_by = ?, confirmed_at = NOW(), version = version + 1 "
                    + "WHERE id = ? AND version = ?";

    /**
     * 成绩行可能不存在（成绩单建好但还没为某人写过），
     * 用 upsert 一步处理"新增"和"改分"，不必先查再分支。
     */
    private static final String SQL_UPSERT_GRADE =
            "INSERT INTO grade (sheet_id, student_id, score, updated_by) VALUES (?, ?, ?, ?) "
                    + "ON DUPLICATE KEY UPDATE score = VALUES(score), updated_by = VALUES(updated_by)";

    private static final String SQL_INSERT_LOG =
            "INSERT INTO change_log (course_id, class_id, sheet_id, batch_id, operator_id, action, "
                    + "target_student_id, old_value, new_value, reason) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    /** 汇总表是缓存，只能通过存储过程从明细重算，不能直接写 */
    private static final String SQL_REFRESH_SUMMARY = "{CALL sp_refresh_grade_summary(?)}";

    private static final String SQL_STATE_HEAD =
            "SELECT id, status, version FROM grade_sheet WHERE id = ?";

    private static final String SQL_STATE_ROWS =
            "SELECT g.student_id, s.student_no, a.display_name, g.score "
                    + "FROM grade g "
                    + "JOIN student s ON s.account_id = g.student_id "
                    + "JOIN account a ON a.id = g.student_id "
                    + "WHERE g.sheet_id = ? "
                    + "ORDER BY s.student_no ASC";

    /** 成绩单的表头信息 + 课程口径，业务判断要用 */
    public static final class Header {

        private long sheetId;
        private long courseId;
        private long classId;
        private String status;
        private int version;
        private long teacherId;
        private String courseName;
        private BigDecimal maxScore;
        private int decimalPlaces;

        public long getSheetId() {
            return sheetId;
        }

        public long getCourseId() {
            return courseId;
        }

        public long getClassId() {
            return classId;
        }

        public String getStatus() {
            return status;
        }

        public int getVersion() {
            return version;
        }

        public long getTeacherId() {
            return teacherId;
        }

        public String getCourseName() {
            return courseName;
        }

        public BigDecimal getMaxScore() {
            return maxScore;
        }

        public int getDecimalPlaces() {
            return decimalPlaces;
        }
    }

    /** 分组内的一名成员 */
    public static final class Member {

        private final long studentId;
        private final String studentNo;
        private final String displayName;

        Member(long studentId, String studentNo, String displayName) {
            this.studentId = studentId;
            this.studentNo = studentNo;
            this.displayName = displayName;
        }

        public long getStudentId() {
            return studentId;
        }

        public String getStudentNo() {
            return studentNo;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    /**
     * 加锁读取成绩单。
     *
     * @return 不存在返回 null
     */
    public Header lockHeader(Connection conn, long sheetId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_LOCK_SHEET)) {
            ps.setLong(1, sheetId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Header h = new Header();
                h.sheetId = rs.getLong("id");
                h.courseId = rs.getLong("course_id");
                h.classId = rs.getLong("class_id");
                h.status = rs.getString("status");
                h.version = rs.getInt("version");
                h.teacherId = rs.getLong("teacher_id");
                h.courseName = rs.getString("course_name");
                h.maxScore = rs.getBigDecimal("max_score");
                h.decimalPlaces = rs.getInt("decimal_places");
                return h;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("读取成绩单失败：" + sheetId, e);
        }
    }

    /** 按学号有序的成员表，id 为键 */
    public Map<Long, Member> members(Connection conn, long courseId, long classId) {
        Map<Long, Member> result = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(SQL_MEMBERS)) {
            ps.setLong(1, courseId);
            ps.setLong(2, classId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Member m = new Member(rs.getLong("student_id"),
                            rs.getString("student_no"), rs.getString("display_name"));
                    result.put(m.getStudentId(), m);
                }
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("查询课程成员失败：" + courseId + "/" + classId, e);
        }
    }

    /** 当前库里已保存的分数，用于算出这一笔改了哪些人 */
    public Map<Long, BigDecimal> scores(Connection conn, long sheetId) {
        Map<Long, BigDecimal> result = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(SQL_SCORES)) {
            ps.setLong(1, sheetId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.put(rs.getLong("student_id"), rs.getBigDecimal("score"));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("查询成绩明细失败：" + sheetId, e);
        }
    }

    /**
     * 版本加一，返回影响行数。
     *
     * @return 0 表示版本已被别人改过，调用方应整笔回滚
     */
    public int touchVersion(Connection conn, long sheetId, int version) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_TOUCH_VERSION)) {
            ps.setLong(1, sheetId);
            ps.setInt(2, version);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("更新成绩单版本失败：" + sheetId, e);
        }
    }

    /** 置为已确认并加版本，返回影响行数（0 表示版本过期） */
    public int confirm(Connection conn, long sheetId, int version, long operatorId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_CONFIRM)) {
            ps.setLong(1, operatorId);
            ps.setLong(2, sheetId);
            ps.setInt(3, version);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("确认成绩单失败：" + sheetId, e);
        }
    }

    public void upsertGrade(Connection conn, long sheetId, long studentId, BigDecimal score, long operatorId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_UPSERT_GRADE)) {
            ps.setLong(1, sheetId);
            ps.setLong(2, studentId);
            if (score == null) {
                ps.setNull(3, java.sql.Types.DECIMAL);
            } else {
                ps.setBigDecimal(3, score);
            }
            ps.setLong(4, operatorId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("写入成绩失败：" + sheetId + "/" + studentId, e);
        }
    }

    public void log(Connection conn, long courseId, long classId, long sheetId, String batchId,
                    long operatorId, String action, Long targetStudentId,
                    String oldValue, String newValue, String reason) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT_LOG)) {
            ps.setLong(1, courseId);
            ps.setLong(2, classId);
            ps.setLong(3, sheetId);
            ps.setString(4, batchId);
            ps.setLong(5, operatorId);
            ps.setString(6, action);
            if (targetStudentId == null) {
                ps.setNull(7, java.sql.Types.BIGINT);
            } else {
                ps.setLong(7, targetStudentId);
            }
            ps.setString(8, oldValue);
            ps.setString(9, newValue);
            ps.setString(10, reason);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("写入变更历史失败：" + sheetId, e);
        }
    }

    /**
     * 重算这张单的汇总。
     *
     * <p>必须和明细写入在同一个事务里：先写明细再刷汇总，中途失败一起回滚，
     * 汇总表就不会停留在"明细已改、统计没改"的中间态。
     */
    public void refreshSummary(Connection conn, long sheetId) {
        try (CallableStatement cs = conn.prepareCall(SQL_REFRESH_SUMMARY)) {
            cs.setLong(1, sheetId);
            cs.execute();
        } catch (SQLException e) {
            throw new IllegalStateException("重算成绩汇总失败：" + sheetId, e);
        }
    }

    /** 保存后的最新状态，直接回给前端重绘 */
    public SheetState loadState(Connection conn, long sheetId) {
        SheetState state = new SheetState();
        state.setSheetId(sheetId);
        try {
            try (PreparedStatement ps = conn.prepareStatement(SQL_STATE_HEAD)) {
                ps.setLong(1, sheetId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        state.setStatus(rs.getString("status"));
                        state.setVersion(rs.getInt("version"));
                    }
                }
            }

            List<GradeRow> rows = new ArrayList<>();
            int entered = 0;
            try (PreparedStatement ps = conn.prepareStatement(SQL_STATE_ROWS)) {
                ps.setLong(1, sheetId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        GradeRow row = new GradeRow();
                        row.setStudentId(rs.getLong("student_id"));
                        row.setStudentNo(rs.getString("student_no"));
                        row.setDisplayName(rs.getString("display_name"));
                        row.setScore(rs.getBigDecimal("score"));
                        if (row.getScore() != null) {
                            entered++;
                        }
                        rows.add(row);
                    }
                }
            }
            state.setRows(rows);
            state.setMemberCount(rows.size());
            state.setEnteredCount(entered);
            return state;
        } catch (SQLException e) {
            throw new IllegalStateException("读取成绩单状态失败：" + sheetId, e);
        }
    }
}

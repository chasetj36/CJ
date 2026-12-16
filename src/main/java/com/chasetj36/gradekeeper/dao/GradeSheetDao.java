package com.chasetj36.gradekeeper.dao;

import com.chasetj36.gradekeeper.model.ChangeEntry;
import com.chasetj36.gradekeeper.model.GradeRow;
import com.chasetj36.gradekeeper.common.JsonUtil;
import com.chasetj36.gradekeeper.model.GradeComponents;
import com.chasetj36.gradekeeper.model.SheetState;
import com.chasetj36.gradekeeper.model.SheetPublications;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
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

    private static final String SQL_HEADER =
            "SELECT gs.id, gs.course_id, gs.class_id, gs.status, gs.version, gs.confirmed_at IS NOT NULL AS has_publication, "
                    + "       c.teacher_id, c.name AS course_name, c.max_score, c.decimal_places, c.usual_weight, c.component_scheme, c.registrar_id, c.entry_deadline, c.archived_at "
                    + "FROM grade_sheet gs "
                    + "JOIN course c ON c.id = gs.course_id "
                    + "WHERE gs.id = ?";

    /**
     * 取成绩单并加行锁。
     *
     * <p>锁的是成绩单这一行，不是课程：同一门课的其他班可以并行录分，
     * 只有同一张单的并发保存才会互相排队。这也和 BR12"只锁本班"的说法一致。
     *
     * <p>只读场景（查变更历史）用不带 FOR UPDATE 的 {@link #SQL_HEADER}：
     * 读历史不该把一张单锁住，否则教师一边翻历史、另一边就存不了分。
     */
    private static final String SQL_LOCK_SHEET = SQL_HEADER + " FOR UPDATE";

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
     * 解锁：把已确认的单退回草稿。
     *
     * <p>刻意<b>不清空</b> confirmed_by / confirmed_at。这两个字段记录的是
     * "最近一次确认"是谁、什么时候确认的，解锁并重新录入的这段时间里，
     * 学生端仍然要显示那次已公布的分数（BR19：解锁不提前泄露新值）。
     * 若清空，就无法区分"从未确认过"和"确认后又被解锁"，学生端只能看到空白。
     *
     * <p>条件里带 {@code status = 'confirmed'}：并发的两次解锁只有一次能成功，
     * 第二次影响行数为 0，不会把版本号白加一次。
     */
    private static final String SQL_UNLOCK =
            "UPDATE grade_sheet SET status = 'draft', version = version + 1 "
                    + "WHERE id = ? AND version = ? AND status = 'confirmed'";

    /**
     * 把当前分数冻结成"已公布分数"。
     *
     * <p>确认时调用一次，与改状态在同一个事务里。解锁不清空它：解锁只是让教师
     * 重新可编辑，学生端在重新确认前看到的还是上一次公布的分数（BR19）。
     * 少了这一步，学生端就只能读 {@code score}，教师一解锁改分，新值立刻提前泄露。
     */
    private static final String SQL_PUBLISH_SCORES =
            "UPDATE grade SET published_score = score WHERE sheet_id = ?";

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
            "SELECT gs.id, gs.status, gs.version, DATE_FORMAT(gs.confirmed_at, '%Y-%m-%d %H:%i:%s') AS confirmed_at, "
                    + "c.usual_weight FROM grade_sheet gs JOIN course c ON c.id = gs.course_id WHERE gs.id = ?";

    private static final String SQL_STATE_ROWS =
            "SELECT g.student_id, s.student_no, a.display_name, g.score, g.usual_score, g.exam_score, g.usual_weight, g.component_detail "
                    + "FROM grade g "
                    + "JOIN student s ON s.account_id = g.student_id "
                    + "JOIN account a ON a.id = g.student_id "
                    + "WHERE g.sheet_id = ? "
                    + "ORDER BY s.student_no ASC";

    /**
     * 一张单的变更历史，最新的在最上面。
     *
     * <p>排序带上 id 兜底：同一秒内可能写下多条（一次暂存改了好几个人），
     * 只按时间排会得到不稳定的顺序，刷新一次顺序就变。
     *
     * <p>target_student_id 对确认、解锁这类整单级动作是空的，所以用左连接，
     * 否则整单级的记录会被内连接直接过滤掉，历史里就再也看不到"谁确认的"。
     */
    private static final String HISTORY_SCOPE =
            "WHERE cl.course_id = ? AND (cl.sheet_id = ? "
                    + "OR (cl.sheet_id IS NULL AND cl.action = 'setting' AND cl.class_id IN (0, ?))) ";

    private static final String SQL_HISTORY =
            "SELECT cl.id, cl.action, cl.old_value, cl.new_value, cl.reason, "
                    + "       DATE_FORMAT(cl.created_at, '%Y-%m-%d %H:%i:%s') AS created_at, "
                    + "       COALESCE(op.display_name, CONCAT('账号 #', cl.operator_id)) AS operator_name, "
                    + "       s.student_no AS target_no, ta.display_name AS target_name "
                    + "FROM change_log cl "
                    + "LEFT JOIN account op ON op.id = cl.operator_id "
                    + "LEFT JOIN student s ON s.account_id = cl.target_student_id "
                    + "LEFT JOIN account ta ON ta.id = cl.target_student_id "
                    + HISTORY_SCOPE;

    private static final String SQL_HISTORY_CURSOR =
            "SELECT cl.created_at FROM change_log cl " + HISTORY_SCOPE + "AND cl.id = ?";

    private static final String HISTORY_ORDER =
            "ORDER BY cl.created_at DESC, cl.id DESC LIMIT ?";

    // ---------------------------------------------------------------- 建单

    /** 建单前的归属校验：只取教师 id，课程不存在返回空行 */
    private static final String SQL_COURSE_TEACHER =
            "SELECT teacher_id FROM course WHERE id = ?";

    /**
     * 某个班在本课程里的成员数。
     *
     * <p>用它来判断"这个班是不是本课程的分组"，顺便拿到要铺的行数。
     * 分组键必须是 {@code class_snapshot_id}：学生转班后仍留在加入时的分组（BR05）。
     */
    private static final String SQL_CLASS_MEMBER_COUNT =
            "SELECT COUNT(*) FROM course_member WHERE course_id = ? AND class_snapshot_id = ?";

    private static final String SQL_FIND_SHEET_ID =
            "SELECT id FROM grade_sheet WHERE course_id = ? AND class_id = ?";

    private static final String SQL_INSERT_SHEET =
            "INSERT INTO grade_sheet (course_id, class_id) VALUES (?, ?)";

    /**
     * 按成员铺空行，score 留 NULL。
     *
     * <p>必须先铺行再让人录入：{@code grade} 是"一人一行"的明细表，
     * 没有行就没有可更新的对象，{@code upsert} 会插入成功但汇总的 member_count
     * 只数得清已有行，人数就会少算。
     */
    private static final String SQL_SEED_GRADES =
            "INSERT INTO grade (sheet_id, student_id) "
                    + "SELECT ?, cm.student_id FROM course_member cm "
                    + "WHERE cm.course_id = ? AND cm.class_snapshot_id = ?";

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
        private boolean hasPublication;
        private int usualWeight = 40;
        private Long registrarId;
        private java.time.LocalDateTime entryDeadline;
        private java.time.LocalDateTime archivedAt;
        public Long getRegistrarId() { return registrarId; }
        public java.time.LocalDateTime getEntryDeadline() { return entryDeadline; }
        public java.time.LocalDateTime getArchivedAt() { return archivedAt; }
        private List<GradeComponents.Weight> componentScheme;
        public List<GradeComponents.Weight> getComponentScheme() { return componentScheme; }
        public int getUsualWeight() { return usualWeight; }

        public boolean hasPublication() { return hasPublication; }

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
        return readHeader(conn, SQL_LOCK_SHEET, sheetId);
    }

    /**
     * 不加锁读取成绩单，只用于只读场景（查历史时校验归属）。
     *
     * @return 不存在返回 null
     */
    public Header header(Connection conn, long sheetId) {
        return readHeader(conn, SQL_HEADER, sheetId);
    }

    public void setLeaderboardVisibility(Connection conn, long sheetId, boolean visible) {
        // Visibility is independent of the saved scores and their edit version.
        String sql = "UPDATE grade_sheet SET leaderboard_visible = ?, updated_at = updated_at WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, visible);
            ps.setLong(2, sheetId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("保存成绩榜设置失败：" + sheetId, e);
        }
    }

    private Header readHeader(Connection conn, String sql, long sheetId) {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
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
                h.hasPublication = rs.getBoolean("has_publication");
                h.usualWeight = rs.getInt("usual_weight");
                h.componentScheme = CourseDao.readComponentScheme(rs);
                h.registrarId = rs.getObject("registrar_id", Long.class);
                h.entryDeadline = rs.getObject("entry_deadline", java.time.LocalDateTime.class);
                h.archivedAt = rs.getObject("archived_at", java.time.LocalDateTime.class);
                return h;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("读取成绩单失败：" + sheetId, e);
        }
    }

    /**
     * 课程的任课教师 id。
     *
     * @return 课程不存在返回 null；存在则返回该课教师（用于回答 403 还是 404）
     */
    public Long courseTeacher(Connection conn, long courseId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_COURSE_TEACHER)) {
            ps.setLong(1, courseId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong("teacher_id") : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("读取课程归属失败：" + courseId, e);
        }
    }

    /** 某个班在本课程里的成员数，0 表示这个班不是本课程的分组 */
    public int classMemberCount(Connection conn, long courseId, long classId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_CLASS_MEMBER_COUNT)) {
            ps.setLong(1, courseId);
            ps.setLong(2, classId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("统计分组成员失败：" + courseId + "/" + classId, e);
        }
    }

    /** @return 已存在的成绩单 id，没有返回 null */
    public Long findSheetId(Connection conn, long courseId, long classId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_FIND_SHEET_ID)) {
            ps.setLong(1, courseId);
            ps.setLong(2, classId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong("id") : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询成绩单失败：" + courseId + "/" + classId, e);
        }
    }

    /**
     * 建一张空成绩单，返回自增主键。
     *
     * <p>唯一键 {@code uk_sheet(course_id, class_id)} 是最后一道防线：
     * 两个窗口同时点建单时，先到的那笔成功，后到的那笔在这里抛 SQLException
     * 由调用方回滚——业务层已经先查过一次，但并发下只有约束才算数。
     */
    public long insertSheet(Connection conn, long courseId, long classId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT_SHEET,
                java.sql.Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, courseId);
            ps.setLong(2, classId);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                throw new IllegalStateException("建单后未取得主键：" + courseId + "/" + classId);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("建立成绩单失败：" + courseId + "/" + classId, e);
        }
    }

    /**
     * 给新建的成绩单按成员铺空行。
     *
     * @return 铺了多少行，正常情况下应等于成员数
     */
    public int seedGrades(Connection conn, long sheetId, long courseId, long classId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_SEED_GRADES)) {
            ps.setLong(1, sheetId);
            ps.setLong(2, courseId);
            ps.setLong(3, classId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("初始化成绩明细失败：" + sheetId, e);
        }
    }

    /** 按学号有序的成员表，id 为键 */
    public Map<Long, Member> members(Connection conn, long courseId, long classId) {        Map<Long, Member> result = new LinkedHashMap<>();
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

    /** 退回草稿并加版本，返回影响行数（0 表示版本过期或已不是已确认态） */
    public int unlock(Connection conn, long sheetId, int version) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_UNLOCK)) {
            ps.setLong(1, sheetId);
            ps.setInt(2, version);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("解锁成绩单失败：" + sheetId, e);
        }
    }

    /** 与成绩确认同事务发送公布通知。 */
    public void recordPublication(Connection conn,long sheetId,String note) {
        try {
            com.chasetj36.gradekeeper.service.StudentExtensionService.recordPublication(conn,sheetId,note);
        } catch(SQLException e) { throw new IllegalStateException("公布记录写入失败",e); }
    }

    public void notifyPublication(Connection conn, long sheetId) {
        try {
            com.chasetj36.gradekeeper.service.CommunicationService.notifyPublication(conn, sheetId);
        } catch (SQLException e) {
            throw new IllegalStateException("写入成绩公布通知失败", e);
        }
    }

    public void notifyApprovedCorrection(Connection conn, long sheetId, List<GradeCorrectionDao.Change> changes) {
        try {
            com.chasetj36.gradekeeper.service.CommunicationService.notifyApprovedCorrection(conn, sheetId, changes);
        } catch (SQLException e) {
            throw new IllegalStateException("写入成绩更正公布通知失败", e);
        }
    }

    /**
     * 冻结公布分数，返回冻结的行数。
     *
     * <p>确认成功后立刻调用，同一事务。确认前已经校验过"人人有分"，
     * 所以这里不需要处理 score 为空的成员。
     */
    public int publishScores(Connection conn, long sheetId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_PUBLISH_SCORES)) {
            ps.setLong(1, sheetId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("冻结公布分数失败：" + sheetId, e);
        }
    }

    public List<SheetPublications.Version> publicationVersions(Connection conn, long sheetId, Long before, int limit)
            throws SQLException {
        String sql = """
                SELECT COALESCE(sheet_version, 0) AS version_no, MAX(source) AS record_source,
                       DATE_FORMAT(MAX(published_at), '%Y-%m-%d %H:%i:%s') AS publication_time, COUNT(*) AS member_count
                FROM grade_publication
                WHERE sheet_id = ?
                """ + (before == null ? "" : " AND COALESCE(sheet_version, 0) < ? ")
                + " GROUP BY version_no ORDER BY version_no DESC LIMIT ?";
        List<SheetPublications.Version> result = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, sheetId);
            if (before != null) ps.setLong(2, before);
            ps.setInt(before == null ? 2 : 3, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new SheetPublications.Version(rs.getLong("version_no"), rs.getString("record_source"),
                            rs.getString("publication_time"), rs.getInt("member_count")));
                }
            }
        }
        return result;
    }

    public SheetPublications.Snapshot publication(Connection conn, long sheetId, long version) throws SQLException {
        String sql = """
                SELECT p.student_id, s.student_no, a.display_name, p.score, p.decimal_places,
                       p.usual_score, p.exam_score, p.usual_weight, p.component_detail, p.note, p.course_label, p.teacher_name, p.source,
                       DATE_FORMAT(p.published_at, '%Y-%m-%d %H:%i:%s') AS publication_time
                FROM grade_publication p
                LEFT JOIN student s ON s.account_id = p.student_id
                LEFT JOIN account a ON a.id = p.student_id
                WHERE p.sheet_id = ? AND COALESCE(p.sheet_version, 0) = ?
                ORDER BY s.student_no IS NULL, s.student_no, p.student_id, p.id
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, sheetId);
            ps.setLong(2, version);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                List<SheetPublications.Row> rows = new ArrayList<>();
                var snapshot = new SheetPublications.Snapshot(version, rs.getString("source"),
                        rs.getString("publication_time"), rs.getString("course_label"), rs.getString("teacher_name"),
                        rs.getString("note"), rows);
                do {
                    String score = rs.getBigDecimal("score").setScale(rs.getInt("decimal_places")).toPlainString();
                    rows.add(new SheetPublications.Row(rs.getLong("student_id"), rs.getString("student_no"),
                            rs.getString("display_name"), score, readComponents(rs)));
                } while (rs.next());
                return snapshot;
            }
        }
    }

    public java.util.Set<Long> examPublishedStudents(Connection conn, long sheetId) {
        var students = new java.util.HashSet<Long>();
        try (var ps = conn.prepareStatement("SELECT student_id FROM grade_effective WHERE sheet_id=? AND decision_id IS NOT NULL")) {
            ps.setLong(1,sheetId);
            try (var rows = ps.executeQuery()) {
                while (rows.next()) students.add(rows.getLong(1));
            }
            return students;
        } catch (SQLException e) {
            throw new IllegalStateException("读取教务已确认考试结果失败",e);
        }
    }

    public Map<Long, BigDecimal> publishedScores(Connection conn, long sheetId) {
        Map<Long, BigDecimal> result = new LinkedHashMap<>();
        try (var ps = conn.prepareStatement("SELECT student_id, published_score FROM grade WHERE sheet_id = ? AND published_score IS NOT NULL")) {
            ps.setLong(1, sheetId);
            try (var rows = ps.executeQuery()) {
                while (rows.next()) result.put(rows.getLong("student_id"), rows.getBigDecimal("published_score"));
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("读取已公布成绩失败", e);
        }
    }

    static GradeComponents readComponents(ResultSet rs) throws SQLException {
        String detail = rs.getString("component_detail");
        if (detail != null) {
            List<GradeComponents.Part> parts = new ArrayList<>();
            for (GradeComponents.Part part : JsonUtil.fromJson(detail, GradeComponents.Part[].class)) {
                BigDecimal score = part.score() == null ? null : part.score().setScale(2);
                parts.add(new GradeComponents.Part(part.name(), part.weight(), score));
            }
            return new GradeComponents(null, null, null, List.copyOf(parts));
        }
        int weight = rs.getInt("usual_weight");
        return rs.wasNull() ? null : new GradeComponents(rs.getBigDecimal("usual_score"), rs.getBigDecimal("exam_score"), weight);
    }

    public Map<Long, GradeComponents> components(Connection conn, long sheetId) {
        Map<Long, GradeComponents> result = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT student_id, usual_score, exam_score, usual_weight, component_detail FROM grade WHERE sheet_id = ? AND (usual_weight IS NOT NULL OR component_detail IS NOT NULL)")) {
            ps.setLong(1, sheetId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.put(rs.getLong("student_id"), readComponents(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("读取分项成绩失败：" + sheetId, e);
        }
        return result;
    }

    public void writeComponents(Connection conn, long sheetId, long studentId, GradeComponents value) {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE grade SET usual_score = ?, exam_score = ?, usual_weight = ?, component_detail = ? WHERE sheet_id = ? AND student_id = ?")) {
            ps.setBigDecimal(1, value == null ? null : value.usualScore());
            ps.setBigDecimal(2, value == null ? null : value.examScore());
            ps.setObject(3, value == null ? null : value.usualWeight(), java.sql.Types.TINYINT);
            ps.setString(4, value == null || value.parts() == null ? null : JsonUtil.toJson(value.parts()));
            ps.setLong(5, sheetId);
            ps.setLong(6, studentId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("写入分项成绩失败：" + sheetId + "/" + studentId, e);
        }
    }

    public void updateUsualWeight(Connection conn, long courseId, int weight) {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE course SET usual_weight = ? WHERE id = ?")) {
            ps.setInt(1, weight);
            ps.setLong(2, courseId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("保存课程默认权重失败：" + courseId, e);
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

    /** 游标必须来自这张单可见的历史。无效或其他成绩单的游标不透露其内容。 */
    public LocalDateTime historyCursorTime(Connection conn, Header header, long beforeId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_HISTORY_CURSOR)) {
            bindHistoryScope(ps, header);
            ps.setLong(4, beforeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getObject(1, LocalDateTime.class) : null;
            }
        }
    }

    private void bindHistoryScope(PreparedStatement ps, Header header) throws SQLException {
        ps.setLong(1, header.getCourseId());
        ps.setLong(2, header.getSheetId());
        ps.setLong(3, header.getClassId());
    }

    /** 每页按时间和记录编号倒序，编号用于区分同一秒写入的记录。 */
    public List<ChangeEntry> history(Connection conn, Header header, LocalDateTime beforeTime,
                                     Long beforeId, int limit) {
        List<ChangeEntry> list = new ArrayList<>();
        String boundary = beforeTime == null ? "" : "AND (cl.created_at, cl.id) < (?, ?) ";
        try (PreparedStatement ps = conn.prepareStatement(SQL_HISTORY + boundary + HISTORY_ORDER)) {
            bindHistoryScope(ps, header);
            int limitIndex = 4;
            if (beforeTime != null) {
                ps.setObject(4, beforeTime);
                ps.setLong(5, beforeId);
                limitIndex = 6;
            }
            ps.setInt(limitIndex, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ChangeEntry e = new ChangeEntry();
                    e.setId(rs.getLong("id"));
                    e.setCreatedAt(rs.getString("created_at"));
                    e.setOperatorName(rs.getString("operator_name"));
                    e.setAction(rs.getString("action"));
                    e.setStudentNo(rs.getString("target_no"));
                    e.setStudentName(rs.getString("target_name"));
                    e.setOldValue(rs.getString("old_value"));
                    e.setNewValue(rs.getString("new_value"));
                    e.setReason(rs.getString("reason"));
                    list.add(e);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new IllegalStateException("读取变更历史失败：" + header.getSheetId(), e);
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
                        state.setConfirmedAt(rs.getString("confirmed_at"));
                        state.setVersion(rs.getInt("version"));
                        state.setUsualWeight(rs.getInt("usual_weight"));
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
                        row.setComponents(readComponents(rs));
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

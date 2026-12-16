package com.chasetj36.gradekeeper.dao;

import com.chasetj36.gradekeeper.common.JsonUtil;
import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.Course;
import com.chasetj36.gradekeeper.model.CourseSheet;
import com.chasetj36.gradekeeper.model.DashboardRow;
import com.chasetj36.gradekeeper.model.GradeRow;
import com.chasetj36.gradekeeper.model.GradeComponents;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 课程与成绩单数据访问。
 */
public class CourseDao {

    /*
     * 录分口径（BR20）。三项都是 course 的列，所以"全局设置"在库里表现为
     * 一次把本人所有课程改成同一组值，没有额外的默认值表。
     */

    /** 某门课已保存的最高分；一个人都没录过时返回 NULL */
    private static final String SQL_MAX_SAVED_SCORE =
            "SELECT MAX(g.score) AS top FROM grade g "
                    + "JOIN grade_sheet gs ON gs.id = g.sheet_id WHERE gs.course_id = ?";

    /** 课程下出现过的分组班级（加入时快照口径），决定口径变更要留痕到哪几个班级 */
    private static final String SQL_CLASS_IDS =
            "SELECT DISTINCT class_snapshot_id FROM course_member "
                    + "WHERE course_id = ? ORDER BY class_snapshot_id";

    private static final String SQL_UPDATE_SETTINGS =
            "UPDATE course SET max_score = ?, decimal_places = ?, pass_score = ? "
                    + "WHERE id = ? AND teacher_id = ?";

    /**
     * 口径变更留痕。
     *
     * <p>sheet_id 留空：改的是课程级参数，不属于某一张成绩单。
     * 有班级分组时按班级留痕，同次修改共用批次编号。无分组时用 class_id = 0
     * 表示课程级记录，建单后也能看见这次修改。
     */
    private static final String SQL_INSERT_SETTING_LOG =
            "INSERT INTO change_log (course_id, class_id, sheet_id, batch_id, operator_id, action,"
                    + " target_student_id, old_value, new_value, reason) "
                    + "VALUES (?, ?, NULL, ?, ?, 'setting', NULL, ?, ?, NULL)";

    private static final String SQL_SETTINGS_OF_TEACHER =
            "SELECT id, code, max_score, decimal_places, pass_score FROM course WHERE teacher_id = ?";

    /**
     * 教师自己的课程 + 各自成员数。
     *
     * <p>用 LEFT JOIN 而不是先查课程再逐门数人：NET-SEC 这种还没有成员的课程
     * 用内连接会被过滤掉，教师会以为自己刚建的课不见了。
     */
    private static final String SQL_LIST_BY_TEACHER =
            "SELECT c.id, c.code, c.name, c.term_code, c.teacher_id, c.max_score, c.decimal_places, c.pass_score, c.usual_weight, "
                    + "       COUNT(cm.id) AS member_count "
                    + "FROM course c "
                    + "LEFT JOIN course_member cm ON cm.course_id = c.id "
                    + "WHERE c.teacher_id = ? "
                    + "GROUP BY c.id, c.code, c.name, c.term_code, c.teacher_id, c.max_score, c.decimal_places, c.pass_score, c.usual_weight "
                    + "ORDER BY c.id ASC";

    /**
     * 教师名下所有分组（课程 × 加入时班级），带组内人数与已录人数。
     *
     * <p>驱动表用 course_member 而不是 grade_sheet：刚批量加入、还没进过工作台的班
     * 只有成员没有成绩单，从成绩单出发会把这一组整个漏掉，列表上就少了几个人。
     * 这种组的 sheetId 用 0 表示，前端标成"未建单"。
     *
     * <p>人数必须按 class_snapshot_id 限定在"该组对应的那个班"，
     * 不能只按 course_id 数——否则一门课带了两个班，每组的成员数都会变成全课总数。
     *
     * <p>{@code SUM(CASE WHEN g.score IS NOT NULL ...)} 而不是 {@code COUNT(g.id)}：
     * 未录入的行在 grade 表里是真实存在的一行（score 为 NULL），COUNT 会把它算成已录。
     */
    private static final String SQL_SHEETS_BY_TEACHER =
            "SELECT cm.course_id, cm.class_snapshot_id AS class_id, cl.name AS class_name, cl.class_no, "
                    + "       COALESCE(gs.id, 0) AS sheet_id, "
                    + "       COALESCE(gs.status, 'draft') AS status, "
                    + "       MAX(DATE_FORMAT(gs.confirmed_at, '%Y-%m-%d %H:%i:%s')) AS confirmed_at, "
                    + "       COALESCE(gs.version, 0) AS version, "
                    + "       COUNT(DISTINCT cm.student_id) AS member_count, "
                    + "       SUM(CASE WHEN g.score IS NOT NULL THEN 1 ELSE 0 END) AS entered_count "
                    + "FROM course_member cm "
                    + "JOIN course c ON c.id = cm.course_id "
                    + "JOIN clazz cl ON cl.id = cm.class_snapshot_id "
                    + "LEFT JOIN grade_sheet gs "
                    + "       ON gs.course_id = cm.course_id AND gs.class_id = cm.class_snapshot_id "
                    + "LEFT JOIN grade g ON g.sheet_id = gs.id AND g.student_id = cm.student_id "
                    + "LEFT JOIN grade_effective effective ON effective.sheet_id = g.sheet_id AND effective.student_id = g.student_id AND effective.decision_id IS NOT NULL "
                    + "WHERE c.teacher_id = ? "
                    + "GROUP BY cm.course_id, cm.class_snapshot_id, cl.class_no, cl.name, "
                    + "         gs.id, gs.status, gs.version "
                    + "ORDER BY cm.course_id ASC, cl.class_no ASC";

    /*
     * 教师看板的聚合（S25、S30）。
     *
     * 三类人数的口径写在 SQL 里，是为了让课程级与班级级同源：班级行由 GROUP BY 出，
     * 课程级由这些行在 Java 里相加，两边不可能算出不同的数（BR13 要求同源同口径）。
     * 若课程级另写一条 SQL，日后有人只改一边，数字就会对不上，且很难发现。
     *
     * 人数用 COUNT(DISTINCT ...) 而不是 COUNT(*)：LEFT JOIN 到成绩单与分数后，
     * 一个成员会因为 join 而在结果里出现多行，直接 COUNT(*) 会翻倍。
     */
    private static final String SQL_DASHBOARD_ROWS =
            "SELECT c.id AS course_id, c.code, c.name, c.term_code, c.pass_score, "
                    + "       COALESCE(cm.class_snapshot_id, 0) AS class_id, cl.name AS class_name, "
                    + "       cl.class_no, "
                    + "       COALESCE(gs.id, 0) AS sheet_id, "
                    + "       COALESCE(gs.status, 'draft') AS status, "
                    + "       MAX(DATE_FORMAT(gs.confirmed_at, '%Y-%m-%d %H:%i:%s')) AS confirmed_at, "
                    + "       COUNT(DISTINCT cm.student_id) AS member_count, "
                    + "       COALESCE(SUM(CASE WHEN g.score IS NOT NULL THEN 1 ELSE 0 END), 0) "
                    + "           AS entered_count, "
                    // 未录入（score 为 NULL）只计入未录，不计入不及格；0 分是成绩，低于及格线
                    + "       COALESCE(SUM(CASE WHEN g.score IS NOT NULL AND g.score < c.pass_score "
                    + "                        THEN 1 ELSE 0 END), 0) AS failed_count "
                    + "FROM course c "
                    + "LEFT JOIN course_member cm ON cm.course_id = c.id "
                    + "LEFT JOIN clazz cl ON cl.id = cm.class_snapshot_id "
                    + "LEFT JOIN grade_sheet gs "
                    + "       ON gs.course_id = c.id AND gs.class_id = cm.class_snapshot_id "
                    + "LEFT JOIN grade g "
                    + "       ON g.sheet_id = gs.id AND g.student_id = cm.student_id "
                    + "WHERE c.teacher_id = ? ";

    /** 带课程过滤时追加这一段；参数位置在 teacher_id 之后 */
    private static final String SQL_DASHBOARD_ROWS_ONE_COURSE = "AND c.id = ? ";

    private static final String SQL_DASHBOARD_ROWS_TAIL =
            "GROUP BY c.id, c.code, c.name, c.term_code, c.pass_score, cm.class_snapshot_id, "
                    + "         cl.name, cl.class_no, gs.id, gs.status "
                    + "ORDER BY c.id ASC, cl.class_no ASC";

    /** 人数用标量子查询带上，这样 mapCourse 对所有查询都能同一套取值，不必分叉 */
    private static final String SQL_FIND_BY_ID =
            "SELECT c.id, c.code, c.name, c.term_code, c.teacher_id, c.max_score, c.decimal_places, c.pass_score, c.usual_weight, c.component_scheme, c.registrar_id, c.entry_deadline, c.archived_at, "
                    + "       (SELECT COUNT(*) FROM course_member cm WHERE cm.course_id = c.id) AS member_count "
                    + "FROM course c WHERE c.id = ?";

    /* --------------------------------------------------- 改名与删除 */

    private static final String SQL_UPDATE_COURSE =
            "UPDATE course SET code = ?, name = ?, term_code = COALESCE(?, term_code) "
                    + "WHERE id = ? AND teacher_id = ?";

    private static final String SQL_COUNT_MEMBERS =
            "SELECT COUNT(*) AS n FROM course_member WHERE course_id = ?";

    /* ------------------------------------------------- 课程成员（S15） */

    /**
     * 课程里已有的学生 id。
     *
     * <p>批量加入要把"本已在课程中"算成"跳过"而不是报错（S15 验收：新增 2、跳过 1），
     * 所以先整批取一次，判定放在内存里做，不为每个人发一条查询。
     */
    private static final String SQL_MEMBER_STUDENT_IDS =
            "SELECT student_id FROM course_member WHERE course_id = ?";

    /**
     * 某分组（课程 × 加入时班级）的成绩单状态。
     *
     * <p>用 class_snapshot_id 而不是学生当前班级来查：成绩单挂的是快照班级，
     * 拿当前班级去查，学生一转班就查不到自己那张单。
     *
     * @return 该分组还没建单时为 null
     */
    private static final String SQL_GROUP_SHEET_STATUS =
            "SELECT status FROM grade_sheet WHERE course_id = ? AND class_id = ? FOR UPDATE";

    /**
     * 加入一名成员。{@code class_snapshot_id} 记的是加入那一刻学生所在的班（BR05），
     * 此后学生转班也不改这一列。
     *
     * <p>重复加入靠 {@code uk_member (course_id, student_id)} 兜底：
     * 调用方先按内存里的名单跳过，仍可能撞上并发插入，那时由唯一键拦下来，
     * 服务层把它翻成"跳过"而不是 500。
     */
    private static final String SQL_INSERT_MEMBER =
            "INSERT INTO course_member (course_id, student_id, class_snapshot_id) VALUES (?, ?, ?)";

    /* ------------------------------------------------- 移出成员（S17） */

    /** 该生在这门课里的分组；不在课程中时查不到行 */
    private static final String SQL_MEMBER_SNAPSHOT =
            "SELECT class_snapshot_id FROM course_member WHERE course_id = ? AND student_id = ?";

    /**
     * 该生在本组成绩单里已有几行成绩。
     *
     * <p>{@code score} 为 NULL 的行不算：未录入的行在 grade 表里是真实存在的一行，
     * 按"有行即有成绩"判断，会让一个刚建完单、谁都没录的课程连一个人都移不出去。
     * {@code published_score} 一并算上——解锁退回草稿后分数还在库里，那也是成绩。
     *
     * <p>只按 {@code class_snapshot_id} 对应的那张单查：学生转班后仍算在原分组里（BR05），
     * 拿当前班级去找单，会漏掉他真正挂着成绩的那一张。
     */
    private static final String SQL_MEMBER_SCORE_COUNT =
            "SELECT COUNT(*) AS n FROM grade g "
                    + "JOIN grade_sheet gs ON gs.id = g.sheet_id "
                    + "WHERE gs.course_id = ? AND gs.class_id = ? AND g.student_id = ? "
                    + "AND (g.score IS NOT NULL OR g.published_score IS NOT NULL)";

    private static final String SQL_DELETE_MEMBER =
            "DELETE FROM course_member WHERE course_id = ? AND student_id = ?";

    /** 该分组还剩多少人；为 0 说明移除的是最后一名，分组不该再留在库里 */
    private static final String SQL_COUNT_GROUP_MEMBERS =
            "SELECT COUNT(*) AS n FROM course_member WHERE course_id = ? AND class_snapshot_id = ?";

    /**
     * 清掉空分组遗留的成绩单（S17 第四条验收）。
     *
     * <p>只删草稿、且单内没有任何非空分数的单。已确认的分组在走到这里之前就被拒了，
     * 但万一状态在两步之间被改过，这条 WHERE 仍然拦得住：
     * grade 挂了 ON DELETE CASCADE，删错一张单会连带抹掉真实成绩。
     */
    private static final String SQL_DELETE_EMPTY_SHEET =
            "DELETE FROM grade_sheet "
                    + "WHERE course_id = ? AND class_id = ? AND status = 'draft' "
                    + "AND NOT EXISTS (SELECT 1 FROM grade g WHERE g.sheet_id = grade_sheet.id "
                    + "AND (g.score IS NOT NULL OR g.published_score IS NOT NULL))";

    /**
     * 删除课程，条件里再挡一次"没有成员"（S13）。
     *
     * <p>检查与删除是两条语句，中间有人加进来时这里会删不掉（影响行数为 0），
     * 调用方据此重新数人并给出准确人数，比先锁行再删省事，也不会误删刚加入的成员。
     *
     * <p>成员、成绩单、成绩、汇总都挂了 ON DELETE CASCADE，一条 DELETE 就能清干净；
     * change_log 故意没有外键，历史记录留作审计，不随课程消失（BR17）。
     */
    private static final String SQL_DELETE_COURSE =
            "DELETE FROM course WHERE id = ? AND teacher_id = ? "
                    + "AND NOT EXISTS (SELECT 1 FROM course_member WHERE course_id = ?)";

    /**
     * 工作台的明细行：一条 = 一名成员 + 他在本组成绩单里的分数。
     *
     * <p>分组键取 {@code cm.class_snapshot_id}，不是学生当前的 class_id。
     * 学生转班后仍留在加入时的分组里（BR05），拿当前班级去连会把他的成绩挪到别的班。
     *
     * <p>成绩单用 LEFT JOIN：刚加进来的班可能还没建单，用内连接会让整组成员消失。
     */
    private static final String SQL_WORKSPACE_ROWS =
            "SELECT cm.class_snapshot_id AS class_id, cl.name AS class_name, cl.class_no, "
                    + "       gs.id AS sheet_id, gs.status, gs.version, "
                    + "       DATE_FORMAT(gs.confirmed_at, '%Y-%m-%d') AS confirmed_at, "
                    + "       gs.leaderboard_visible, cm.student_id, s.student_no, a.display_name, g.score, g.usual_score, g.exam_score, g.usual_weight, g.component_detail, effective.exam_source, effective.score AS exam_final_score "
                    + "FROM course_member cm "
                    + "JOIN clazz cl ON cl.id = cm.class_snapshot_id "
                    + "JOIN student s ON s.account_id = cm.student_id "
                    + "JOIN account a ON a.id = cm.student_id "
                    + "LEFT JOIN grade_sheet gs "
                    + "       ON gs.course_id = cm.course_id AND gs.class_id = cm.class_snapshot_id "
                    + "LEFT JOIN grade g ON g.sheet_id = gs.id AND g.student_id = cm.student_id "
                    + "LEFT JOIN grade_effective effective ON effective.sheet_id = g.sheet_id AND effective.student_id = g.student_id AND effective.decision_id IS NOT NULL "
                    + "WHERE cm.course_id = ? "
                    + "ORDER BY cl.class_no ASC, cm.class_snapshot_id ASC, s.student_no ASC";

    /**
     * 某教师名下的全部课程，带分组与人数。
     */
    public List<Course> listByTeacher(long teacherId) {
        List<Course> courses = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection()) {

            try (PreparedStatement ps = conn.prepareStatement(SQL_LIST_BY_TEACHER)) {
                ps.setLong(1, teacherId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        courses.add(mapCourse(rs));
                    }
                }
            }
            if (courses.isEmpty()) {
                return courses;
            }

            Map<Long, Course> byId = new LinkedHashMap<>();
            for (Course c : courses) {
                byId.put(c.getId(), c);
            }

            try (PreparedStatement ps = conn.prepareStatement(SQL_SHEETS_BY_TEACHER)) {
                ps.setLong(1, teacherId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        long courseId = rs.getLong("course_id");
                        Course course = byId.get(courseId);
                        if (course != null) {
                            course.getSheets().add(mapSheet(rs));
                        }
                    }
                }
            }
            return courses;
        } catch (SQLException e) {
            throw new IllegalStateException("查询教师课程失败：" + teacherId, e);
        }
    }

    /**
     * 教师看板的原始聚合行：每门课 × 每个加入时班级一行。
     *
     * @param courseId 只统计这一门；传 null 表示本人全部课程
     */
    public List<DashboardRow> listDashboardRows(long teacherId, Long courseId) {
        String sql = SQL_DASHBOARD_ROWS
                + (courseId == null ? "" : SQL_DASHBOARD_ROWS_ONE_COURSE)
                + SQL_DASHBOARD_ROWS_TAIL;

        List<DashboardRow> rows = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, teacherId);
            if (courseId != null) {
                ps.setLong(2, courseId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DashboardRow row = new DashboardRow();
                    row.setCourseId(rs.getLong("course_id"));
                    row.setCode(rs.getString("code"));
                    row.setName(rs.getString("name"));
                    row.setTermCode(rs.getString("term_code"));
                    row.setPassScore(rs.getBigDecimal("pass_score"));
                    row.setClassId(rs.getLong("class_id"));
                    row.setClassName(rs.getString("class_name"));
                    row.setSheetId(rs.getLong("sheet_id"));
                    row.setStatus(rs.getString("status"));
                    row.setConfirmedAt(rs.getString("confirmed_at"));
                    row.setMemberCount(rs.getInt("member_count"));
                    row.setEnteredCount(rs.getInt("entered_count"));
                    row.setFailedCount(rs.getInt("failed_count"));
                    rows.add(row);
                }
            }
            return rows;
        } catch (SQLException e) {
            throw new IllegalStateException("查询看板统计失败：" + teacherId, e);
        }
    }

    /**
     * 按主键查课程基本信息，不含分组。
     *
     * @return 查不到返回 null
     */
    public Course findById(long id) {
        try (Connection conn = DBUtil.getConnection()) {
            return findById(conn, id);
        } catch (SQLException e) {
            throw new IllegalStateException("按主键查询课程失败：" + id, e);
        }
    }

    /**
     * 同上，但复用调用方已有的连接。
     *
     * <p>改名与删除都要先读一遍课程再判断归属，用独立连接会多要一个连接，
     * 而且读到的可能不是同一时刻的数据。
     */
    public Course findById(Connection conn, long id) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Course course = mapCourse(rs);
                course.setComponentScheme(readComponentScheme(rs));
                course.setRegistrarId(rs.getObject("registrar_id", Long.class));
                course.setEntryDeadline(rs.getObject("entry_deadline", java.time.LocalDateTime.class));
                course.setArchivedAt(rs.getObject("archived_at", java.time.LocalDateTime.class));
                return course;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("按主键查询课程失败：" + id, e);
        }
    }

    /**
     * 工作台数据：课程基本信息 + 按加入时班级分好的成员与分数。
     *
     * <p>分组在这里一次性拼好，不再对每个组发一次查询。
     */
    public Course loadWorkspace(long courseId) {
        Course course = findById(courseId);
        if (course == null) {
            return null;
        }

        Map<Long, CourseSheet> groups = new LinkedHashMap<>();
        int memberTotal = 0;

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_WORKSPACE_ROWS)) {
            ps.setLong(1, courseId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long classId = rs.getLong("class_id");
                    CourseSheet group = groups.get(classId);
                    if (group == null) {
                        group = new CourseSheet();
                        group.setClassId(classId);
                        group.setClassName(rs.getString("class_name"));
                        long sheetId = rs.getLong("sheet_id");
                        boolean hasSheet = !rs.wasNull();
                        group.setSheetId(hasSheet ? sheetId : 0L);
                        // 没建单的组按草稿呈现：还没开始录分，不是"已确认"
                        group.setStatus(hasSheet ? rs.getString("status") : "draft");
                        group.setVersion(hasSheet ? rs.getInt("version") : 0);
                        group.setConfirmedAt(hasSheet ? rs.getString("confirmed_at") : null);
                        group.setLeaderboardVisible(hasSheet && rs.getBoolean("leaderboard_visible"));
                        group.setRows(new ArrayList<>());
                        group.setMemberCount(0);
                        group.setEnteredCount(0);
                        groups.put(classId, group);
                    }
                    GradeRow row = new GradeRow();
                    row.setStudentId(rs.getLong("student_id"));
                    row.setStudentNo(rs.getString("student_no"));
                    row.setDisplayName(rs.getString("display_name"));
                    row.setScore(rs.getBigDecimal("score"));
                    row.setComponents(GradeSheetDao.readComponents(rs));
                    row.setExamSource(rs.getString("exam_source"));
                    row.setExamScore(rs.getBigDecimal("exam_final_score"));
                    group.getRows().add(row);
                    if (row.getScore() != null) {
                        group.setEnteredCount(group.getEnteredCount() + 1);
                    }
                    memberTotal++;
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询课程工作台失败：" + courseId, e);
        }

        for (CourseSheet group : groups.values()) {
            group.setMemberCount(group.getRows().size());
        }
        course.setMemberCount(memberTotal);
        course.setSheets(new ArrayList<>(groups.values()));
        return course;
    }

    /* ------------------------------------------------------- 录分口径 */

    /** 与录分事务串行校验课程口径，避免检查最高分后又有新成绩写入。 */
    public List<Course> settingsOfTeacher(Connection conn, long teacherId, Long courseId) {
        List<Course> list = new ArrayList<>();
        String sql = SQL_SETTINGS_OF_TEACHER + (courseId == null ? "" : " AND id = ?")
                + " ORDER BY id ASC FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, teacherId);
            if (courseId != null) {
                ps.setLong(2, courseId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Course c = new Course();
                    c.setId(rs.getLong("id"));
                    c.setCode(rs.getString("code"));
                    c.setMaxScore(rs.getBigDecimal("max_score"));
                    c.setDecimalPlaces(rs.getInt("decimal_places"));
                    c.setPassScore(rs.getBigDecimal("pass_score"));
                    list.add(c);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询课程录分口径失败：" + teacherId, e);
        }
        return list;
    }

    /**
     * 该课程已保存的最高分。
     *
     * <p>用来挡住"把上限调到已有分数之下"：已录入的分数不会被改写（BR20），
     * 一旦上限低于某个男生已得的分数，那条分数就永远超出了合法区间。
     *
     * @return 一个人都没录过时返回 null，调用方据此跳过校验
     */
    public BigDecimal maxSavedScore(Connection conn, long courseId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_MAX_SAVED_SCORE)) {
            ps.setLong(1, courseId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal("top") : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询课程最高分失败：" + courseId, e);
        }
    }

    /** 改口径。带回 teacher_id 条件，别人的课程在 SQL 层就更新不到（BR15） */
    static List<GradeComponents.Weight> readComponentScheme(ResultSet rs) throws SQLException {
        String json = rs.getString("component_scheme");
        return json == null ? null : List.of(JsonUtil.fromJson(json, GradeComponents.Weight[].class));
    }

    public int updateComponentScheme(Connection conn, long courseId, long teacherId,
            List<GradeComponents.Weight> before, List<GradeComponents.Weight> next) {
        try (PreparedStatement ps = conn.prepareStatement("""
                UPDATE course SET component_scheme = ?
                WHERE id = ? AND teacher_id = ? AND component_scheme <=> CAST(? AS JSON)
                """)) {
            ps.setString(1, next == null ? null : JsonUtil.toJson(next));
            ps.setLong(2, courseId);
            ps.setLong(3, teacherId);
            ps.setString(4, before == null ? null : JsonUtil.toJson(before));
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("保存课程分项方案失败：" + courseId, e);
        }
    }

    public int updateSettings(Connection conn, long courseId, long teacherId,
                              BigDecimal maxScore, int decimalPlaces, BigDecimal passScore) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_SETTINGS)) {
            ps.setBigDecimal(1, maxScore);
            ps.setInt(2, decimalPlaces);
            ps.setBigDecimal(3, passScore);
            ps.setLong(4, courseId);
            ps.setLong(5, teacherId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("更新课程录分口径失败：" + courseId, e);
        }
    }

    /** 课程下所有出现过的分组班级；还没有成员时为空 */
    public List<Long> classIdsOf(Connection conn, long courseId) {
        List<Long> ids = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(SQL_CLASS_IDS)) {
            ps.setLong(1, courseId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getLong(1));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询课程分组失败：" + courseId, e);
        }
        return ids;
    }

    public void logSetting(Connection conn, long courseId, long classId, String batchId,
                           long operatorId, String oldValue, String newValue) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT_SETTING_LOG)) {
            ps.setLong(1, courseId);
            ps.setLong(2, classId);
            ps.setString(3, batchId);
            ps.setLong(4, operatorId);
            ps.setString(5, oldValue);
            ps.setString(6, newValue);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("写入口径变更记录失败：" + courseId, e);
        }
    }

    /* --------------------------------------------------------- 建课程 */

    // 课程代码由 (code, term_code) 唯一索引约束。
    /** 录分口径沿用 course 的数据库默认值。 */
    private static final String SQL_INSERT_COURSE =
            "INSERT INTO course (code, name, term_code, teacher_id) VALUES (?, ?, ?, ?)";

    /**
     * @return 新课程的自增 id
     */
    public long insertCourse(Connection conn, String code, String name, String termCode, long teacherId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT_COURSE,
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, code);
            ps.setString(2, name);
            ps.setString(3, termCode);
            ps.setLong(4, teacherId);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getLong(1) : 0L;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("新建课程失败：" + code, e);
        }
    }

    /* --------------------------------------------------- 改名与删除 */

    public int updateCourse(Connection conn, long courseId, long teacherId, String code, String name, String termCode) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_COURSE)) {
            ps.setString(1, code);
            ps.setString(2, name);
            ps.setString(3, termCode);
            ps.setLong(4, courseId);
            ps.setLong(5, teacherId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("修改课程失败：" + courseId, e);
        }
    }

    public int countMembers(Connection conn, long courseId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_COUNT_MEMBERS)) {
            ps.setLong(1, courseId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("n") : 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("统计课程成员数失败：" + courseId, e);
        }
    }

    /* ------------------------------------------------------- 课程成员 */

    /** 课程里已有的学生 id（S15：用来把重复加入判成跳过） */
    public Set<Long> memberStudentIds(Connection conn, long courseId) {
        Set<Long> ids = new HashSet<>();
        try (PreparedStatement ps = conn.prepareStatement(SQL_MEMBER_STUDENT_IDS)) {
            ps.setLong(1, courseId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getLong("student_id"));
                }
            }
            return ids;
        } catch (SQLException e) {
            throw new IllegalStateException("查询课程成员失败：" + courseId, e);
        }
    }

    /**
     * 某分组的成绩单状态。
     *
     * @return {@code draft} / {@code confirmed}；该分组还没建单时返回 null
     */
    public String groupSheetStatus(Connection conn, long courseId, long classId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_GROUP_SHEET_STATUS)) {
            ps.setLong(1, courseId);
            ps.setLong(2, classId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("status") : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询分组成绩单状态失败：" + courseId + "/" + classId, e);
        }
    }

    /** Keep draft grade rows and summary counts consistent with membership in the same transaction. */
    public int syncDraftGradeRows(Connection conn, long courseId, long classId) {
        try {
            long sheetId;
            try (PreparedStatement ps = conn.prepareStatement("SELECT id,status FROM grade_sheet WHERE course_id=? AND class_id=? FOR UPDATE")) {
                ps.setLong(1,courseId); ps.setLong(2,classId);
                try (ResultSet rs=ps.executeQuery()) {
                    if (!rs.next() || "confirmed".equals(rs.getString("status"))) return 0;
                    sheetId=rs.getLong("id");
                }
            }
            int changed;
            try (PreparedStatement ps=conn.prepareStatement("INSERT INTO grade(sheet_id,student_id) SELECT ?,cm.student_id FROM course_member cm LEFT JOIN grade g ON g.sheet_id=? AND g.student_id=cm.student_id WHERE cm.course_id=? AND cm.class_snapshot_id=? AND g.id IS NULL")) {
                ps.setLong(1,sheetId); ps.setLong(2,sheetId); ps.setLong(3,courseId); ps.setLong(4,classId);
                changed=ps.executeUpdate();
            }
            try (PreparedStatement ps=conn.prepareStatement("DELETE g FROM grade g LEFT JOIN course_member cm ON cm.course_id=? AND cm.class_snapshot_id=? AND cm.student_id=g.student_id WHERE g.sheet_id=? AND cm.student_id IS NULL AND g.score IS NULL AND g.published_score IS NULL")) {
                ps.setLong(1,courseId); ps.setLong(2,classId); ps.setLong(3,sheetId);
                changed+=ps.executeUpdate();
            }
            if (changed>0) {
                // Stale pages must reload the updated member list before saving.
                try (PreparedStatement ps=conn.prepareStatement("UPDATE grade_sheet SET version=version+1 WHERE id=?")) {
                    ps.setLong(1,sheetId); ps.executeUpdate();
                }
            }
            new GradeSheetDao().refreshSummary(conn,sheetId);
            return changed;
        } catch (SQLException e) { throw new IllegalStateException("同步课程成员与成绩明细失败："+courseId+"/"+classId,e); }
    }

    /**
     * 加入一名成员。
     *
     * <p>唯一键冲突时抛 {@link IllegalStateException}，cause 是
     * {@link java.sql.SQLIntegrityConstraintViolationException}，由服务层判定为"跳过"。
     */
    public int insertMember(Connection conn, long courseId, long studentId, long classSnapshotId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT_MEMBER)) {
            ps.setLong(1, courseId);
            ps.setLong(2, studentId);
            ps.setLong(3, classSnapshotId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "加入课程成员失败：" + courseId + "/" + studentId, e);
        }
    }

    /* ------------------------------------------------- 移出成员（S17） */

    /**
     * 该生在这门课里属于哪个分组（加入时的班级）。
     *
     * @return 不在课程中时返回 null
     */
    public Long memberSnapshot(Connection conn, long courseId, long studentId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_MEMBER_SNAPSHOT)) {
            ps.setLong(1, courseId);
            ps.setLong(2, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong("class_snapshot_id") : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "查询成员分组失败：" + courseId + "/" + studentId, e);
        }
    }

    /**
     * 该生在本组成绩单里已有几行成绩。
     *
     * @return 大于 0 表示已有成绩，S17 要求先清空并暂存才能移除
     */
    public int memberScoreCount(Connection conn, long courseId, long classId, long studentId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_MEMBER_SCORE_COUNT)) {
            ps.setLong(1, courseId);
            ps.setLong(2, classId);
            ps.setLong(3, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("n") : 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "查询成员成绩失败：" + courseId + "/" + studentId, e);
        }
    }

    /**
     * 移出一名成员。只删 course_member，不碰 student：
     * 学生账号与当前班级与是否在某门课里无关（S17 正常验收）。
     */
    public int deleteMember(Connection conn, long courseId, long studentId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_DELETE_MEMBER)) {
            ps.setLong(1, courseId);
            ps.setLong(2, studentId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "移出课程成员失败：" + courseId + "/" + studentId, e);
        }
    }

    /** 该分组还剩多少人；为 0 说明移除的是最后一名，分组不该再留着 */
    public int countGroupMembers(Connection conn, long courseId, long classId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_COUNT_GROUP_MEMBERS)) {
            ps.setLong(1, courseId);
            ps.setLong(2, classId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("n") : 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "统计分组人数失败：" + courseId + "/" + classId, e);
        }
    }

    /**
     * 清掉空分组遗留的成绩单。
     *
     * @return 受影响行数；0 表示本来就没建单，或单里还有成绩，故意不动
     */
    public int deleteEmptySheet(Connection conn, long courseId, long classId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_DELETE_EMPTY_SHEET)) {
            ps.setLong(1, courseId);
            ps.setLong(2, classId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "删除空分组成绩单失败：" + courseId + "/" + classId, e);
        }
    }

    /**
     * 删除课程。
     *
     * @return 受影响行数；为 0 表示课程不属于本人或期间又加入了成员
     */
    public int deleteCourse(Connection conn, long courseId, long teacherId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_DELETE_COURSE)) {
            ps.setLong(1, courseId);
            ps.setLong(2, teacherId);
            ps.setLong(3, courseId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("删除课程失败：" + courseId, e);
        }
    }

    private Course mapCourse(ResultSet rs) throws SQLException {
        Course c = new Course();
        c.setId(rs.getLong("id"));
        c.setCode(rs.getString("code"));
        c.setName(rs.getString("name"));
        c.setTermCode(rs.getString("term_code"));
        c.setUsualWeight(rs.getInt("usual_weight"));
        c.setTeacherId(rs.getLong("teacher_id"));
        c.setMaxScore(rs.getBigDecimal("max_score"));
        c.setDecimalPlaces(rs.getInt("decimal_places"));
        c.setPassScore(rs.getBigDecimal("pass_score"));
        c.setMemberCount(rs.getInt("member_count"));
        return c;
    }

    private CourseSheet mapSheet(ResultSet rs) throws SQLException {
        CourseSheet s = new CourseSheet();
        s.setSheetId(rs.getLong("sheet_id"));
        s.setClassId(rs.getLong("class_id"));
        s.setClassName(rs.getString("class_name"));
        s.setStatus(rs.getString("status"));
        s.setConfirmedAt(rs.getString("confirmed_at"));
        s.setVersion(rs.getInt("version"));
        s.setMemberCount(rs.getInt("member_count"));
        s.setEnteredCount(rs.getInt("entered_count"));
        return s;
    }
}

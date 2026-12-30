package com.chasetj36.gradekeeper.service;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.dao.CourseDao;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class RegistrarService {
    static final ZoneId CAMPUS_ZONE = ZoneId.of("Asia/Shanghai");
    private final SheetService.ConnectionProvider connections;

    public record CourseProgress(long courseId, String code, String name, String termCode, String teacher,
                                 LocalDateTime deadline, LocalDateTime archivedAt, java.math.BigDecimal maxScore,
                                 int decimalPlaces, List<GroupProgress> groups) {}
    public record GroupProgress(long classId, String className, long sheetId, String status, boolean published,
                                int members, int entered) {}
    public record DeadlineChange(String before, String deadline) {}

    public RegistrarService() { this(DBUtil::getConnection); }
    RegistrarService(SheetService.ConnectionProvider connections) { this.connections = connections; }

    public List<CourseProgress> listCourses(long registrarId) {
        try (var conn = connections.open();
             var courses = conn.prepareStatement("""
                     SELECT c.id, c.code, c.name, c.term_code, a.display_name, c.entry_deadline, c.archived_at, c.max_score, c.decimal_places
                     FROM course c JOIN account a ON a.id = c.teacher_id
                     WHERE c.registrar_id = ? ORDER BY c.term_code DESC, c.code, c.id
                     """)) {
            courses.setLong(1, registrarId);
            var result = new ArrayList<CourseProgress>();
            try (var rows = courses.executeQuery()) {
                while (rows.next()) {
                    long id = rows.getLong("id");
                    result.add(new CourseProgress(id, rows.getString("code"), rows.getString("name"),
                            rows.getString("term_code"), rows.getString("display_name"),
                            rows.getObject("entry_deadline", LocalDateTime.class), rows.getObject("archived_at", LocalDateTime.class),
                            rows.getBigDecimal("max_score"), rows.getInt("decimal_places"), groups(conn, id)));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("读取教务课程失败", e);
        }
    }

    private List<GroupProgress> groups(Connection conn, long courseId) throws SQLException {
        try (var ps = conn.prepareStatement("""
                SELECT cl.id, cl.name, gs.id AS sheet_id, gs.status, gs.confirmed_at IS NOT NULL AS published,
                       COUNT(cm.id) AS members, COALESCE(summary.entered_count, 0) AS entered
                FROM course_member cm
                JOIN clazz cl ON cl.id = cm.class_snapshot_id
                LEFT JOIN grade_sheet gs ON gs.course_id = cm.course_id AND gs.class_id = cl.id
                LEFT JOIN grade_summary summary ON summary.sheet_id = gs.id
                WHERE cm.course_id = ?
                GROUP BY cl.id, cl.name, gs.id, gs.status, gs.confirmed_at, summary.entered_count
                ORDER BY cl.name, cl.id
                """)) {
            ps.setLong(1, courseId);
            List<GroupProgress> result = new ArrayList<>();
            try (var rows = ps.executeQuery()) {
                while (rows.next()) result.add(new GroupProgress(rows.getLong("id"), rows.getString("name"),
                        rows.getLong("sheet_id"), rows.getString("status"), rows.getBoolean("published"),
                        rows.getInt("members"), rows.getInt("entered")));
            }
            return result;
        }
    }

    public DeadlineChange setDeadline(long registrarId, long courseId, DeadlineChange change) {
        if (change == null) throw ApiException.badRequest("请提供录分截止时间");
        LocalDateTime before = parseDeadline(change.before());
        LocalDateTime deadline = parseDeadline(change.deadline());
        try (var conn = connections.open()) {
            requireScope(conn, registrarId, courseId);
            if (Objects.equals(before, deadline)) return change;
            try (var ps = conn.prepareStatement("""
                    UPDATE course SET entry_deadline = ? WHERE id = ? AND registrar_id = ? AND (entry_deadline <=> ?)
                    """)) {
                ps.setObject(1, deadline);
                ps.setLong(2, courseId);
                ps.setLong(3, registrarId);
                ps.setObject(4, before);
                if (ps.executeUpdate() == 0) throw ApiException.conflict("DEADLINE_CONFLICT", "录分期限已更新，请刷新后重试");
            }
            return change;
        } catch (SQLException e) {
            throw new IllegalStateException("设置录分期限失败", e);
        }
    }

    public record ArchiveEvent(long courseId, boolean archived, String operator, LocalDateTime createdAt,
                               String reason, int classCount) {}

    // 每个班级写一条设置日志，同一次归档或恢复只展示一次。
    public List<ArchiveEvent> archiveEvents(long registrar) {
        try (var conn = connections.open();
             var ps = conn.prepareStatement("""
                     SELECT l.course_id, l.old_value, l.new_value, a.display_name,
                            MIN(l.created_at) AS created_at, COUNT(DISTINCT l.class_id) AS class_count
                     FROM change_log l JOIN course c ON c.id = l.course_id
                     LEFT JOIN account a ON a.id = l.operator_id
                     WHERE c.registrar_id = ? AND l.action = 'setting'
                       AND ((l.old_value = '教学中' AND l.new_value = '已归档') OR l.old_value = '已归档')
                     GROUP BY l.course_id, l.batch_id, l.old_value, l.new_value, l.operator_id, a.display_name
                     ORDER BY MAX(l.id) DESC
                     """)) {
            ps.setLong(1, registrar);
            var events = new ArrayList<ArchiveEvent>();
            try (var rows = ps.executeQuery()) {
                while (rows.next()) {
                    boolean archived = "教学中".equals(rows.getString("old_value"));
                    events.add(new ArchiveEvent(rows.getLong("course_id"), archived, rows.getString("display_name"),
                            rows.getObject("created_at", LocalDateTime.class),
                            archived ? null : rows.getString("new_value"), rows.getInt("class_count")));
                }
            }
            return events;
        } catch (SQLException e) {
            throw new IllegalStateException("读取课程归档记录失败", e);
        }
    }

    public record ArchiveChange(Boolean archive, String reason) {}

    public void setArchive(long registrar, long courseId, ArchiveChange change) {
        if (change == null || change.archive() == null) throw ApiException.badRequest("请选择归档操作");
        String reason = change.reason() == null ? "" : change.reason().strip();
        if (!change.archive() && (reason.isEmpty() || reason.length() > 50)) {
            throw ApiException.badRequest("请填写 50 字以内的恢复说明");
        }
        try (var conn = connections.open()) {
            conn.setAutoCommit(false);
            try {
                LocalDateTime archivedAt = lockArchive(conn, registrar, courseId);
                if ((archivedAt != null) == change.archive()) return;
                var groups = groups(conn, courseId);
                if (change.archive() && (groups.isEmpty() || groups.stream().anyMatch(group -> !"confirmed".equals(group.status())))) {
                    throw ApiException.conflict("ARCHIVE_NOT_READY", "全部教学班完成确认后才能归档");
                }
                try (var ps = conn.prepareStatement("UPDATE course SET archived_at=? WHERE id=?")) {
                    ps.setObject(1, change.archive() ? LocalDateTime.now(CAMPUS_ZONE).withNano(0) : null);
                    ps.setLong(2, courseId);
                    ps.executeUpdate();
                }
                String batch = UUID.randomUUID().toString();
                var courses = new CourseDao();
                for (GroupProgress group : groups) {
                    courses.logSetting(conn, courseId, group.classId(), batch, registrar,
                            change.archive() ? "教学中" : "已归档",
                            change.archive() ? "已归档" : reason);
                }
                conn.commit();
            } catch (SQLException | RuntimeException error) {
                conn.rollback();
                throw error;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("更新课程归档状态失败", e);
        }
    }

    private LocalDateTime lockArchive(Connection conn, long registrar, long courseId) throws SQLException {
        try (var ps = conn.prepareStatement("SELECT archived_at FROM course WHERE id=? AND registrar_id=? FOR UPDATE")) {
            ps.setLong(1,courseId);
            ps.setLong(2,registrar);
            try (var rows = ps.executeQuery()) {
                if (!rows.next()) throw ApiException.forbidden("该课程不在您的教务管理范围内");
                return rows.getObject("archived_at", LocalDateTime.class);
            }
        }
    }

    private LocalDateTime parseDeadline(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            LocalDateTime time = LocalDateTime.parse(value.replace(' ', 'T'));
            if (time.getYear() < 2000 || time.getYear() > 2099 || time.getNano() != 0) {
                throw ApiException.badRequest("请选择 2000 到 2099 年的有效日期");
            }
            return time;
        } catch (DateTimeParseException e) {
            throw ApiException.badRequest("录分截止时间格式不正确");
        }
    }

    private void requireScope(Connection conn, long registrarId, long courseId) throws SQLException {
        try (var ps = conn.prepareStatement("SELECT id FROM course WHERE id = ? AND registrar_id = ?")) {
            ps.setLong(1, courseId);
            ps.setLong(2, registrarId);
            try (var rows = ps.executeQuery()) {
                if (!rows.next()) throw ApiException.forbidden("该课程不在您的教务管理范围内");
            }
        }
    }
}

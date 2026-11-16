package com.chasetj36.gradekeeper.service;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.SessionUser;
import java.sql.*;
import java.util.*;

/** Review submissions, replies and notifications commit together. No draft scores are returned. */
public class CommunicationService {
    interface Connections { Connection open() throws SQLException; }
    private final Connections connections;
    public CommunicationService() { this(DBUtil::getConnection); }
    CommunicationService(Connections connections) { this.connections = connections; }

    public static class Form {
        public Long courseId;
        public String message;
    }

    static String validateMessage(String value) {
        String text = value == null ? "" : value.strip();
        if (text.isEmpty() || text.length() > 1000)
            throw ApiException.badRequest("请填写 1–1000 字的内容");
        return text;
    }

    public List<Map<String, Object>> reviews(SessionUser user) {
        return transaction(c -> query(c,
            "SELECT id, course_id AS courseId, course_label AS courseLabel, student_name AS studentName, "
            + "published_score AS publishedScore, message, reply, status, "
            + "DATE_FORMAT(created_at,'%Y-%m-%d %H:%i') AS createdAt, "
            + "DATE_FORMAT(replied_at,'%Y-%m-%d %H:%i') AS repliedAt "
            + "FROM grade_review WHERE " + (user.isTeacher() ? "teacher_id" : "student_id")
            + "=? ORDER BY id DESC", user.getAccountId()));
    }

    public Map<String, Object> submit(SessionUser user, Form form) {
        if (user.isTeacher()) throw ApiException.forbidden("仅学生可提交复核申请");
        if (form == null || form.courseId == null || form.courseId <= 0)
            throw ApiException.badRequest("请选择课程");
        String message = validateMessage(form.message);
        return transaction(c -> {
            // Lock membership to serialize duplicate requests and coordinate member removal.
            List<Map<String, Object>> eligible = query(c,
                "SELECT c.teacher_id AS teacherId, CONCAT(c.code,' · ',c.name) AS label, "
                + "a.display_name AS studentName, g.published_score AS score "
                + "FROM course_member cm JOIN course c ON c.id=cm.course_id "
                + "JOIN account a ON a.id=cm.student_id "
                + "JOIN grade_sheet gs ON gs.course_id=c.id AND gs.class_id=cm.class_snapshot_id "
                + "JOIN grade g ON g.sheet_id=gs.id AND g.student_id=cm.student_id "
                + "WHERE cm.course_id=? AND cm.student_id=? AND gs.confirmed_at IS NOT NULL "
                + "AND g.published_score IS NOT NULL FOR UPDATE", form.courseId, user.getAccountId());
            if (eligible.isEmpty()) throw ApiException.forbidden("只能申请复核本人已加入课程的已公布成绩");
            if (!query(c, "SELECT id FROM grade_review WHERE course_id=? AND student_id=? AND status='pending'",
                    form.courseId, user.getAccountId()).isEmpty())
                throw ApiException.conflict("REVIEW_PENDING", "这门课已有待处理申请，请等待教师答复");
            Map<String, Object> row = eligible.get(0);
            execute(c, "INSERT INTO grade_review(course_id,student_id,teacher_id,course_label,student_name,published_score,message) "
                    + "VALUES(?,?,?,?,?,?,?)", form.courseId, user.getAccountId(), row.get("teacherId"),
                    row.get("label"), row.get("studentName"), row.get("score"), message);
            notify(c, ((Number)row.get("teacherId")).longValue(), "收到成绩复核申请",
                    row.get("studentName") + " 对 " + row.get("label") + " 提交了复核申请", "reviews");
            return Map.of("submitted", true);
        });
    }

    public Map<String, Object> reply(SessionUser user, long id, Form form) {
        if (!user.isTeacher()) throw ApiException.forbidden("仅任课教师可答复");
        String reply = validateMessage(form == null ? null : form.message);
        return transaction(c -> {
            List<Map<String, Object>> rows = query(c,
                "SELECT student_id AS studentId,course_label AS label,status FROM grade_review WHERE id=? AND teacher_id=? FOR UPDATE",
                id, user.getAccountId());
            if (rows.isEmpty()) throw ApiException.notFound("申请不存在或无权处理");
            Map<String, Object> row = rows.get(0);
            if (!"pending".equals(row.get("status")))
                throw ApiException.conflict("REVIEW_REPLIED", "该申请已答复，请刷新查看");
            execute(c, "UPDATE grade_review SET reply=?,status='replied',replied_at=NOW() WHERE id=? AND status='pending'", reply, id);
            notify(c, ((Number)row.get("studentId")).longValue(), "成绩复核已有答复",
                    row.get("label") + " 的复核申请已由教师答复，请查看处理说明", "reviews");
            return Map.of("replied", true);
        });
    }

    public Map<String, Object> notifications(SessionUser user) {
        return transaction(c -> {
            List<Map<String, Object>> count = query(c,
                    "SELECT COUNT(*) AS total,SUM(read_at IS NULL) AS unread FROM notification WHERE recipient_id=?", user.getAccountId());
            return Map.of("items", query(c,
                    "SELECT id,title,message,destination,read_at IS NOT NULL AS isRead,"
                    + "DATE_FORMAT(created_at,'%Y-%m-%d %H:%i') AS createdAt "
                    + "FROM notification WHERE recipient_id=? ORDER BY id DESC LIMIT 200", user.getAccountId()),
                    "unread", count.get(0).get("unread") == null ? 0 : count.get(0).get("unread"),
                    "total", count.get(0).get("total"));
        });
    }

    public Map<String, Object> markRead(SessionUser user, Long id) {
        return transaction(c -> {
            if (id == null) execute(c, "UPDATE notification SET read_at=COALESCE(read_at,NOW()) WHERE recipient_id=?", user.getAccountId());
            else {
                if (query(c, "SELECT id FROM notification WHERE id=? AND recipient_id=?", id, user.getAccountId()).isEmpty())
                    throw ApiException.notFound("通知不存在");
                execute(c, "UPDATE notification SET read_at=COALESCE(read_at,NOW()) WHERE id=? AND recipient_id=?", id, user.getAccountId());
            }
            return Map.of("read", true);
        });
    }

    public static void notify(Connection c, long recipient, String title, String message, String destination) throws SQLException {
        execute(c, "INSERT INTO notification(recipient_id,title,message,destination) VALUES(?,?,?,?)",
                recipient, title, message, destination);
    }

    public static void notifyPublication(Connection c, long sheetId) throws SQLException {
        execute(c, "INSERT INTO notification(recipient_id,title,message,destination) "
                + "SELECT g.student_id,'课程成绩已公布',CONCAT(c.code,' · ',c.name,' 的最终成绩已公布，请到我的课程与成绩查看'),'grades' "
                + "FROM grade g JOIN grade_sheet gs ON gs.id=g.sheet_id JOIN course c ON c.id=gs.course_id "
                + "WHERE gs.id=? AND g.published_score IS NOT NULL", sheetId);
    }

    static void execute(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement p = c.prepareStatement(sql)) {
            bind(p, args); p.executeUpdate();
        }
    }
    static List<Map<String, Object>> query(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement p = c.prepareStatement(sql)) {
            bind(p, args);
            try (ResultSet r = p.executeQuery()) {
                List<Map<String, Object>> rows = new ArrayList<>();
                while (r.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i=1; i<=r.getMetaData().getColumnCount(); i++)
                        row.put(r.getMetaData().getColumnLabel(i), r.getObject(i));
                    rows.add(row);
                }
                return rows;
            }
        }
    }
    private static void bind(PreparedStatement p, Object[] args) throws SQLException {
        for (int i=0; i<args.length; i++) p.setObject(i+1, args[i]);
    }
    private interface Work<T> { T run(Connection c) throws SQLException; }
    private <T> T transaction(Work<T> work) {
        try (Connection c = connections.open()) {
            boolean previous = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                T result = work.run(c); c.commit(); return result;
            } catch (SQLException | RuntimeException error) {
                try { c.rollback(); } catch (SQLException ignored) { }
                if (error instanceof SQLIntegrityConstraintViolationException)
                    throw ApiException.conflict("REVIEW_PENDING", "申请已提交，请刷新后查看");
                if (error instanceof RuntimeException runtime) throw runtime;
                throw new IllegalStateException("协作信息保存失败", error);
            } finally { c.setAutoCommit(previous); }
        } catch (SQLException error) { throw new IllegalStateException("协作服务暂时不可用", error); }
    }
}

package com.chasetj36.gradekeeper.dao;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.common.JsonUtil;
import com.chasetj36.gradekeeper.model.GradeSubmit;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class GradeCorrectionDao {
    public record Change(long studentId, String studentNo, String name, String before, String after,
                         String beforeParts, String afterParts) {}
    public record Review(long id, long courseId, long sheetId, String courseName, String className, String teacher,
                         String status, String reason, String submittedAt, String reviewNote, String studentNote, String reviewedAt,
                         List<Change> changes) {}
    public record Request(long sheetId, long teacherId, GradeSubmit body, List<Change> changes) {}
    public record Decision(Boolean approve, String note, String studentNote) {
        public Decision(Boolean approve, String note) { this(approve, note, null); }
    }

    private static final String REVIEW_QUERY = """
            SELECT r.id, r.course_id, r.sheet_id, r.status, r.reason, r.changes, r.review_note, r.student_note,
                   DATE_FORMAT(r.submitted_at, '%Y-%m-%d %H:%i:%s') AS submitted_at,
                   DATE_FORMAT(r.reviewed_at, '%Y-%m-%d %H:%i:%s') AS reviewed_at,
                   c.name AS course_name, cl.name AS class_name, a.display_name AS teacher
            FROM grade_correction r
            JOIN course c ON c.id = r.course_id
            JOIN grade_sheet gs ON gs.id = r.sheet_id
            JOIN clazz cl ON cl.id = gs.class_id
            JOIN account a ON a.id = r.teacher_id
            """;

    public long insert(Connection conn, GradeSheetDao.Header h, long teacher, GradeSubmit body, List<Change> changes) {
        try (var ps = conn.prepareStatement("""
                INSERT INTO grade_correction(course_id,sheet_id,teacher_id,reason,request_body,changes)
                VALUES (?,?,?,?,?,?)
                """, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1,h.getCourseId());
            ps.setLong(2,h.getSheetId());
            ps.setLong(3,teacher);
            ps.setString(4,body.getPublicationNote());
            ps.setString(5,JsonUtil.toJson(body));
            ps.setString(6,JsonUtil.toJson(changes));
            ps.executeUpdate();
            try (var rows = ps.getGeneratedKeys()) {
                if (!rows.next()) throw new IllegalStateException("更正申请缺少编号");
                return rows.getLong(1);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("保存更正申请失败", e);
        }
    }

    public boolean hasPending(Connection conn, long sheetId) {
        try (var ps = conn.prepareStatement("SELECT id FROM grade_correction WHERE pending_sheet_id = ?")) {
            ps.setLong(1,sheetId);
            try (var rows = ps.executeQuery()) { return rows.next(); }
        } catch (SQLException e) {
            throw new IllegalStateException("读取更正申请状态失败", e);
        }
    }

    public List<Review> bySheet(Connection conn, long sheetId) {
        return reviews(conn, REVIEW_QUERY + " WHERE r.sheet_id=? ORDER BY r.id DESC LIMIT 20", sheetId);
    }

    public List<Review> byRegistrar(Connection conn, long registrar, boolean history) {
        return reviews(conn, REVIEW_QUERY + (history
                ? " WHERE c.registrar_id=? AND r.status<>'pending' ORDER BY r.id DESC LIMIT 100"
                : " WHERE c.registrar_id=? AND r.status='pending' ORDER BY r.id ASC"), registrar);
    }

    private List<Review> reviews(Connection conn, String sql, long id) {
        List<Review> result = new ArrayList<>();
        try (var ps = conn.prepareStatement(sql)) {
            ps.setLong(1,id);
            try (var rows = ps.executeQuery()) {
                while (rows.next()) result.add(new Review(rows.getLong("id"),rows.getLong("course_id"),
                        rows.getLong("sheet_id"),rows.getString("course_name"),rows.getString("class_name"),
                        rows.getString("teacher"),rows.getString("status"),rows.getString("reason"),
                        rows.getString("submitted_at"),rows.getString("review_note"),rows.getString("student_note"),rows.getString("reviewed_at"),readChanges(rows)));
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("读取更正申请失败", e);
        }
    }

    public Request forReviewer(Connection conn, long registrar, long id) {
        try (var ps = conn.prepareStatement("""
                SELECT r.sheet_id,r.teacher_id,r.status,r.request_body,r.changes
                FROM grade_correction r JOIN course c ON c.id=r.course_id
                WHERE r.id=? AND c.registrar_id=?
                """)) {
            ps.setLong(1,id);
            ps.setLong(2,registrar);
            try (var rows = ps.executeQuery()) {
                if (!rows.next()) throw ApiException.forbidden("该申请不在您的教务管理范围内");
                if (!"pending".equals(rows.getString("status"))) throw ApiException.conflict("CORRECTION_RESOLVED", "该申请已处理");
                return new Request(rows.getLong("sheet_id"),rows.getLong("teacher_id"),
                        JsonUtil.fromJson(rows.getString("request_body"),GradeSubmit.class),readChanges(rows));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("读取待审批成绩失败", e);
        }
    }

    public void resolve(Connection conn, long id, long registrar, boolean approved, String note, String studentNote) {
        try (var ps = conn.prepareStatement("""
                UPDATE grade_correction SET status=?, reviewer_id=?, review_note=?, student_note=?, reviewed_at=NOW()
                WHERE id=? AND status='pending'
                """)) {
            ps.setString(1,approved ? "approved" : "rejected");
            ps.setLong(2,registrar);
            ps.setString(3,note);
            ps.setString(4,studentNote);
            ps.setLong(5,id);
            if (ps.executeUpdate()!=1) throw ApiException.conflict("CORRECTION_RESOLVED","该申请已处理");
        } catch (SQLException e) {
            throw new IllegalStateException("保存审批结果失败", e);
        }
    }

    private List<Change> readChanges(ResultSet rows) throws SQLException {
        return List.of(JsonUtil.fromJson(rows.getString("changes"),Change[].class));
    }
}

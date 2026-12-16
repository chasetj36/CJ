package com.chasetj36.gradekeeper.service;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.db.DBUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class ExamAssessmentService {
    private static final Set<String> STATUS = Set.of("absent", "deferred");
    private static final Set<String> SCORED = Set.of("makeup", "retake", "deferred_exam");
    private final SheetService.ConnectionProvider connections;

    public record Entry(Long studentId, String kind, BigDecimal score, String note) {}
    public record Decision(Long attemptId, Long before, BigDecimal finalScore, String note) {}
    public record Attempt(long id, long studentId, String kind, BigDecimal score, String note, String recordedAt) {}
    public record Result(long id, long studentId, long attemptId, String kind, BigDecimal score, String note, String publishedAt) {}
    public record Student(long studentId, String studentNo, String name, BigDecimal original,
                          List<Attempt> attempts, List<Result> decisions) {}
    private record Scope(BigDecimal maximum, int decimals, long courseId) {}

    public ExamAssessmentService() { this(DBUtil::getConnection); }
    ExamAssessmentService(SheetService.ConnectionProvider connections) { this.connections = connections; }

    public List<Student> records(long actor, long sheetId, boolean office) {
        return inTransaction(conn -> {
            scope(conn, actor, sheetId, office);
            var students = new LinkedHashMap<Long, Student>();
            try (var ps = conn.prepareStatement("""
                    SELECT g.student_id, s.student_no, a.display_name, g.published_score
                    FROM grade g JOIN grade_sheet gs ON gs.id=g.sheet_id
                    JOIN course_member cm ON cm.course_id=gs.course_id AND cm.class_snapshot_id=gs.class_id AND cm.student_id=g.student_id
                    JOIN student s ON s.account_id=g.student_id JOIN account a ON a.id=g.student_id
                    WHERE g.sheet_id=? ORDER BY s.student_no
                    """)) {
                ps.setLong(1,sheetId);
                try (var rows = ps.executeQuery()) {
                    while (rows.next()) {
                        long id = rows.getLong("student_id");
                        students.put(id,new Student(id,rows.getString("student_no"),rows.getString("display_name"),
                                rows.getBigDecimal("published_score"),new ArrayList<>(),new ArrayList<>()));
                    }
                }
            }
            try (var ps = conn.prepareStatement("""
                    SELECT id,student_id,kind,score,note,DATE_FORMAT(recorded_at,'%Y-%m-%d %H:%i:%s') AS recorded_at
                    FROM grade_exam_attempt WHERE sheet_id=? ORDER BY id DESC
                    """)) {
                ps.setLong(1,sheetId);
                try (var rows = ps.executeQuery()) {
                    while (rows.next()) {
                        long id = rows.getLong("student_id");
                        Student student = students.get(id);
                        if (student != null) student.attempts().add(new Attempt(rows.getLong("id"),id,rows.getString("kind"),
                                rows.getBigDecimal("score"),rows.getString("note"),rows.getString("recorded_at")));
                    }
                }
            }
            try (var ps = conn.prepareStatement("""
                    SELECT d.id,d.student_id,d.attempt_id,a.kind,d.final_score,d.note,
                           DATE_FORMAT(d.published_at,'%Y-%m-%d %H:%i:%s') AS published_at
                    FROM grade_exam_decision d JOIN grade_exam_attempt a ON a.id=d.attempt_id
                    WHERE d.sheet_id=? ORDER BY d.id DESC
                    """)) {
                ps.setLong(1,sheetId);
                try (var rows = ps.executeQuery()) {
                    while (rows.next()) {
                        long id = rows.getLong("student_id");
                        Student student = students.get(id);
                        if (student != null) student.decisions().add(new Result(rows.getLong("id"),id,rows.getLong("attempt_id"),
                                rows.getString("kind"),rows.getBigDecimal("final_score"),rows.getString("note"),rows.getString("published_at")));
                    }
                }
            }
            return List.copyOf(students.values());
        });
    }

    public void record(long teacher, long sheetId, Entry form) {
        if (form == null || form.studentId() == null || form.kind() == null
                || (!STATUS.contains(form.kind()) && !SCORED.contains(form.kind()))) {
            throw ApiException.badRequest("请选择学生和考试类型");
        }
        String note = note(form.note());
        inTransaction(conn -> {
            Scope scope = scope(conn, teacher, sheetId, false);
            requireMember(conn, sheetId, form.studentId());
            validateScore(form.score(), scope.maximum(), 2, SCORED.contains(form.kind()));
            try (var ps = conn.prepareStatement("""
                    INSERT INTO grade_exam_attempt(sheet_id,student_id,kind,score,note,recorded_by) VALUES(?,?,?,?,?,?)
                    """)) {
                ps.setLong(1,sheetId); ps.setLong(2,form.studentId()); ps.setString(3,form.kind());
                ps.setBigDecimal(4,form.score()); ps.setString(5,note); ps.setLong(6,teacher);
                ps.executeUpdate();
            }
            return null;
        });
    }

    public void publish(long registrar, long sheetId, Decision form) {
        if (form == null || form.attemptId() == null) throw ApiException.badRequest("请选择最终结果来源");
        String note = note(form.note());
        inTransaction(conn -> {
            Scope scope = scope(conn, registrar, sheetId, true);
            long studentId;
            String kind;
            try (var ps = conn.prepareStatement("SELECT student_id,kind FROM grade_exam_attempt WHERE sheet_id=? AND id=?")) {
                ps.setLong(1,sheetId); ps.setLong(2,form.attemptId());
                try (var rows = ps.executeQuery()) {
                    if (!rows.next()) throw ApiException.notFound("找不到本班的考试记录");
                    studentId = rows.getLong(1);
                    kind = rows.getString(2);
                }
            }
            requireMember(conn, sheetId, studentId);
            validateScore(form.finalScore(), scope.maximum(), scope.decimals(), SCORED.contains(kind));
            try (var ps = conn.prepareStatement("SELECT decision_id FROM grade_effective WHERE sheet_id=? AND student_id=?")) {
                ps.setLong(1,sheetId); ps.setLong(2,studentId);
                try (var rows = ps.executeQuery()) {
                    if (!rows.next() || !Objects.equals(rows.getObject(1,Long.class),form.before())) {
                        throw ApiException.conflict("EXAM_RESULT_CHANGED","已有新的公示结果，请刷新后核对");
                    }
                }
            }
            try (var ps = conn.prepareStatement("""
                    INSERT INTO grade_exam_decision(sheet_id,student_id,attempt_id,final_score,decimal_places,note,approved_by)
                    VALUES(?,?,?,?,?,?,?)
                    """)) {
                ps.setLong(1,sheetId); ps.setLong(2,studentId); ps.setLong(3,form.attemptId());
                ps.setBigDecimal(4,form.finalScore()); ps.setInt(5,scope.decimals()); ps.setString(6,note); ps.setLong(7,registrar);
                ps.executeUpdate();
            }
            CommunicationService.notify(conn, studentId, "考试结果已公布",
                    "教务已确认一项考试结果，请在课程成绩中查看。", "grades", scope.courseId());
            return null;
        });
    }

    private Scope scope(Connection conn, long actor, long sheetId, boolean office) throws SQLException {
        String owner = office ? "c.registrar_id" : "c.teacher_id";
        try (var ps = conn.prepareStatement("""
                SELECT c.max_score,c.decimal_places,c.id FROM grade_sheet gs JOIN course c ON c.id=gs.course_id
                WHERE gs.id=? AND c.registrar_id IS NOT NULL AND
                """ + owner + "=? FOR UPDATE")) {
            ps.setLong(1,sheetId); ps.setLong(2,actor);
            try (var rows = ps.executeQuery()) {
                if (!rows.next()) throw ApiException.forbidden("该成绩单不在当前考试管理范围内");
                return new Scope(rows.getBigDecimal(1),rows.getInt(2),rows.getLong(3));
            }
        }
    }

    private void requireMember(Connection conn, long sheetId, long studentId) throws SQLException {
        try (var ps = conn.prepareStatement("""
                SELECT g.id FROM grade_sheet gs JOIN grade g ON g.sheet_id=gs.id
                JOIN course_member cm ON cm.course_id=gs.course_id AND cm.class_snapshot_id=gs.class_id AND cm.student_id=g.student_id
                WHERE gs.id=? AND g.student_id=?
                """)) {
            ps.setLong(1,sheetId); ps.setLong(2,studentId);
            try (var rows = ps.executeQuery()) {
                if (!rows.next()) throw ApiException.badRequest("该学生不属于本班成绩单");
            }
        }
    }
    private String note(String raw) {
        String note = raw == null ? "" : raw.strip();
        if (note.length() > 500) throw ApiException.badRequest("说明最多 500 字");
        return note;
    }
    private void validateScore(BigDecimal score, BigDecimal maximum, int decimals, boolean scored) {
        if (!scored) {
            if (score != null) throw ApiException.badRequest("缺考和缓考只记录状态");
        } else if (score == null || score.signum() < 0 || score.compareTo(maximum) > 0
                || score.stripTrailingZeros().scale() > decimals) {
            throw ApiException.badRequest("成绩须为 0 到 " + maximum.stripTrailingZeros().toPlainString() + " 分，小数最多 " + decimals + " 位");
        }
    }

    private <T> T inTransaction(Work<T> work) {
        try (Connection conn = connections.open()) {
            conn.setAutoCommit(false);
            try {
                T result = work.run(conn);
                conn.commit();
                return result;
            } catch (SQLException | RuntimeException error) {
                conn.rollback();
                throw error;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("处理考试记录失败",e);
        }
    }

    @FunctionalInterface private interface Work<T> { T run(Connection conn) throws SQLException; }
}

package com.chasetj36.gradekeeper.service;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.dao.MyDao;
import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.Role;
import com.chasetj36.gradekeeper.model.SessionUser;
import com.chasetj36.gradekeeper.model.StudentPublication;
import java.sql.*;
import java.util.*;
import static com.chasetj36.gradekeeper.service.CommunicationService.query;
import static com.chasetj36.gradekeeper.service.CommunicationService.execute;

public class StudentExtensionService {
    interface Connections { Connection open() throws SQLException; }
    private final Connections connections;
    public StudentExtensionService() { this(DBUtil::getConnection); }
    StudentExtensionService(Connections connections) { this.connections=connections; }
    public static class Form {
        public Long teacherId;
        public String fieldKey, value, reason, decision, reply;
    }
    private static final Map<String,String> FIELDS=Map.of("name","姓名","studentNo","学号","classId","当前班级","gender","性别");
    private static void student(SessionUser u) {
        if(u.isTeacher()) throw ApiException.forbidden("仅学生可使用此功能");
    }
    private static String text(String raw,int max,String label) {
        String value=raw==null?"":raw.strip();
        if(value.isEmpty()||value.length()>max) throw ApiException.badRequest(label+"须为 1–"+max+" 字");
        return value;
    }
    private Map<String,Object> profile(Connection c,long id) throws SQLException {
        List<Map<String,Object>> rows=query(c,
            "SELECT s.student_no AS studentNo,s.gender,s.class_id AS classId,cl.name AS className,a.display_name AS name "
            + "FROM student s JOIN account a ON a.id=s.account_id JOIN clazz cl ON cl.id=s.class_id "
            + "WHERE s.account_id=? FOR UPDATE",id);
        if(rows.isEmpty()) throw ApiException.notFound("学生档案不存在");
        return rows.get(0);
    }
    public Map<String,Object> options(SessionUser u) {
        student(u);
        return tx(c->Map.of("profile",profile(c,u.getAccountId()),
            "teachers",query(c,"SELECT a.id,a.display_name AS name FROM account a WHERE a.role='teacher' "
                + "ORDER BY EXISTS(SELECT 1 FROM course c JOIN course_member cm ON cm.course_id=c.id "
                + "WHERE c.teacher_id=a.id AND cm.student_id=?) DESC,a.id",u.getAccountId()),
            "classes",query(c,"SELECT id,name FROM clazz ORDER BY class_no,id")));
    }
    public List<Map<String,Object>> requests(SessionUser u) {
        return tx(c->query(c,"SELECT r.id,r.student_id AS studentId,r.field_key AS fieldKey,r.before_label AS beforeLabel,"
            + "r.requested_label AS requestedLabel,r.reason,r.reply,r.status,s.display_name AS studentName,"
            + "t.display_name AS teacherName,DATE_FORMAT(r.created_at,'%Y-%m-%d %H:%i') AS createdAt,"
            + "DATE_FORMAT(r.processed_at,'%Y-%m-%d %H:%i') AS processedAt "
            + "FROM profile_request r LEFT JOIN account s ON s.id=r.student_id LEFT JOIN account t ON t.id=r.teacher_id "
            + "WHERE "+(u.isTeacher()?"r.teacher_id":"r.student_id")+"=? ORDER BY r.id DESC",u.getAccountId()));
    }
    public Map<String,Object> submit(SessionUser u,Form f) {
        student(u);
        if(f==null||f.fieldKey==null||!FIELDS.containsKey(f.fieldKey)||f.teacherId==null)
            throw ApiException.badRequest("请选择纠错字段和受理教师");
        String reason=text(f.reason,1000,"纠错说明");
        String value=text(f.value,"studentNo".equals(f.fieldKey)?20:"name".equals(f.fieldKey)?50:20,"建议值");
        if("studentNo".equals(f.fieldKey)&&value.chars().anyMatch(Character::isWhitespace))
            throw ApiException.badRequest("学号不能包含空格");
        return tx(c->{
            Map<String,Object> p=profile(c,u.getAccountId());
            if(query(c,"SELECT id FROM account WHERE id=? AND role='teacher'",f.teacherId).isEmpty())
                throw ApiException.badRequest("受理教师不存在");
            if(!query(c,"SELECT id FROM profile_request WHERE student_id=? AND field_key=? AND status='pending'",
                    u.getAccountId(),f.fieldKey).isEmpty())
                throw ApiException.conflict("PROFILE_PENDING","该字段已有待处理申请，请等待教师处理");
            String before=String.valueOf(p.get(f.fieldKey)),beforeLabel="classId".equals(f.fieldKey)?String.valueOf(p.get("className")):before;
            String requestedLabel=value,requestedValue=value;
            if("gender".equals(f.fieldKey)) {
                requestedValue=ContactProfileService.gender("未填写".equals(value)?"":value);
                requestedLabel=requestedValue.isEmpty()?"未填写":requestedValue;
                beforeLabel=before.isEmpty()?"未填写":before;
            }
            if("classId".equals(f.fieldKey)) {
                long classId;
                try {classId=Long.parseLong(value);}catch(NumberFormatException e){throw ApiException.badRequest("请选择目标班级");}
                List<Map<String,Object>> rows=query(c,"SELECT id,name FROM clazz WHERE id=?",classId);
                if(rows.isEmpty()) throw ApiException.badRequest("目标班级不存在");
                requestedLabel=String.valueOf(rows.get(0).get("name"));
                requestedValue=String.valueOf(((Number)rows.get(0).get("id")).longValue());
            }
            if(before.equals(requestedValue)) throw ApiException.badRequest("建议值与当前资料一致");
            long requestId=CommunicationService.insertRequest(c,"INSERT INTO profile_request(student_id,teacher_id,field_key,before_value,before_label,requested_value,requested_label,reason) "
                + "VALUES(?,?,?,?,?,?,?,?)",u.getAccountId(),f.teacherId,f.fieldKey,before,beforeLabel,requestedValue,requestedLabel,reason);
            CommunicationService.notify(c,f.teacherId,"收到资料纠错申请",p.get("name")+" 申请更正"+FIELDS.get(f.fieldKey),"profile",requestId);
            return Map.of("submitted",true);
        });
    }
    public Map<String,Object> process(SessionUser u,long id,Form f) {
        if(!u.isTeacher())throw ApiException.forbidden("仅受理教师可处理");
        if(f==null||!("approve".equals(f.decision)||"reject".equals(f.decision)))
            throw ApiException.badRequest("请选择批准或驳回");
        String reply="reject".equals(f.decision)?text(f.reply,1000,"处理说明"):
            (f.reply==null||f.reply.isBlank()?"已核对并更正资料":text(f.reply,1000,"处理说明"));
        return tx(c->{
            List<Map<String,Object>> rows=query(c,"SELECT * FROM profile_request WHERE id=? AND teacher_id=? FOR UPDATE",id,u.getAccountId());
            if(rows.isEmpty())throw ApiException.notFound("申请不存在或无权处理");
            Map<String,Object> r=rows.get(0);
            if(!"pending".equals(r.get("status")))throw ApiException.conflict("PROFILE_PROCESSED","申请已处理，请刷新");
            long studentId=((Number)r.get("student_id")).longValue();
            String field=String.valueOf(r.get("field_key")),value=String.valueOf(r.get("requested_value"));
            if("approve".equals(f.decision)){
                Map<String,Object> latest=profile(c,studentId);
                if(!String.valueOf(latest.get(field)).equals(String.valueOf(r.get("before_value"))))
                    throw ApiException.conflict("PROFILE_CHANGED","档案已被更新，请核对最新资料；可驳回并说明原因");
                if("name".equals(field))execute(c,"UPDATE account SET display_name=? WHERE id=? AND role='student'",value,studentId);
                else if("studentNo".equals(field)){
                    if(!query(c,"SELECT account_id FROM student WHERE student_no=? AND account_id<>?",value,studentId).isEmpty())
                        throw ApiException.conflict("STUDENT_NO_TAKEN","该学号已被其他学生占用");
                    execute(c,"UPDATE student SET student_no=? WHERE account_id=?",value,studentId);
                }else if("gender".equals(field)){
                    execute(c,"UPDATE student SET gender=? WHERE account_id=?",ContactProfileService.gender(value),studentId);
                }else{
                    if(query(c,"SELECT id FROM clazz WHERE id=?",value).isEmpty())throw ApiException.badRequest("目标班级已不存在");
                    execute(c,"UPDATE student SET class_id=? WHERE account_id=?",value,studentId);
                }
            }
            String status="approve".equals(f.decision)?"approved":"rejected";
            execute(c,"UPDATE profile_request SET status=?,reply=?,processed_at=NOW() WHERE id=?",status,reply,id);
            CommunicationService.notify(c,studentId,"资料纠错申请已处理",FIELDS.get(field)+"纠错申请已"+("approved".equals(status)?"批准":"驳回")+"，请查看处理说明","profile",id);
            return Map.of("status",status);
        });
    }
    public List<StudentPublication> publications(SessionUser u, long courseId) {
        return publications(u, courseId, null);
    }

    public List<StudentPublication> publications(SessionUser u, long courseId, Long publicationId) {
        if (u.getRole() != Role.STUDENT) {
            throw ApiException.forbidden("仅学生可使用此功能");
        }
        return tx(c -> {
            var history = MyDao.listPublications(c, u.getAccountId(), courseId);
            if (publicationId != null && history.stream().noneMatch(record -> record.id() == publicationId)) {
                throw ApiException.notFound("该公布记录已失效或无权查看");
            }
            return history;
        });
    }
    /** All reads share the same transaction. Never return the batch or either internal note. */
    public Map<String,Object> progress(SessionUser user, long courseId) {
        if (user.getRole() != Role.STUDENT) throw ApiException.forbidden("仅学生可查看本人进度");
        long student = user.getAccountId();
        return tx(c -> {
            var course = MyDao.listCourses(c, student).stream()
                    .filter(item -> item.getCourseId() == courseId && item.isPublished())
                    .findFirst().orElseThrow(() -> ApiException.forbidden("只能查看本人已公布课程"));
            var corrections = query(c, """
                    SELECT r.status, DATE_FORMAT(r.submitted_at,'%Y-%m-%d %H:%i:%s') AS submittedAt,
                           DATE_FORMAT(r.reviewed_at,'%Y-%m-%d %H:%i:%s') AS reviewedAt,
                           CASE WHEN r.status<>'pending' THEN r.student_note END AS studentNote,
                           CASE WHEN r.status='approved' THEN x.prior END AS oldScore,
                           CASE WHEN r.status='approved' THEN x.result_score END AS newScore,
                           CASE WHEN r.status='approved' THEN x.prior_parts END AS oldParts,
                           CASE WHEN r.status='approved' THEN x.result_parts END AS newParts
                    FROM grade_correction r
                    JOIN JSON_TABLE(r.changes, '$[*]' COLUMNS (
                         sid BIGINT PATH '$.studentId', prior VARCHAR(32) PATH '$.before',
                         result_score VARCHAR(32) PATH '$.after', prior_parts TEXT PATH '$.beforeParts',
                         result_parts TEXT PATH '$.afterParts')) x ON x.sid=?
                    WHERE r.course_id=? ORDER BY r.id DESC
                    """, student, courseId);
            var publications = query(c, """
                    SELECT p.score,p.source,DATE_FORMAT(p.published_at,'%Y-%m-%d %H:%i:%s') AS publishedAt,
                           IF(r.id IS NULL,0,1) AS corrected
                    FROM grade_publication p LEFT JOIN grade_correction r
                      ON r.sheet_id=p.sheet_id AND r.status='approved'
                      AND JSON_EXTRACT(r.request_body,'$.version')+1=p.sheet_version
                    WHERE p.student_id=? AND p.course_id=? ORDER BY p.id DESC
                    """, student, courseId);
            var reviews = query(c, """
                    SELECT DATE_FORMAT(created_at,'%Y-%m-%d %H:%i:%s') AS submittedAt,
                           DATE_FORMAT(replied_at,'%Y-%m-%d %H:%i:%s') AS repliedAt
                    FROM grade_review WHERE student_id=? AND course_id=? ORDER BY id DESC
                    """, student, courseId);
            var exams = query(c, """
                    SELECT a.kind,d.final_score AS score,DATE_FORMAT(d.published_at,'%Y-%m-%d %H:%i:%s') AS publishedAt
                    FROM grade_exam_decision d JOIN grade_exam_attempt a ON a.id=d.attempt_id
                    JOIN grade_sheet gs ON gs.id=d.sheet_id
                    WHERE d.student_id=? AND gs.course_id=? ORDER BY d.id DESC
                    """, student, courseId);
            return Map.of("course",course, "corrections",corrections, "publications",publications,
                    "reviews",reviews, "exams",exams);
        });
    }

    public static void recordPublication(Connection c,long sheetId,String rawNote) throws SQLException {
        String note=rawNote==null?"":rawNote.strip();
        if(note.length()>500)throw ApiException.badRequest("公布说明最多 500 字");
        List<Map<String,Object>> changed=query(c,"SELECT COUNT(*) AS count FROM grade WHERE sheet_id=? AND published_score IS NOT NULL AND NOT(score <=> published_score)",sheetId);
        if(((Number)changed.get(0).get("count")).longValue()>0&&note.isEmpty())
            throw ApiException.badRequest("重新公布涉及改分，请填写面向学生的更正说明");
        execute(c,"INSERT INTO grade_publication(sheet_id,course_id,student_id,sheet_version,course_label,teacher_name,"
            + "score,usual_score,exam_score,usual_weight,component_detail,decimal_places,note,source,published_at) "
            + "SELECT gs.id,c.id,g.student_id,gs.version,CONCAT(c.code,' · ',c.name),a.display_name,g.score,g.usual_score,g.exam_score,g.usual_weight,g.component_detail,"
            + "GREATEST(c.decimal_places,CASE WHEN MOD(g.score,1)=0 THEN 0 WHEN MOD(g.score*10,1)=0 THEN 1 ELSE 2 END),"
            + "?,'confirmed',gs.confirmed_at FROM grade g JOIN grade_sheet gs ON gs.id=g.sheet_id "
            + "JOIN course c ON c.id=gs.course_id JOIN account a ON a.id=c.teacher_id WHERE gs.id=? AND g.score IS NOT NULL",note,sheetId);
    }
    private interface Work<T>{T run(Connection c)throws SQLException;}
    private <T>T tx(Work<T> work) {
        try(Connection c=connections.open()){
            boolean auto=c.getAutoCommit();c.setAutoCommit(false);
            try{T result=work.run(c);c.commit();return result;}
            catch(SQLException|RuntimeException e){
                try{c.rollback();}catch(SQLException ignored){}
                if(e instanceof SQLIntegrityConstraintViolationException)
                    throw ApiException.conflict("PROFILE_CONFLICT","资料存在冲突或重复申请，请刷新核对");
                if(e instanceof RuntimeException r)throw r;
                throw new IllegalStateException("学生协作操作失败",e);
            }finally{c.setAutoCommit(auto);}
        }catch(SQLException e){throw new IllegalStateException("学生协作服务暂时不可用",e);}
    }
}

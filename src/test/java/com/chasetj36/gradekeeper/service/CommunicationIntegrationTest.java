package com.chasetj36.gradekeeper.service;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.Role;
import com.chasetj36.gradekeeper.model.SessionUser;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import java.lang.reflect.*;
import java.sql.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named="gk.integration", matches="true")
class CommunicationIntegrationTest {
    Connection physical;
    CommunicationService service;
    SessionUser student, teacher, otherTeacher;
    long course, sheet;
    @BeforeEach void setup() throws Exception {
        physical=DBUtil.getConnection(); physical.setAutoCommit(false);
        long studentId=number("SELECT account_id FROM student ORDER BY account_id LIMIT 1");
        long teacherId=number("SELECT id FROM account WHERE role='teacher' ORDER BY id LIMIT 1");
        long classId=number("SELECT class_id FROM student WHERE account_id="+studentId);
        student=new SessionUser(studentId,"test-student","Test Student",Role.STUDENT,false);
        teacher=new SessionUser(teacherId,"test-teacher","Test Teacher",Role.TEACHER,false);
        otherTeacher=new SessionUser(999999,"other","Other",Role.TEACHER,false);
        course=insert("INSERT INTO course(code,name,teacher_id) VALUES(?,?,?)","T-"+UUID.randomUUID().toString().substring(0,12),"Temporary review test",teacherId);
        update("INSERT INTO course_member(course_id,student_id,class_snapshot_id) VALUES(?,?,?)",course,studentId,classId);
        sheet=insert("INSERT INTO grade_sheet(course_id,class_id,status,confirmed_by,confirmed_at) VALUES(?,?,'confirmed',?,NOW())",course,classId,teacherId);
        update("INSERT INTO grade(sheet_id,student_id,score,published_score) VALUES(?,?,17,80)",sheet,studentId);
        Connection borrowed=(Connection)Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class<?>[]{Connection.class},(p,m,a)->{
            if (Set.of("close","commit","rollback").contains(m.getName())) return null;
            try { return m.invoke(physical,a); } catch(InvocationTargetException e){throw e.getCause();}
        });
        service=new CommunicationService(()->borrowed);
    }
    @AfterEach void cleanup() throws Exception { if(physical!=null){ physical.rollback(); physical.close(); } }
    CommunicationService.Form form(String text) { var f=new CommunicationService.Form();f.courseId=course;f.message=text;return f; }
    long reviewId() { return ((Number)service.reviews(student).stream().filter(r->((Number)r.get("courseId")).longValue()==course).findFirst().orElseThrow().get("id")).longValue(); }

    Map<?, ?> latestNotice() {
        return (Map<?, ?>)((List<?>)service.notifications(student).get("items")).get(0);
    }

    @Test void submitReplyAndNotificationsStayScoped() throws Exception {
        service.submit(student,form("Please check question 2"));
        var notice=(Map<?,?>)((List<?>)service.notifications(teacher).get("items")).get(0);
        assertEquals("reviews",notice.get("targetType"));
        assertEquals(String.valueOf(reviewId()),notice.get("targetId"));
        var own=service.reviews(student).stream().filter(r->((Number)r.get("courseId")).longValue()==course).findFirst().orElseThrow();
        assertEquals(0,new java.math.BigDecimal("80").compareTo((java.math.BigDecimal)own.get("publishedScore")));
        assertTrue(service.reviews(otherTeacher).isEmpty());
        assertEquals("REVIEW_PENDING",assertThrows(ApiException.class,()->service.submit(student,form("duplicate"))).getCode());
        assertEquals(404,assertThrows(ApiException.class,()->service.reply(otherTeacher,reviewId(),form("No"))).getStatus());
        long before=number("SELECT COUNT(*) FROM notification WHERE recipient_id="+student.getAccountId());
        service.reply(teacher,reviewId(),form("Checked; the published mark is correct."));
        assertEquals(before+1,number("SELECT COUNT(*) FROM notification WHERE recipient_id="+student.getAccountId()));
        assertEquals("reviews", latestNotice().get("targetType"));
        assertEquals(String.valueOf(reviewId()), latestNotice().get("targetId"));
        var otherStudent = new SessionUser(999999, "other-student", "Other Student", Role.STUDENT, false);
        assertTrue(service.reviews(otherStudent).isEmpty());
        assertEquals(List.of(), service.notifications(otherStudent).get("items"));
        assertEquals("REVIEW_REPLIED",assertThrows(ApiException.class,()->service.reply(teacher,reviewId(),form("Again"))).getCode());
        assertEquals(17,number("SELECT score FROM grade WHERE sheet_id="+sheet));
        assertEquals(80,number("SELECT published_score FROM grade WHERE sheet_id="+sheet));
    }
    @Test void rolesCannotImpersonateEachOther() {
        assertEquals(403,assertThrows(ApiException.class,()->service.submit(teacher,form("x"))).getStatus());
        assertEquals(403,assertThrows(ApiException.class,()->service.reply(student,1,form("x"))).getStatus());
    }
    @Test void onlyJoinedPublishedCoursesCanBeReviewed() throws Exception {
        update("UPDATE grade SET published_score=NULL WHERE sheet_id=?",sheet);
        assertEquals(403,assertThrows(ApiException.class,()->service.submit(student,form("x"))).getStatus());
        update("UPDATE grade SET published_score=80 WHERE sheet_id=?",sheet);
        update("DELETE FROM course_member WHERE course_id=?",course);
        assertEquals(403,assertThrows(ApiException.class,()->service.submit(student,form("x"))).getStatus());
    }
    @Test void notificationsCannotBeReadByAnotherAccount() throws Exception {
        CommunicationService.notify(physical,student.getAccountId(),"Test","Message","reviews");
        assertEquals("reviews", latestNotice().get("destination"));
        assertFalse(latestNotice().containsKey("targetId"));
        long id=number("SELECT MAX(id) FROM notification WHERE recipient_id="+student.getAccountId());
        assertEquals(404,assertThrows(ApiException.class,()->service.markRead(teacher,id)).getStatus());
        service.markRead(student,id);
        assertEquals(1,number("SELECT read_at IS NOT NULL FROM notification WHERE id="+id));
    }
    @Test void publicationOnlyNotifiesMembersWithPublishedScores() throws Exception {
        long before=number("SELECT COUNT(*) FROM notification WHERE recipient_id="+student.getAccountId());
        CommunicationService.notifyPublication(physical,sheet);
        assertEquals(before+1,number("SELECT COUNT(*) FROM notification WHERE recipient_id="+student.getAccountId()));
        assertEquals("grades", latestNotice().get("targetType"));
        assertEquals(String.valueOf(course), latestNotice().get("targetId"));
        update("UPDATE grade SET published_score=NULL WHERE sheet_id=?",sheet);
        CommunicationService.notifyPublication(physical,sheet);
        assertEquals(before+1,number("SELECT COUNT(*) FROM notification WHERE recipient_id="+student.getAccountId()));
    }
    long number(String sql) throws Exception {try(Statement s=physical.createStatement();ResultSet r=s.executeQuery(sql)){r.next();return r.getLong(1);} }
    void update(String sql,Object...args)throws Exception{try(PreparedStatement s=physical.prepareStatement(sql)){for(int i=0;i<args.length;i++)s.setObject(i+1,args[i]);s.executeUpdate();}}
    long insert(String sql,Object...args)throws Exception{try(PreparedStatement s=physical.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){for(int i=0;i<args.length;i++)s.setObject(i+1,args[i]);s.executeUpdate();try(ResultSet r=s.getGeneratedKeys()){r.next();return r.getLong(1);}}}
}

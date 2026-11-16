package com.chasetj36.gradekeeper.service;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.SessionUser;
import java.sql.*;
import java.util.*;
import static com.chasetj36.gradekeeper.service.CommunicationService.query;
import static com.chasetj36.gradekeeper.service.CommunicationService.execute;

/** Student-owned contact changes and deduplicated teacher notifications are one transaction. */
public class ContactProfileService {
    interface Connections { Connection open() throws SQLException; }
    private final Connections connections;
    public ContactProfileService() { this(DBUtil::getConnection); }
    ContactProfileService(Connections connections) { this.connections=connections; }
    public static class Form { public String phone,email; public Integer version; }
    public static String gender(String value) {
        String normalized=value==null?"":value.strip();
        if(!Set.of("","男","女").contains(normalized))throw ApiException.badRequest("性别请选择男、女或未填写");
        return normalized;
    }
    private static String clean(String value){return value==null?"":value.strip();}
    static String phone(String value) {
        String v=clean(value);
        if(!v.isEmpty()&&(v.length()>20||!v.matches("[+0-9() -]+")||v.chars().filter(Character::isDigit).count()<7||v.chars().filter(Character::isDigit).count()>15))
            throw ApiException.badRequest("联系电话须包含7至15位数字，可包含+、空格、括号或短横线，总长度不超过20位");
        return v;
    }
    static String email(String value) {
        String v=clean(value);
        if(!v.isEmpty()&&(v.length()>254||!v.matches("[^@\\s<>]+@[^@\\s<>.]+(?:\\.[^@\\s<>.]+)+")))
            throw ApiException.badRequest("请填写有效的电子邮箱，最多254个字符");
        return v;
    }
    public Map<String,Object> update(SessionUser user,Form form) {
        if(user.isTeacher())throw ApiException.forbidden("仅学生可修改本人联系方式");
        if(form==null||form.version==null||form.version<0)throw ApiException.badRequest("请刷新后再修改联系方式");
        String phone=phone(form.phone),email=email(form.email);
        try(Connection c=connections.open()) {
            boolean auto=c.getAutoCommit();c.setAutoCommit(false);
            try {
                var rows=query(c,"SELECT s.phone,s.email,s.contact_version,a.display_name AS name,cl.name AS className FROM student s JOIN account a ON a.id=s.account_id JOIN clazz cl ON cl.id=s.class_id WHERE s.account_id=? FOR UPDATE",user.getAccountId());
                if(rows.isEmpty())throw ApiException.notFound("未找到本人档案");
                var before=rows.get(0);int version=((Number)before.get("contact_version")).intValue();
                if(version!=form.version)throw ApiException.conflict("CONTACT_CHANGED","联系方式已在其他页面更新，请重新读取最新资料后再修改");
                var changed=new ArrayList<String>();
                if(!Objects.equals(phone,clean((String)before.get("phone"))))changed.add("联系电话");
                if(!Objects.equals(email,clean((String)before.get("email"))))changed.add("电子邮箱");
                int notified=0;
                if(!changed.isEmpty()) {
                    execute(c,"UPDATE student SET phone=?,email=?,contact_version=contact_version+1,contact_updated_at=NOW() WHERE account_id=?",phone,email,user.getAccountId());
                    var teachers=query(c,"SELECT DISTINCT co.teacher_id AS teacherId FROM course_member cm JOIN course co ON co.id=cm.course_id JOIN account a ON a.id=co.teacher_id AND a.role='teacher' WHERE cm.student_id=?",user.getAccountId());
                    for(var teacher:teachers) {
                        CommunicationService.notify(c,((Number)teacher.get("teacherId")).longValue(),"学生联系方式已更新",before.get("name")+"（"+before.get("className")+"）更新了"+String.join("、",changed)+"，请查看学生资料。","student:"+user.getAccountId());
                    }
                    notified=teachers.size();
                }
                var profile=query(c,"SELECT s.student_no AS studentNo,a.display_name AS name,a.login_name AS loginName,cl.name AS className,s.gender,s.phone,s.email,s.contact_version AS contactVersion,DATE_FORMAT(s.contact_updated_at,'%Y-%m-%d %H:%i:%s') AS contactUpdatedAt FROM student s JOIN account a ON a.id=s.account_id JOIN clazz cl ON cl.id=s.class_id WHERE s.account_id=?",user.getAccountId()).get(0);
                c.commit();return Map.of("changed",!changed.isEmpty(),"notifiedTeachers",notified,"profile",profile);
            }catch(SQLException|RuntimeException e){c.rollback();if(e instanceof RuntimeException r)throw r;throw new IllegalStateException("保存联系方式失败",e);}
            finally{c.setAutoCommit(auto);}
        }catch(SQLException e){throw new IllegalStateException("联系方式服务暂时不可用",e);}
    }
}

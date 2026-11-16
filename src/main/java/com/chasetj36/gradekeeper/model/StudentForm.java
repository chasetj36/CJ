package com.chasetj36.gradekeeper.model;

/**
 * 修正学生资料的表单（S09）。
 *
 * <p>教师维护学号、姓名、当前班级与新增性别；联系方式由学生本人维护。
 * 这里刻意不声明 loginName——请求里就算夹带了这个键，Gson 也不会映射到任何字段，
 * 更新语句更不会碰 account.login_name。登录名创建后不再改变（BR03），
 * 这条约束靠"没有那根线可接"来保证，而不是靠调用方自觉。
 *
 * <p>也没有 mustChangePwd 之类的账号字段：改资料不该顺手重置口令，
 * 那是账号设置（S28）与初始口令（S07）各自的事。
 */
public class StudentForm {

    /** 学号，全局唯一，可修改；登录名不跟着变 */
    private String studentNo;

    /** 姓名，落在 account.display_name */
    private String name;

    /** 目标班级 id；转班就是改这一个值，不动 course_member.class_snapshot_id */
    private Long classId;
    private String gender;
    public String getGender() { return gender; }
    public void setGender(String value) { gender=value; }

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getClassId() {
        return classId;
    }

    public void setClassId(Long classId) {
        this.classId = classId;
    }
}

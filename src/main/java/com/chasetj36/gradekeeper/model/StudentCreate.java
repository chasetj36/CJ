package com.chasetj36.gradekeeper.model;

/**
 * 添加学生的请求体（原型 S07）。
 *
 * <p>只收学号与姓名两项。班级取自路径，初始口令由服务端生成，
 * 两者都不接受前端传入——密码若能指定，教师就能给学生设一个自己记得住的口令，
 * "初始口令必须改"这条规则会被绕过。
 */
public class StudentCreate {

    /** 学号，全局唯一，同时作为学生登录名的初始值（BR03） */
    private String studentNo;

    /** 姓名，写进 account.display_name */
    private String name;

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
}

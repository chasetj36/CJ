package com.chasetj36.gradekeeper.model;

/**
 * 学生本人的档案，对应原型 S29。
 *
 * <p>只有四项：学号、姓名、当前班级、登录名。没有电话与邮箱——
 * 原型没展示，需求里也没有维护联系方式的场景，多存字段只会多一处要同步的地方。
 *
 * <p>学号与登录名是两件事：学号可以改，登录名创建后不再改变（BR03）。
 * 所以这里两个字段分开返回，界面上的说明也不一样。
 */
public class MyProfile {

    private String studentNo;
    private String name;

    /** 当前所在班级；与课程分组用的快照班级不是一回事（BR05） */
    private String className;

    private String loginName;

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

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getLoginName() {
        return loginName;
    }

    public void setLoginName(String loginName) {
        this.loginName = loginName;
    }
}

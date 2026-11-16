package com.chasetj36.gradekeeper.model;

/**
 * 学生本人的档案，对应原型 S29。
 *
 * <p>扩展档案含性别与学生本人维护的联系方式，空值表示未填写。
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
    private String gender;
    private String phone;
    private String email;
    private String contactUpdatedAt;
    private int contactVersion;

    public String getGender() { return gender; }
    public void setGender(String value) { gender=value; }
    public String getPhone() { return phone; }
    public void setPhone(String value) { phone=value; }
    public String getEmail() { return email; }
    public void setEmail(String value) { email=value; }
    public String getContactUpdatedAt() { return contactUpdatedAt; }
    public void setContactUpdatedAt(String value) { contactUpdatedAt=value; }
    public int getContactVersion() { return contactVersion; }
    public void setContactVersion(int value) { contactVersion=value; }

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

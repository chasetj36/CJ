package com.chasetj36.gradekeeper.model;

/**
 * 学生档案的列表视图，只含班级目录页要显示的字段。
 *
 * <p>不直接复用 {@code Account}：那个对象带口令哈希，任何情况下都不该出现在响应体里。
 * 列表用一个精简的投影对象，是防止泄漏最省心的办法。
 */
public class StudentBrief {

    /** 学生主键，等同 account.id */
    private long accountId;

    /** 学号，全局唯一，也是学生的登录名 */
    private String studentNo;

    /** 姓名，取自 account.display_name（学生档案表不重复存姓名） */
    private String displayName;

    private long classId;

    /** 当前班级名，前端表格第三列直接显示，省得再查一次 */
    private String className;

    /**
     * 登录名。创建后不再改变（BR03），因此改学号时它仍是旧值。
     *
     * <p>列表里带着它是为了让学生行的修改弹窗能直接说明"登录名仍是这一个"，
     * 免去教师改完学号后以为学生该用新学号登录。
     */
    private String loginName;

    public long getAccountId() {
        return accountId;
    }

    public void setAccountId(long accountId) {
        this.accountId = accountId;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public long getClassId() {
        return classId;
    }

    public void setClassId(long classId) {
        this.classId = classId;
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

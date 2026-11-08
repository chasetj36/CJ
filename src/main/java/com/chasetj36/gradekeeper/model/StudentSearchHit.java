package com.chasetj36.gradekeeper.model;

/**
 * 单独加入弹窗里的一条搜索结果（S16）。
 *
 * <p>搜的是共享学生目录，范围是全校学生而不是某个班，所以每条都要带上
 * <em>当前</em>班级名：教师看到的"这个人在哪个班"决定了加入后落到哪个分组。
 *
 * <p>{@code inCourse} 由 left join course_member 得出，用来在列表里标出
 * "已在本课程"。原型那屏的副标题写的是"找到 N 名学生（未加入本课程）"，
 * 但如果把已在课程的人直接从结果里滤掉，S16 的第二条验收——
 * 再次添加要提示重复——就没有地方可以触发了：
 * 教师会以为这个人不存在，而不是以为"他已经加过了"。
 */
public class StudentSearchHit {

    private long accountId;

    private String studentNo;

    private String displayName;

    /** 当前所在班级，加入时这一项会成为 course_member.class_snapshot_id */
    private long classId;

    private String className;

    /** 该学生是否已经是本课程成员 */
    private boolean inCourse;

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

    public boolean isInCourse() {
        return inCourse;
    }

    public void setInCourse(boolean inCourse) {
        this.inCourse = inCourse;
    }
}

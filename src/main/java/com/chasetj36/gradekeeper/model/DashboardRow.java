package com.chasetj36.gradekeeper.model;

import java.math.BigDecimal;

/**
 * 教师看板聚合查询的一行：一门课在「加入时班级」这个维度上的计数。
 *
 * <p>看板只呈现计数与状态（S30 原文要求不呈现具体分数），所以这里不带任何分数值，
 * 只带三类人数与成绩单状态。按班级而不是按学生出行，是因为一屏最多几十行，
 * 而按学生出行要几百行再在内存里归并，纯粹浪费带宽。
 *
 * <p>没有成员的课程也会有一行（LEFT JOIN 的产物），此时 {@code classId} 为 0、
 * 各类计数为 0。调用方据此保留课程本身，只是不给它挂分组。
 */
public class DashboardRow {

    private long courseId;
    private String code;
    private String name;
    private String termCode;

    /** 该课自己的及格线；不及格判定用它，不用全局默认值（BR20） */
    private BigDecimal passScore;

    /** 加入时的班级 id；0 表示这门课还没有成员 */
    private long classId;
    private String className;

    /** 该组的成绩单 id；0 表示这个班还没建单，此时人全算未录入 */
    private long sheetId;

    /** draft / confirmed；没建单的组按 draft 呈现，与工作台口径一致 */
    private String status;

    private String confirmedAt;

    public String getConfirmedAt() { return confirmedAt; }
    public void setConfirmedAt(String confirmedAt) { this.confirmedAt = confirmedAt; }

    private int memberCount;
    private int enteredCount;
    private int failedCount;

    public long getCourseId() {
        return courseId;
    }

    public void setCourseId(long courseId) {
        this.courseId = courseId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getTermCode() {
        return termCode;
    }

    public void setTermCode(String termCode) {
        this.termCode = termCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getPassScore() {
        return passScore;
    }

    public void setPassScore(BigDecimal passScore) {
        this.passScore = passScore;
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

    public long getSheetId() {
        return sheetId;
    }

    public void setSheetId(long sheetId) {
        this.sheetId = sheetId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getMemberCount() {
        return memberCount;
    }

    public void setMemberCount(int memberCount) {
        this.memberCount = memberCount;
    }

    public int getEnteredCount() {
        return enteredCount;
    }

    public void setEnteredCount(int enteredCount) {
        this.enteredCount = enteredCount;
    }

    public int getFailedCount() {
        return failedCount;
    }

    public void setFailedCount(int failedCount) {
        this.failedCount = failedCount;
    }
}

package com.chasetj36.gradekeeper.model;

import java.math.BigDecimal;

/**
 * 成绩单里的一行：一名成员及其分数。
 *
 * <p>{@code score} 为 null 表示未录入，与 0 分是两件事（BR11）。
 * 用包装类型而不是 double：0 和 null 必须能分开，用基本类型会把未录静默变成 0 分。
 */
public class GradeRow {

    private long studentId;

    /** 学号，学生登录名 */
    private String studentNo;

    private String displayName;

    /** 分数，null 表示未录入 */
    private BigDecimal score;
    private GradeComponents components;
    private String examSource;
    private BigDecimal examScore;

    public String getExamSource() { return examSource; }
    public void setExamSource(String value) { examSource = value; }
    public BigDecimal getExamScore() { return examScore; }
    public void setExamScore(BigDecimal value) { examScore = value; }

    public GradeComponents getComponents() { return components; }
    public void setComponents(GradeComponents components) { this.components = components; }

    public long getStudentId() {
        return studentId;
    }

    public void setStudentId(long studentId) {
        this.studentId = studentId;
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

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }
}

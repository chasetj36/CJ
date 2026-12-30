package com.chasetj36.gradekeeper.model;

/**
 * 学生端「我的课程与成绩」里的一门课。
 *
 * <p>只装学生该看到的东西：课程本身、任课教师、加入时的班级、公布状态与已公布分数。
 * 班内名次随本人的已公布成绩返回，教师内部的录分统计保持在教师端。
 *
 * <p>{@code score} 是已经按课程小数位格式化好的字符串，不是数字：
 * 90.00 存库、1 位小数应显示 90.0、0 位应显示 90，这套换算只做一次，
 * 放在服务端定死比前后端各算一遍更不容易出岔子。
 */
public class MyCourse {

    private long courseId;
    private String code;
    private String name;
    private String termCode;

    /** 任课教师姓名 */
    private String teacher;

    /** 加入时的班级，转班后不跟着变（BR05） */
    private String className;

    /** 加入时间，形如 2026-09-08 */
    private String joinedAt;

    /** 是否已公布：成绩单曾经确认过，且本人这一行有冻结下来的分数 */
    private boolean published;

    /** 最近一次确认的日期，形如 2026-10-29；从未公布为 null */
    private String publishedAt;

    /** 与公布日期配对，用于区分同日多次公布，保留原有日期字段格式。 */
    private String publishedTime;

    public String getPublishedTime() { return publishedTime; }
    public void setPublishedTime(String publishedTime) { this.publishedTime = publishedTime; }

    /** 已公布的分数，已按课程小数位格式化；未公布为 null */
    private String score;
    private String examSource;

    public String getExamSource() { return examSource; }
    public void setExamSource(String value) { examSource = value; }
    private String reviewStatus;
    private ClassRank classRank;

    /** 本人最近一次公布时的分项成绩；仅公布总评时为 null。 */
    private GradeComponents components;

    public record ClassRank(int position, int participants, boolean tied, boolean leaderboardAvailable) {}

    public GradeComponents getComponents() { return components; }
    public void setComponents(GradeComponents value) { components = value; }
    public ClassRank getClassRank() { return classRank; }
    public void setClassRank(ClassRank rank) { classRank = rank; }
    public String getReviewStatus() { return reviewStatus; }
    public void setReviewStatus(String value) { reviewStatus=value; }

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

    public String getTeacher() {
        return teacher;
    }

    public void setTeacher(String teacher) {
        this.teacher = teacher;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(String joinedAt) {
        this.joinedAt = joinedAt;
    }

    public boolean isPublished() {
        return published;
    }

    public void setPublished(boolean published) {
        this.published = published;
    }

    public String getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(String publishedAt) {
        this.publishedAt = publishedAt;
    }

    public String getScore() {
        return score;
    }

    public void setScore(String score) {
        this.score = score;
    }
}

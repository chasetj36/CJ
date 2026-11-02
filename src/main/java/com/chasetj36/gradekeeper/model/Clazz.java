package com.chasetj36.gradekeeper.model;

/**
 * 班级，班级目录列表的一行。
 *
 * <p>人数字段是联表现算出来的，clazz 表本身不存。转班只改 student.class_id 一处，
 * 若班级表再冗余一个计数，两个写路径稍有遗漏就会出现"列表显示 7 人、点进去 6 人"的对不上。
 */
public class Clazz {

    private long id;
    private String name;
    private String major;
    private Integer gradeYear;
    private String classNo;

    /** 当前班内学生数，由 COUNT 得到；空班级为 0 */
    private int studentCount;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getMajor() {
        return major;
    }

    public void setMajor(String major) {
        this.major = major;
    }

    public Integer getGradeYear() {
        return gradeYear;
    }

    public void setGradeYear(Integer gradeYear) {
        this.gradeYear = gradeYear;
    }

    public String getClassNo() {
        return classNo;
    }

    public void setClassNo(String classNo) {
        this.classNo = classNo;
    }

    public int getStudentCount() {
        return studentCount;
    }

    public void setStudentCount(int studentCount) {
        this.studentCount = studentCount;
    }
}

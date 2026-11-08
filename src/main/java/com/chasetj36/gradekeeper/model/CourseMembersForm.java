package com.chasetj36.gradekeeper.model;

import java.util.List;

/**
 * 按班批量加入课程成员的请求体（S15）。
 *
 * <p>只收班级 id，不收学生 id：S15 的口径是"把一个班的当前学生加进来"，
 * 名单由服务端按 {@code student.class_id} 现取。若让前端把学生一个个传上来，
 * 前端手里的名单一旦过期，加进来的就可能是刚转走的人，而快照又记成了这个班。
 *
 * <p>用数组而不是单个 id：S15 的验收要求"某个班成绩已确认时该班跳过、其他班照常加入，
 * 最后分别给出各班计数"，一次请求可以带多个班，才能给出这份分班结果。
 */
public class CourseMembersForm {

    /** 按班批量加入（S15）：一批班级，可多个 */
    private List<Long> classIds;

    /**
     * 单独加入（S16）：一名学生。
     *
     * <p>与 {@link #classIds} 互斥，同时出现时服务端直接 400：
     * 一个请求里既说"加这个班"又说"加这个人"，最后加了几个人
     * 就看实现先读哪个字段，这种结果没人能向教师解释。
     */
    private Long studentId;

    public List<Long> getClassIds() {
        return classIds;
    }

    public void setClassIds(List<Long> classIds) {
        this.classIds = classIds;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }
}

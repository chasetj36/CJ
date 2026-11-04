package com.chasetj36.gradekeeper.model;

/**
 * 建单请求体：{@code {"classId": 3}}。
 *
 * <p>建单不需要版本号——此时还没有成绩单，没有可冲突的对象。
 * 班级用 {@code class_snapshot_id} 口径（成员加入时的快照），
 * 与 {@code grade_sheet.class_id}、{@code course_member.class_snapshot_id} 同源。
 */
public class SheetCreate {

    private Long classId;

    public Long getClassId() {
        return classId;
    }

    public void setClassId(Long classId) {
        this.classId = classId;
    }
}

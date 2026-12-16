package com.chasetj36.gradekeeper.model;

import java.util.List;

/** 教师端按正式公布版本读取一张成绩单。版本 0 表示功能上线时保留的基线。 */
public final class SheetPublications {
    private SheetPublications() {}

    public record Version(long version, String source, String publishedAt, int memberCount) {}

    public record Row(long studentId, String studentNo, String name, String score, GradeComponents components) {}

    public record Snapshot(long version, String source, String publishedAt, String courseLabel,
                           String teacherName, String note, List<Row> rows) {}

    public record Page(List<Version> versions, Long nextBefore, Snapshot snapshot) {}
}

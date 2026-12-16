package com.chasetj36.gradekeeper.model;

import java.util.List;

/**
 * 暂存请求体：一次提交整张成绩单的填写内容。
 *
 * <p>{@code version} 是页面加载时拿到的版本号，必须原样回传。服务端据此判断
 * 这期间有没有别人改过（BR12）：版本对不上就整笔拒绝，而不是覆盖。
 *
 * <p>分数用 {@code String} 接收而不是 {@code BigDecimal}：要校验"最多几位小数"，
 * 拿数字类型解析时 59.90 会先变成 59.9，小数位信息就丢了，校验也就形同虚设。
 * 空串与 null 都表示未录入——两者在前端输入框里长得一样。
 */
public class GradeSubmit {

    private Integer version;
    private String publicationNote;
    public String getPublicationNote() { return publicationNote; }
    public void setPublicationNote(String publicationNote) { this.publicationNote=publicationNote; }

    private List<Row> rows;

    private Integer usualWeight;

    public Integer getUsualWeight() { return usualWeight; }
    public void setUsualWeight(Integer usualWeight) { this.usualWeight = usualWeight; }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public List<Row> getRows() {
        return rows;
    }

    public void setRows(List<Row> rows) {
        this.rows = rows;
    }

    /** 一行 = 一名成员在这一笔里填的内容 */
    public static class Row {

        private Long studentId;

        private String score;
        private GradeComponents components;

        public GradeComponents getComponents() { return components; }
        public void setComponents(GradeComponents components) { this.components = components; }

        public Long getStudentId() {
            return studentId;
        }

        public void setStudentId(Long studentId) {
            this.studentId = studentId;
        }

        public String getScore() {
            return score;
        }

        public void setScore(String score) {
            this.score = score;
        }
    }
}

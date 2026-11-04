package com.chasetj36.gradekeeper.model;

/**
 * 一行的校验失败原因，回给前端按行展示（原型 S19）。
 *
 * <p>带上姓名与学号，前端才能说清"王雨桐 101.5 超过 100 分上限"。
 * 只回 studentId 的话，前端要自己在本地表里反查，一旦本地数据过时就对不上人。
 */
public class ScoreError {

    private long studentId;

    private String studentNo;

    private String displayName;

    /** 用户填的原始文本，原样回显，便于对照 */
    private String value;

    /** 为什么不行，直接可以显示给用户 */
    private String reason;

    public ScoreError() {
    }

    public ScoreError(long studentId, String studentNo, String displayName, String value, String reason) {
        this.studentId = studentId;
        this.studentNo = studentNo;
        this.displayName = displayName;
        this.value = value;
        this.reason = reason;
    }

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

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}

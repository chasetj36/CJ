package com.chasetj36.gradekeeper.model;

import java.util.List;

/**
 * 暂存或确认成功后的成绩单状态，直接回给前端做原地刷新。
 *
 * <p>回传 {@code rows} 而不是让前端沿用自己填的值：数据库可能把 59.90 存成 59.90、
 * 把空串存成 NULL，前端拿返回值重绘一次，屏幕上显示的就是库里真实的值，
 * 不用猜"我提交的和存下来的是不是一回事"。
 */
public class SheetState {

    private long sheetId;

    /** draft 草稿 / confirmed 已确认 */
    private String status;

    private String confirmedAt;

    public String getConfirmedAt() { return confirmedAt; }
    public void setConfirmedAt(String confirmedAt) { this.confirmedAt = confirmedAt; }

    /** 新的版本号，前端下一次提交要带这个 */
    private int version;

    private int memberCount;

    private int enteredCount;

    private List<GradeRow> rows;

    private Integer usualWeight;

    public Integer getUsualWeight() { return usualWeight; }
    public void setUsualWeight(Integer usualWeight) { this.usualWeight = usualWeight; }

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

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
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

    public List<GradeRow> getRows() {
        return rows;
    }

    public void setRows(List<GradeRow> rows) {
        this.rows = rows;
    }
}

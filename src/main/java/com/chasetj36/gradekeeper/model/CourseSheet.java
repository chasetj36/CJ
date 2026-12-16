package com.chasetj36.gradekeeper.model;

import java.util.List;

/**
 * 课程下的一个班级分组（课程 × 加入时班级），课程列表与工作台共用。
 *
 * <p>分组的身份是 {@code classId}，也就是课程成员加入时的班级快照；成绩单只是它的附属物。
 * 一个分组可能还没有成绩单——刚批量加入成员、还没进过工作台时就是这样——
 * 此时 {@code sheetId} 为 0、状态按草稿处理。不能把分组等同于成绩单，
 * 否则这类分组会在工作台上整块消失，看着像成员丢了。
 *
 * <p>{@code rows} 只在工作台接口里填充，列表接口留空，Gson 会直接省略该字段。
 */
public class CourseSheet {

    private long sheetId;

    /** 加入时的班级，分组键 */
    private long classId;

    private String className;

    /** draft 草稿 / confirmed 已确认 */
    private String status;

    /** 乐观锁版本号，暂存与确认时回传，用于发现并发覆盖 */
    private int version;

    /**
     * 最近一次确认的日期，形如 2026-10-10；从未确认过为 null。
     *
     * <p>只用于界面说明"什么时候确认的"。解锁后它依然保留，因为解锁不是取消公布，
     * 学生端在重新确认前看到的还是这一天确认的分数。
     */
    private String confirmedAt;
    private boolean leaderboardVisible;

    public void setLeaderboardVisible(boolean visible) { leaderboardVisible = visible; }

    private int memberCount;

    /** 已录入人数；当前录分口径只有一列分数，所以"格"等于"人" */
    private int enteredCount;

    private List<GradeRow> rows;

    public long getSheetId() {
        return sheetId;
    }

    public void setSheetId(long sheetId) {
        this.sheetId = sheetId;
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

    public String getConfirmedAt() {
        return confirmedAt;
    }

    public void setConfirmedAt(String confirmedAt) {
        this.confirmedAt = confirmedAt;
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

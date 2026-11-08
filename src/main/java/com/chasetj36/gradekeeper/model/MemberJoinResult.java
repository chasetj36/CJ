package com.chasetj36.gradekeeper.model;

/**
 * 按班批量加入的单班结果（S15）。
 *
 * <p>口径：{@code skipped} = 该班当前学生中本次没有新增的人数，含"本已在课程中"。
 * 于是三种情形都能直接对照验收：1 人已在课中的 3 人班 → 新增 2、跳过 1；
 * 全班都在 → 新增 0、跳过 3；已确认的班 → 新增 0、跳过全班。
 *
 * <p>{@code locked} 与 {@code reason} 只用于说明"为什么这个班一个人都没加"，
 * 计数本身仍走上面同一套口径，前端不必为已确认的班另写一段判断。
 */
public class MemberJoinResult {

    private long classId;

    private String className;

    private int added;

    private int skipped;

    /** 该班成绩单已最终确认，成员不允许再变动 */
    private boolean locked;

    /** 给教师看的一句话说明；正常加入时为空串，不留 null 让前端多一种情况要判 */
    private String reason;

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

    public int getAdded() {
        return added;
    }

    public void setAdded(int added) {
        this.added = added;
    }

    public int getSkipped() {
        return skipped;
    }

    public void setSkipped(int skipped) {
        this.skipped = skipped;
    }

    public boolean isLocked() {
        return locked;
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}

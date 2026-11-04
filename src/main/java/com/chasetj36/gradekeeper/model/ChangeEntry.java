package com.chasetj36.gradekeeper.model;

/**
 * 变更历史里的一条记录。
 *
 * <p>字段直接对应 {@code change_log} 的一行，但把外键翻成了人能读的名字：
 * 前端要显示"谁、对谁、从什么改成什么"，不该为了三个姓名再发三次请求。
 *
 * <p>动作标签（录分/修改/清空/最终确认/解锁）不在这里翻译成中文——后端只输出
 * 事实，措辞留给界面，将来改文案不必动服务端。
 */
public class ChangeEntry {

    private long id;

    /** 格式化好的时间，形如 2026-10-17 21:08；前端不需要再解析 */
    private String createdAt;

    private String operatorName;

    /** stage / update / clear / confirm / unlock / setting */
    private String action;

    /** 整单级动作（确认、解锁）没有具体学生，此时下面三个字段为 null */
    private String studentNo;
    private String studentName;

    /** 分数型动作是分数，整单级动作是状态名（draft / confirmed） */
    private String oldValue;
    private String newValue;

    private String reason;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getOperatorName() {
        return operatorName;
    }

    public void setOperatorName(String operatorName) {
        this.operatorName = operatorName;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getOldValue() {
        return oldValue;
    }

    public void setOldValue(String oldValue) {
        this.oldValue = oldValue;
    }

    public String getNewValue() {
        return newValue;
    }

    public void setNewValue(String newValue) {
        this.newValue = newValue;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}

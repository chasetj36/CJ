package com.chasetj36.gradekeeper.model;

/**
 * 角色。
 *
 * <p>与数据库 account.role 的取值一一对应，数据库侧另有 CHECK 约束兜底。
 * 用枚举而不是散落的字符串，是为了让"角色写错"在编译期就暴露。
 */
public enum Role {

    TEACHER("teacher", "教师"),
    STUDENT("student", "学生"),
    REGISTRAR("registrar", "教务");

    private final String code;
    private final String label;

    Role(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    /**
     * 按数据库中的字符串取枚举，无法识别时返回 null。
     */
    public static Role of(String code) {
        for (Role r : values()) {
            if (r.code.equals(code)) {
                return r;
            }
        }
        return null;
    }
}

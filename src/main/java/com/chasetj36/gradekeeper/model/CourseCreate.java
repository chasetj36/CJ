package com.chasetj36.gradekeeper.model;

/**
 * 新建课程的请求体（原型 S12）。
 *
 * <p>只有代码与名称两项：归属教师取自登录态，录分口径不在这里传，
 * 建课时沿用本人最近一门课的取值。
 */
public class CourseCreate {

    /** 课程代码，2-20 位大写字母、数字或连字符，全局唯一（BR03） */
    private String code;

    /** 课程名称，1-100 字符 */
    private String name;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}

package com.chasetj36.gradekeeper.model;

/**
 * 新建课程的请求体（原型 S12）。
 *
 * <p>归属教师取自登录态，新课采用全局默认录分口径。
 */
public class CourseCreate {

    /** 课程代码，2-20 位大写字母、数字或连字符，同一学期内唯一 */
    private String code;

    /** 课程名称，1-100 字符 */
    private String name;
    /** 学期编码，如 2026-2027-1；空串表示未归学期，编辑时省略表示保留原值。 */
    private String termCode;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getTermCode() {
        return termCode;
    }

    public void setTermCode(String termCode) {
        this.termCode = termCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}

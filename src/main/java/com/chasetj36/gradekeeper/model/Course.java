package com.chasetj36.gradekeeper.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 课程，列表与工作台共用。
 *
 * <p>列表只需要代码、名称、成员数和各分组状态，工作台还要录分口径（上限、小数位、及格线）。
 * 合成一个对象而不是拆两个：字段本来就在同一行记录上，拆开只会多一份重复查询。
 * 列表接口不填 {@code sheets[].rows}，工作台才填。
 */
public class Course {

    private long id;
    private String code;
    private String name;
    private long teacherId;

    /** 分数上限，录入时不得超出 */
    private BigDecimal maxScore;

    /** 小数位数 0-2，只影响新录入的校验 */
    private int decimalPlaces;

    /** 及格线，仅用于统计，不参与录入校验 */
    private BigDecimal passScore;

    /** 当前成员数，由 COUNT 现算 */
    private int memberCount;

    /** 按加入时的班级分出的组，每组的成绩单状态与人数 */
    private List<CourseSheet> sheets = new ArrayList<>();

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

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

    public long getTeacherId() {
        return teacherId;
    }

    public void setTeacherId(long teacherId) {
        this.teacherId = teacherId;
    }

    public BigDecimal getMaxScore() {
        return maxScore;
    }

    public void setMaxScore(BigDecimal maxScore) {
        this.maxScore = maxScore;
    }

    public int getDecimalPlaces() {
        return decimalPlaces;
    }

    public void setDecimalPlaces(int decimalPlaces) {
        this.decimalPlaces = decimalPlaces;
    }

    public BigDecimal getPassScore() {
        return passScore;
    }

    public void setPassScore(BigDecimal passScore) {
        this.passScore = passScore;
    }

    public int getMemberCount() {
        return memberCount;
    }

    public void setMemberCount(int memberCount) {
        this.memberCount = memberCount;
    }

    public List<CourseSheet> getSheets() {
        return sheets;
    }

    public void setSheets(List<CourseSheet> sheets) {
        this.sheets = sheets;
    }
}

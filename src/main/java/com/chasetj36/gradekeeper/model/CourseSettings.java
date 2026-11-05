package com.chasetj36.gradekeeper.model;

import java.math.BigDecimal;

/**
 * 录分口径的请求体（BR20），只用于一次批量设置。
 *
 * <p>三项在库里都是 course 的列，不是独立实体，所以这里不做成表对象。
 *
 * <p>{@code decimalPlaces} 用包装类型而不是 int：缺字段时必须能和"填了 0"区分开。
 * 用 int 的话缺字段会默认成 0，界面少传一位小数位就会被悄悄改成"不许有小数"，
 * 这类静默改值比报错难查得多。
 */
public class CourseSettings {

    /** 分数上限，必须大于 0 */
    private BigDecimal maxScore;

    /** 小数位数，只允许 0、1、2 */
    private Integer decimalPlaces;

    /** 及格线，0 到上限之间 */
    private BigDecimal passScore;

    public BigDecimal getMaxScore() {
        return maxScore;
    }

    public void setMaxScore(BigDecimal maxScore) {
        this.maxScore = maxScore;
    }

    public Integer getDecimalPlaces() {
        return decimalPlaces;
    }

    public void setDecimalPlaces(Integer decimalPlaces) {
        this.decimalPlaces = decimalPlaces;
    }

    public BigDecimal getPassScore() {
        return passScore;
    }

    public void setPassScore(BigDecimal passScore) {
        this.passScore = passScore;
    }
}

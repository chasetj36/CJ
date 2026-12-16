package com.chasetj36.gradekeeper.model;

import java.math.BigDecimal;

/** 本人一次正式公布时冻结的成绩。历史记录可能只保留总评。 */
public record StudentPublication(long id, BigDecimal score, int decimalPlaces, String note, String source,
                                 String teacherName, String publishedAt, GradeComponents components) {}

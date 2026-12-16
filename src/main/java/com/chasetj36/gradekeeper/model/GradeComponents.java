package com.chasetj36.gradekeeper.model;

import java.math.BigDecimal;
import java.util.List;

/** 分项与本次计算使用的平时权重。期末权重为 100 减平时权重。 */
public record GradeComponents(BigDecimal usualScore, BigDecimal examScore, Integer usualWeight, List<Part> parts) {
    public GradeComponents(BigDecimal usualScore, BigDecimal examScore, Integer usualWeight) {
        this(usualScore, examScore, usualWeight, null);
    }

    public record Weight(String name, Integer weight) {}
    public record Part(String name, Integer weight, BigDecimal score) {
        public Weight definition() { return new Weight(name, weight); }
    }

    public record SchemeChange(List<Weight> before, List<Weight> parts) {}
}

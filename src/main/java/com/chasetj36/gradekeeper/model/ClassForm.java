package com.chasetj36.gradekeeper.model;

/**
 * 新建与改名班级的请求体。
 *
 * <p>只有一个字段：原型 S03 的班级条目只显示名称与人数，界面上没有专业、
 * 年级、班号的录入位，因此接口也不收它们，免得出现"能传但界面填不了"的字段。
 */
public class ClassForm {

    private String name;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}

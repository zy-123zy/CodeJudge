package com.example.system.enums;

/**
 * 题单类型枚举
 */
public enum ProblemListTypeEnum {

    TOPIC("topic", "专题"),
    INTERVIEW("interview", "面试"),
    SPRINT("sprint", "冲刺"),
    DAILY("daily", "每日");

    private final String code;
    private final String desc;

    ProblemListTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() { return code; }
    public String getDesc() { return desc; }

    public static ProblemListTypeEnum fromCode(String code) {
        for (ProblemListTypeEnum e : values()) {
            if (e.code.equalsIgnoreCase(code)) return e;
        }
        return null;
    }
}

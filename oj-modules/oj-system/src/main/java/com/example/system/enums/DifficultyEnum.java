package com.example.system.enums;

/**
 * 题目难度枚举
 */
public enum DifficultyEnum {

    EASY("easy", "简单"),
    MEDIUM("medium", "中等"),
    HARD("hard", "困难");

    private final String code;
    private final String desc;

    DifficultyEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() { return code; }
    public String getDesc() { return desc; }

    public static DifficultyEnum fromCode(String code) {
        for (DifficultyEnum e : values()) {
            if (e.code.equalsIgnoreCase(code)) return e;
        }
        return null;
    }
}

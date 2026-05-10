package com.example.system.enums;

/**
 * 判题状态枚举
 */
public enum JudgeStatusEnum {

    PENDING("pending", "等待判题"),
    RUNNING("running", "判题中"),
    ACCEPTED("accepted", "通过"),
    WRONG_ANSWER("wa", "答案错误"),
    TIME_LIMIT_EXCEEDED("tle", "运行超时"),
    MEMORY_LIMIT_EXCEEDED("mle", "内存超限"),
    RUNTIME_ERROR("re", "运行错误"),
    COMPILE_ERROR("ce", "编译错误");

    private final String code;
    private final String desc;

    JudgeStatusEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() { return code; }
    public String getDesc() { return desc; }

    public static JudgeStatusEnum fromCode(String code) {
        for (JudgeStatusEnum e : values()) {
            if (e.code.equalsIgnoreCase(code)) return e;
        }
        return null;
    }
}

package com.example.common.core.result;

import java.time.Instant;

/**
 * 统一 API 返回结构
 *
 * @param <T> 泛型数据类型
 */
public class R<T> {

    private int code;
    private String message;
    private T data;
    private long timestamp;

    public R() {
        this.timestamp = Instant.now().toEpochMilli();
    }

    public R(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
        this.timestamp = Instant.now().toEpochMilli();
    }

    /**
     * 成功返回（带数据）
     */
    public static <T> R<T> ok(T data) {
        return new R<>(200, "success", data);
    }

    /**
     * 成功返回（无数据）
     */
    public static <T> R<T> ok() {
        return new R<>(200, "success", null);
    }

    /**
     * 失败返回（自定义 code + message）
     */
    public static <T> R<T> fail(int code, String message) {
        return new R<>(code, message, null);
    }

    /**
     * 失败返回（默认 500 code + 自定义 message）
     */
    public static <T> R<T> fail(String message) {
        return new R<>(500, message, null);
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}

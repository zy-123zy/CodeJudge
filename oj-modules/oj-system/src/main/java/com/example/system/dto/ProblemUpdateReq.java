package com.example.system.dto;

import lombok.Data;

import java.util.List;

/**
 * 题目更新请求 DTO（仅包含客户端可写的字段，全部可选）
 */
@Data
public class ProblemUpdateReq {

    /** 题目标题 */
    private String title;

    /** 题目描述（Markdown） */
    private String description;

    /** 输入描述 */
    private String inputDesc;

    /** 输出描述 */
    private String outputDesc;

    /** 提示 */
    private String hint;

    /** 时间限制（ms） */
    private Integer timeLimit;

    /** 内存限制（KB） */
    private Integer memoryLimit;

    /** 难度：easy / medium / hard */
    private String difficulty;

    /** 是否公开：1-公开 0-私有 */
    private Integer isPublic;

    /** 标签 ID 列表（可多选） */
    private List<String> tagIds;
}

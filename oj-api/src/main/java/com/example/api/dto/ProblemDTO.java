package com.example.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * 题目信息 DTO（跨服务 Feign 传输）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProblemDTO {

    private String id;
    private String title;
    private String difficulty;
    private Integer passCount;
    private Integer submitCount;
    /** 时间限制（ms） */
    private Integer timeLimit;
    /** 内存限制（KB） */
    private Integer memoryLimit;
    /** 测试用例列表（仅判题机内部使用） */
    private List<Map<String, String>> testCases;
    /** 题目关联的题单 ID 列表（用于排行榜更新） */
    private List<String> problemListIds;
}

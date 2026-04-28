package com.example.system.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 用户刷题统计响应
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserStatsResp {

    /** 通过题目数 */
    private Integer passCount;

    /** 总提交数 */
    private Integer submitCount;

    /** 通过率（百分比，如 75.5 表示 75.5%） */
    private Double acRate;

    /** 各难度通过分布，如 {"easy": 10, "medium": 5, "hard": 2} */
    private Map<String, Integer> difficultyDistribution;
}

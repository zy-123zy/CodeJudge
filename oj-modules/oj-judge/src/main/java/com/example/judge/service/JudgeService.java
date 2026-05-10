package com.example.judge.service;

import java.util.Map;

/**
 * 判题服务接口
 */
public interface JudgeService {

    /**
     * 执行判题
     *
     * @param submissionId 提交 ID
     * @param problemId    题目 ID
     * @param language     编程语言
     * @param code         源代码
     * @param userId       用户 ID
     * @return 判题结果（status / timeUsed / memoryUsed / passedCases / totalCases / errorInfo）
     */
    Map<String, Object> judge(String submissionId, String problemId, String language, String code, String userId);
}

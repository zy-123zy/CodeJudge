package com.example.system.service;

import com.example.system.entity.TestCase;

import java.util.List;

/**
 * 测试用例服务接口
 */
public interface TestCaseService {

    /**
     * 按题目 ID 查询测试用例列表（按 sortOrder 排序）
     */
    List<TestCase> getTestCasesByProblemId(String problemId);

    /**
     * 新增单个测试用例（sortOrder 自动递增）
     */
    TestCase addTestCase(TestCase testCase);

    /**
     * 编辑测试用例（仅更新 input/expectedOutput/sortOrder）
     */
    TestCase updateTestCase(String id, TestCase update);

    /**
     * 删除测试用例
     */
    void deleteTestCase(String id);

    /**
     * 批量上传测试用例（用于 OSS ZIP 解析后的批量入库）
     *
     * @param problemId 题目 ID
     * @param testCases 测试用例列表
     * @return 入库数量
     */
    int batchUploadTestCases(String problemId, List<TestCase> testCases);
}

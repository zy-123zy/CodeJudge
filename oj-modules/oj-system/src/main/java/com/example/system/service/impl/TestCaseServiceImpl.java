package com.example.system.service.impl;

import com.example.common.core.exception.BusinessException;
import com.example.system.entity.TestCase;
import com.example.system.mapper.TestCaseMapper;
import com.example.system.service.TestCaseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 测试用例服务实现
 */
@Service
public class TestCaseServiceImpl implements TestCaseService {

    private static final Logger log = LoggerFactory.getLogger(TestCaseServiceImpl.class);

    @Autowired
    private TestCaseMapper testCaseMapper;

    @Override
    public List<TestCase> getTestCasesByProblemId(String problemId) {
        return testCaseMapper.selectByProblemId(problemId);
    }

    @Override
    @Transactional
    public TestCase addTestCase(TestCase testCase) {
        // 自动生成 sortOrder
        if (testCase.getSortOrder() == null) {
            int count = testCaseMapper.countByProblemId(testCase.getProblemId());
            testCase.setSortOrder(count + 1);
        }
        if (testCase.getSource() == null) {
            testCase.setSource("manual");
        }
        testCaseMapper.insert(testCase);
        log.info("测试用例新增成功, id={}, problemId={}", testCase.getId(), testCase.getProblemId());
        return testCase;
    }

    @Override
    @Transactional
    public TestCase updateTestCase(String id, TestCase update) {
        TestCase existing = testCaseMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "测试用例不存在");
        }

        if (update.getInput() != null) existing.setInput(update.getInput());
        if (update.getExpectedOutput() != null) existing.setExpectedOutput(update.getExpectedOutput());
        if (update.getSortOrder() != null) existing.setSortOrder(update.getSortOrder());

        testCaseMapper.updateById(existing);
        log.info("测试用例更新成功, id={}", id);
        return existing;
    }

    @Override
    @Transactional
    public void deleteTestCase(String id) {
        TestCase existing = testCaseMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "测试用例不存在");
        }
        testCaseMapper.deleteById(id);
        log.info("测试用例删除成功, id={}", id);
    }

    @Override
    @Transactional
    public int batchUploadTestCases(String problemId, List<TestCase> testCases) {
        int count = 0;
        int baseOrder = testCaseMapper.countByProblemId(problemId);

        for (int i = 0; i < testCases.size(); i++) {
            TestCase tc = testCases.get(i);
            tc.setProblemId(problemId);
            tc.setSortOrder(baseOrder + i + 1);
            tc.setSource("batch");
            testCaseMapper.insert(tc);
            count++;
        }

        log.info("批量上传测试用例完成, problemId={}, count={}", problemId, count);
        return count;
    }
}

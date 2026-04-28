package com.example.judge.service.impl;

import com.example.api.client.SystemClient;
import com.example.api.dto.ProblemDTO;
import com.example.judge.mapper.SubmissionMapper;
import com.example.judge.sandbox.CppSandbox;
import com.example.judge.sandbox.DockerSandbox;
import com.example.judge.sandbox.JavaSandbox;
import com.example.judge.sandbox.PythonSandbox;
import com.example.judge.service.JudgeService;
import com.github.dockerjava.api.DockerClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 判题服务实现
 */
@Service
public class JudgeServiceImpl implements JudgeService {

    private static final Logger log = LoggerFactory.getLogger(JudgeServiceImpl.class);

    @Autowired
    private SubmissionMapper submissionMapper;

    @Autowired
    private SystemClient systemClient;

    @Autowired
    private DockerClient dockerClient;

    @Override
    public Map<String, Object> judge(String submissionId, String problemId,
                                      String language, String code, String userId) {

        Map<String, Object> result = new LinkedHashMap<>();

        // Step 1: 更新状态为 running
        submissionMapper.updateResult(submissionId, "running", null, null, null, null, null);
        log.info("判题开始, submissionId={}, problemId={}, language={}", submissionId, problemId, language);

        // Step 2: 获取题目详情 + 测试用例
        ProblemDTO problem;
        try {
            problem = systemClient.getProblemForJudge(problemId);
        } catch (Exception e) {
            log.error("获取题目信息失败, problemId={}", problemId, e);
            String errorMsg = "获取题目信息失败: " + e.getMessage();
            log.error("Feign 调用失败，抛出异常触发 MQ 重试, problemId={}, submissionId={}", problemId, submissionId);
            throw new RuntimeException(errorMsg, e);
        }

        if (problem == null) {
            String errorMsg = "题目不存在: " + problemId;
            log.error("题目不存在，抛出异常触发 MQ 重试, problemId={}, submissionId={}", problemId, submissionId);
            throw new RuntimeException(errorMsg);
        }

        List<Map<String, String>> testCases = problem.getTestCases();
        if (testCases == null || testCases.isEmpty()) {
            String errorMsg = "题目无测试用例: " + problemId;
            log.error("题目无测试用例，标记为 system_error, problemId={}, submissionId={}", problemId, submissionId);
            submissionMapper.updateResult(submissionId, "system_error", 0, 0, 0, 0, errorMsg);
            result.put("status", "system_error");
            result.put("errorInfo", errorMsg);
            return result;
        }

        int totalCases = testCases.size();
        int timeLimit = problem.getTimeLimit() != null ? problem.getTimeLimit() : 2000;
        int memoryLimit = problem.getMemoryLimit() != null ? problem.getMemoryLimit() : 256 * 1024;

        // Step 3: 选择 Sandbox
        DockerSandbox sandbox;
        try {
            sandbox = selectSandbox(language);
        } catch (IllegalArgumentException e) {
            String errorMsg = "不支持的语言: " + language;
            submissionMapper.updateResult(submissionId, "ce", 0, 0, 0, totalCases, errorMsg);
            result.put("status", "ce");
            result.put("errorInfo", errorMsg);
            return result;
        }

        // Step 4: 执行判题
        List<Map<String, Object>> caseResults;
        try {
            caseResults = sandbox.execute(code, language, timeLimit, memoryLimit, testCases);
        } catch (Exception e) {
            log.error("Sandbox 执行异常, submissionId={}", submissionId, e);
            String errorMsg = "判题执行异常: " + e.getMessage();
            submissionMapper.updateResult(submissionId, "re", 0, 0, 0, totalCases, errorMsg);
            result.put("status", "re");
            result.put("errorInfo", errorMsg);
            return result;
        }

        // Step 5: 汇总结果
        int passedCases = 0;
        int maxTime = 0;
        long maxMemory = 0;
        String finalStatus = "accepted";
        String errorInfo = null;

        for (Map<String, Object> cr : caseResults) {
            String s = (String) cr.get("status");
            if ("accepted".equals(s)) {
                passedCases++;
            } else if ("tle".equals(s)) {
                finalStatus = "tle";
                errorInfo = (String) cr.get("error");
                break;
            } else if ("mle".equals(s)) {
                finalStatus = "mle";
                errorInfo = (String) cr.get("error");
                break;
            } else if ("ce".equals(s)) {
                finalStatus = "ce";
                errorInfo = (String) cr.get("error");
                break;
            } else if ("re".equals(s)) {
                finalStatus = "re";
                errorInfo = (String) cr.get("error");
                break;
            } else {
                // 默认判定为 WA（前面的 if-else 已穷举所有非 WA 状态，此处安全 fallback）
                finalStatus = "wa";
                errorInfo = (String) cr.get("error");
            }

            int t = cr.get("timeUsed") instanceof Number ? ((Number) cr.get("timeUsed")).intValue() : 0;
            long m = cr.get("memoryUsed") instanceof Number ? ((Number) cr.get("memoryUsed")).longValue() : 0L;
            if (t > maxTime) maxTime = t;
            if (m > maxMemory) maxMemory = m;
        }

        // Step 6 & 7: 更新 Submission 结果
        submissionMapper.updateResult(submissionId, finalStatus, maxTime,
                (int) maxMemory, passedCases, totalCases, errorInfo);

        log.info("判题完成, submissionId={}, status={}, passed={}/{}, time={}ms, memory={}KB",
                submissionId, finalStatus, passedCases, totalCases, maxTime, maxMemory);

        result.put("submissionId", submissionId);
        result.put("status", finalStatus);
        result.put("timeUsed", maxTime);
        result.put("memoryUsed", (int) maxMemory);
        result.put("passedCases", passedCases);
        result.put("totalCases", totalCases);
        result.put("errorInfo", errorInfo);
        result.put("isFirstAc", "accepted".equals(finalStatus));
        result.put("problemId", problemId);
        result.put("problemListIds", problem.getProblemListIds());

        return result;
    }

    /**
     * 根据编程语言选择对应的沙箱实现
     */
    private DockerSandbox selectSandbox(String language) {
        switch (language.toLowerCase()) {
            case "java":
                return new JavaSandbox(dockerClient);
            case "cpp":
            case "c++":
                return new CppSandbox(dockerClient);
            case "python3":
            case "python":
                return new PythonSandbox(dockerClient);
            default:
                throw new IllegalArgumentException("Unsupported language: " + language);
        }
    }
}

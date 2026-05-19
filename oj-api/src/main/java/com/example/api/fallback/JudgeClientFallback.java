package com.example.api.fallback;

import com.example.api.client.JudgeClient;
import com.example.api.dto.SubmissionDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * JudgeClient Feign 降级实现（oj-judge 服务不可用时触发）
 */
@Component
public class JudgeClientFallback implements JudgeClient {

    private static final Logger log = LoggerFactory.getLogger(JudgeClientFallback.class);

    @Override
    public SubmissionDTO getSubmissionDetail(String submissionId) {
        log.warn("JudgeClient.getSubmissionDetail 降级, submissionId={}", submissionId);
        return null;
    }

    @Override
    public void updateJudgeResult(String submissionId, Map<String, Object> result) {
        log.warn("JudgeClient.updateJudgeResult 降级, submissionId={}, result={}", submissionId, result);
    }

    @Override
    public List<SubmissionDTO> listUserSubmissions(String userId, String status, Integer pageNum, Integer pageSize) {
        log.warn("JudgeClient.listUserSubmissions 降级, userId={}, status={}", userId, status);
        return Collections.emptyList();
    }

    @Override
    public Long countUserSubmissions(String userId, String status) {
        log.warn("JudgeClient.countUserSubmissions 降级, userId={}, status={}", userId, status);
        return 0L;
    }
}

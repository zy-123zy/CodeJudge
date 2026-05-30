package com.example.judge.controller;

import com.example.common.core.constant.Constants;
import com.example.common.core.constant.MqExchange;
import com.example.common.core.constant.RedisKey;
import com.example.common.core.result.R;
import com.example.judge.entity.Submission;
import com.example.judge.mapper.JudgeSubmissionMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 提交 API Controller
 */
@Tag(name = "代码提交", description = "代码提交与判题入口")
@RestController
@RequestMapping("/api/judge/submit")
public class SubmitController {

    private static final Logger log = LoggerFactory.getLogger(SubmitController.class);

    private static final long MAX_CODE_LENGTH = 10 * 1024 * 1024; // 10 MB
    private static final Duration RATE_LIMIT_TTL = Duration.ofSeconds(5);

    @Autowired
    private JudgeSubmissionMapper submissionMapper;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    /**
     * 提交代码进行判题
     */
    @Operation(summary = "提交代码")
    @PostMapping
    public R<Map<String, Object>> submit(
            @RequestHeader(value = Constants.HEADER_USER_ID, required = false) String userId,
            @RequestBody Map<String, Object> body) {

        // 1. JWT 鉴权
        if (userId == null || userId.isEmpty()) {
            return R.fail(401, "请先登录");
        }

        // 2. 提取参数
        String problemId = (String) body.get("problemId");
        String language = (String) body.get("language");
        String code = (String) body.get("code");

        // 3. 校验代码非空
        if (code == null || code.trim().isEmpty()) {
            return R.fail(400, "代码不能为空");
        }

        // 4. 校验代码长度（不超过 10MB）
        if (code.length() > MAX_CODE_LENGTH) {
            return R.fail(400, "代码长度不能超过 10MB");
        }

        // 5. 校验 problemId 和 language
        if (problemId == null || problemId.isEmpty()) {
            return R.fail(400, "题目 ID 不能为空");
        }
        if (language == null || language.isEmpty()) {
            return R.fail(400, "编程语言不能为空");
        }
        if (!isValidLanguage(language)) {
            return R.fail(400, "不支持的编程语言，仅支持 java / cpp / python3");
        }

        // 6. 并发提交限制（Redis SETNX 防抖，5s）
        String rateLimitKey = RedisKey.rateLimitSubmitKey(userId);
        Boolean acquired = redisTemplate.opsForValue().setIfAbsent(rateLimitKey, "1", RATE_LIMIT_TTL);
        if (acquired == null || !acquired) {
            return R.fail(429, "提交过于频繁，请 5 秒后重试");
        }

        // 7. 创建 Submission 记录，状态 pending
        Submission submission = Submission.builder()
                .problemId(problemId)
                .userId(userId)
                .language(language)
                .code(code)
                .status("pending")
                .timeUsed(0)
                .memoryUsed(0)
                .passedCases(0)
                .totalCases(0)
                .build();

        try {
            submissionMapper.insert(submission);
        } catch (Exception e) {
            log.error("创建提交记录失败, userId={}, problemId={}", userId, problemId, e);
            return R.fail(500, "创建提交记录失败");
        }

        // 8. 发送 MQ 消息（设置初始 retry-count header）
        try {
            Map<String, Object> msg = new LinkedHashMap<>();
            msg.put("submissionId", submission.getId());
            msg.put("problemId", problemId);
            msg.put("language", language);
            msg.put("code", code);
            msg.put("userId", userId);

            rabbitTemplate.convertAndSend(MqExchange.TOPIC_EXCHANGE,
                    MqExchange.ROUTING_JUDGE_SUBMIT, msg,
                    message -> {
                        message.getMessageProperties().setHeader("x-retry-count", 0);
                        return message;
                    });
        } catch (Exception e) {
            log.error("发送判题 MQ 消息失败, submissionId={}", submission.getId(), e);
            // MQ 发送失败：更新 submission 状态为 error，让用户可感知
            updateSubmissionStatus(submission.getId(), "error", "提交失败，请稍后重试");
            return R.fail(500, "提交失败，请稍后重试");
        }

        log.info("提交成功, submissionId={}, userId={}, problemId={}, language={}",
                submission.getId(), userId, problemId, language);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("submissionId", submission.getId());
        return R.ok(result);
    }

    private boolean isValidLanguage(String language) {
        return "java".equals(language) || "cpp".equals(language) || "python3".equals(language);
    }

    /**
     * MQ 发送失败时更新 submission 状态为 error
     */
    private void updateSubmissionStatus(String submissionId, String status, String errorInfo) {
        try {
            submissionMapper.updateResult(submissionId, status, 0, 0, 0, 0, errorInfo);
        } catch (Exception e) {
            log.error("更新 submission 状态失败, submissionId={}", submissionId, e);
        }
    }
}

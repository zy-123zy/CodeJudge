package com.example.judge.controller;

import com.example.common.core.constant.Constants;
import com.example.common.core.result.R;
import com.example.judge.entity.Submission;
import com.example.judge.mapper.SubmissionMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 判题结果查询 Controller（REST API，非 WebSocket）
 */
@Tag(name = "判题结果", description = "提交详情查询")
@RestController
@RequestMapping("/api/judge/submission")
public class JudgeResultController {

    @Autowired
    private SubmissionMapper submissionMapper;

    /**
     * 查询判题结果（JWT 校验只能查自己的提交）
     */
    @Operation(summary = "查询判题结果")
    @GetMapping("/{id}")
    public R<Map<String, Object>> getSubmissionResult(
            @PathVariable String id,
            @RequestHeader(value = Constants.HEADER_USER_ID, required = false) String userId) {

        if (userId == null || userId.isEmpty()) {
            return R.fail(401, "请先登录");
        }

        Submission submission = submissionMapper.selectById(id);
        if (submission == null) {
            return R.fail(404, "提交记录不存在");
        }

        // 只能查自己的提交
        if (!userId.equals(submission.getUserId())) {
            return R.fail(403, "无权查看其他用户的提交");
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", submission.getId());
        result.put("problemId", submission.getProblemId());
        result.put("userId", submission.getUserId());
        result.put("language", submission.getLanguage());
        result.put("status", submission.getStatus());
        result.put("timeUsed", submission.getTimeUsed());
        result.put("memoryUsed", submission.getMemoryUsed());
        result.put("passedCases", submission.getPassedCases());
        result.put("totalCases", submission.getTotalCases());
        result.put("errorInfo", submission.getErrorInfo());
        result.put("createTime", submission.getCreateTime());

        return R.ok(result);
    }

    /**
     * 统计用户提交总数（内部接口，供 oj-system 跨服务分页 total 精确值）
     */
    @GetMapping("/user/{userId}/count")
    public R<Long> countByUser(@PathVariable String userId) {
        long count = submissionMapper.countByUserId(userId);
        return R.ok(count);
    }
}

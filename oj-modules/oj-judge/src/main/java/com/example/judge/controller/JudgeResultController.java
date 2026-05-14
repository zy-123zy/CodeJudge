package com.example.judge.controller;

import com.example.common.core.constant.Constants;
import com.example.common.core.exception.BusinessException;
import com.example.common.core.result.R;
import com.example.api.dto.SubmissionDTO;
import com.example.judge.entity.Submission;
import com.example.judge.mapper.SubmissionMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 判题结果查询 Controller（REST API，非 WebSocket）
 */
@Tag(name = "判题结果", description = "提交详情查询")
@RestController
@RequestMapping("/api/judge/submission")
public class JudgeResultController {

    @Autowired
    private SubmissionMapper submissionMapper;

    @Value("${oj.security.internal-token:hoj-internal-secret-token}")
    private String internalToken;

    /**
     * 查询判题结果（JWT 校验只能查自己的提交）
     */
    @Operation(summary = "查询判题结果")
    @GetMapping("/{id}")
    public R<Map<String, Object>> getSubmissionResult(
            @PathVariable String id,
            @RequestHeader(value = Constants.HEADER_USER_ID, required = false) String userId,
            @RequestHeader(value = Constants.HEADER_INTERNAL_TOKEN, required = false) String internalTokenHeader) {

        if (!isInternalRequest(internalTokenHeader) && (userId == null || userId.isEmpty())) {
            return R.fail(401, "请先登录");
        }

        Submission submission = submissionMapper.selectById(id);
        if (submission == null) {
            return R.fail(404, "提交记录不存在");
        }

        // 只能查自己的提交（内部调用除外）
        if (!isInternalRequest(internalTokenHeader) && !userId.equals(submission.getUserId())) {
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
     * 分页查询用户提交记录（内部接口）
     */
    @GetMapping("/user/{userId}")
    public List<SubmissionDTO> listByUser(
            @PathVariable String userId,
            @RequestHeader(value = Constants.HEADER_USER_ID, required = false) String requesterId,
            @RequestHeader(value = Constants.HEADER_INTERNAL_TOKEN, required = false) String internalTokenHeader,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "20") Integer pageSize) {
        checkAccess(userId, requesterId, internalTokenHeader);
        int safePageNum = Math.max(pageNum == null ? 1 : pageNum, 1);
        int safePageSize = Math.min(Math.max(pageSize == null ? Constants.DEFAULT_PAGE_SIZE : pageSize, 1),
                Constants.MAX_PAGE_SIZE);
        int offset = (safePageNum - 1) * safePageSize;
        List<Submission> submissions = submissionMapper.selectByUserIdPaged(userId, status, offset, safePageSize);
        return submissions.stream().map(s -> SubmissionDTO.builder()
                .id(s.getId())
                .problemId(s.getProblemId())
                .userId(s.getUserId())
                .language(s.getLanguage())
                .status(s.getStatus())
                .timeUsed(s.getTimeUsed())
                .memoryUsed(s.getMemoryUsed())
                .build()).collect(Collectors.toList());
    }

    /**
     * 统计用户提交总数（内部接口）
     */
    @GetMapping("/user/{userId}/count")
    public Long countByUser(
            @PathVariable String userId,
            @RequestHeader(value = Constants.HEADER_USER_ID, required = false) String requesterId,
            @RequestHeader(value = Constants.HEADER_INTERNAL_TOKEN, required = false) String internalTokenHeader,
            @RequestParam(value = "status", required = false) String status) {
        checkAccess(userId, requesterId, internalTokenHeader);
        return submissionMapper.countByUserIdFiltered(userId, status);
    }

    private void checkAccess(String targetUserId, String requesterId, String internalTokenHeader) {
        if (isInternalRequest(internalTokenHeader)) {
            return;
        }
        if (requesterId == null || requesterId.isEmpty() || !requesterId.equals(targetUserId)) {
            throw new BusinessException(403, "无权查看其他用户的提交记录");
        }
    }

    private boolean isInternalRequest(String internalTokenHeader) {
        return internalToken != null && !internalToken.isEmpty()
                && internalToken.equals(internalTokenHeader);
    }
}

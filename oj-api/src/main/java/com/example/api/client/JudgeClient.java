package com.example.api.client;

import com.example.api.config.InternalFeignConfig;
import com.example.api.dto.SubmissionDTO;
import com.example.api.fallback.JudgeClientFallback;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/**
 * oj-judge 服务 Feign 客户端
 * <p>
 * 供 oj-system 等微服务远程调用 oj-judge 内部接口
 */
@FeignClient(name = "oj-judge", path = "/api/judge",
        configuration = InternalFeignConfig.class,
        fallback = JudgeClientFallback.class)
public interface JudgeClient {

    /**
     * 获取提交详情
     *
     * @param submissionId 提交 ID
     * @return 提交信息
     */
    @GetMapping("/submission/{submissionId}")
    SubmissionDTO getSubmissionDetail(@PathVariable("submissionId") String submissionId);

    /**
     * 更新判题结果（由判题机回调）
     *
     * @param submissionId 提交 ID
     * @param result       判题结果（status / timeUsed / memoryUsed）
     */
    @PutMapping("/submission/{submissionId}/result")
    void updateJudgeResult(@PathVariable("submissionId") String submissionId, @RequestBody Map<String, Object> result);

    /**
     * 查询用户提交记录（分页 + 按状态筛选）
     *
     * @param userId   用户 ID
     * @param status   提交状态（null 查全部）
     * @param pageNum  页码（从 1 开始）
     * @param pageSize 每页条数
     * @return 提交记录列表
     */
    @GetMapping("/submission/user/{userId}")
    List<SubmissionDTO> listUserSubmissions(@PathVariable("userId") String userId,
                                            @RequestParam(value = "status", required = false) String status,
                                            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
                                            @RequestParam(value = "pageSize", defaultValue = "20") Integer pageSize);

    /**
     * 统计用户提交总数（用于跨服务分页 total 精确值）
     *
     * @param userId 用户 ID
     * @return 提交总数
     */
    @GetMapping("/submission/user/{userId}/count")
    Long countUserSubmissions(@PathVariable("userId") String userId,
                              @RequestParam(value = "status", required = false) String status);
}

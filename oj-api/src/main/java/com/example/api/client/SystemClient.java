package com.example.api.client;

import com.example.api.config.InternalFeignConfig;
import com.example.api.dto.ProblemDTO;
import com.example.api.dto.ProblemListDTO;
import com.example.api.fallback.SystemClientFallback;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * oj-system 服务 Feign 客户端
 * <p>
 * 供 oj-judge / oj-gateway 等微服务远程调用 oj-system 内部接口
 */
@FeignClient(name = "oj-system", path = "/api",
        configuration = InternalFeignConfig.class,
        fallback = SystemClientFallback.class)
public interface SystemClient {

    /**
     * 获取题目详情（含测试用例）
     *
     * @param problemId 题目 ID
     * @return 题目信息
     */
    @GetMapping("/problem/{problemId}")
    ProblemDTO getProblemDetail(@PathVariable("problemId") String problemId);

    /**
     * 获取题目判题所需完整信息（含测试用例、时间/内存限制，仅供判题机内部调用）
     * <p>
     * 安全说明：该接口走 /internal 前缀，网关强制鉴权且不对外暴露，
     * 避免测试用例（含预期输出）泄露给未授权用户。
     *
     * @param problemId 题目 ID
     * @return 题目完整信息（含 testCases / timeLimit / memoryLimit）
     */
    @GetMapping("/internal/problem/{problemId}/judge")
    ProblemDTO getProblemForJudge(@PathVariable("problemId") String problemId);

    /**
     * 更新题单热度计数（完成人数 +1）
     *
     * @param problemListId 题单 ID
     * @param delta         热度增量（通常为 1）
     */
    @PutMapping("/problem-list/{problemListId}/hot")
    void updateHotCount(@PathVariable("problemListId") String problemListId, @RequestParam("delta") Integer delta);

    /**
     * 获取热门题单列表（按热度排序）
     *
     * @param type 题单类型
     * @param top  返回前 N 条
     * @return 题单列表
     */
    @GetMapping("/problem-list/hot")
    List<ProblemListDTO> getHotProblemLists(@RequestParam("type") String type, @RequestParam("top") Integer top);
}

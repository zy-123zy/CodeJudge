package com.example.system.controller;

import com.example.api.dto.ProblemDTO;
import com.example.system.entity.Problem;
import com.example.system.entity.TestCase;
import com.example.system.mapper.ProblemListItemMapper;
import com.example.system.service.ProblemService;
import com.example.system.service.TestCaseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 内部接口 Controller（供微服务间 Feign 调用，走 /api/internal 前缀）
 * <p>
 * 安全说明：该前缀下的接口仅供内部服务（如 oj-judge）调用，
 * 生产环境由网关强制鉴权且不对外暴露，避免测试用例（含预期输出）等敏感数据泄露。
 */
@Tag(name = "内部接口", description = "微服务间内部调用接口")
@RestController
@RequestMapping("/api/internal")
public class InternalProblemController {

    @Autowired
    private ProblemService problemService;

    @Autowired
    private TestCaseService testCaseService;

    @Autowired
    private ProblemListItemMapper problemListItemMapper;

    /**
     * 获取题目判题所需完整信息（含测试用例，仅供判题机内部调用）
     * <p>
     * 直接返回 ProblemDTO（不经 R 包装），便于 Feign 反序列化。
     */
    @Operation(summary = "获取题目判题信息（内部接口）")
    @GetMapping("/problem/{id}/judge")
    public ProblemDTO getProblemForJudge(@PathVariable String id) {
        Problem problem = problemService.getProblemById(id);
        if (problem == null) {
            return null;
        }
        List<TestCase> testCases = testCaseService.getTestCasesByProblemId(id);
        List<String> problemListIds = problemListItemMapper.selectListIdsByProblemId(id);

        // 将 TestCase 转换为 Feign 传输用的 Map 结构
        List<Map<String, String>> testCaseMaps = testCases.stream()
                .map(tc -> {
                    Map<String, String> m = new LinkedHashMap<>();
                    m.put("input", tc.getInput());
                    m.put("expectedOutput", tc.getExpectedOutput());
                    return m;
                })
                .toList();

        return ProblemDTO.builder()
                .id(problem.getId())
                .title(problem.getTitle())
                .difficulty(problem.getDifficulty())
                .timeLimit(problem.getTimeLimit())
                .memoryLimit(problem.getMemoryLimit())
                .passCount(problem.getPassCount())
                .submitCount(problem.getSubmitCount())
                .testCases(testCaseMaps)
                .problemListIds(problemListIds)
                .build();
    }
}

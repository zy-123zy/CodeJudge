package com.example.system.service;

import com.example.api.dto.ProblemDTO;
import com.example.system.entity.Problem;
import com.example.system.entity.TestCase;
import com.example.system.mapper.ProblemListItemMapper;
import com.example.system.service.ProblemService;
import com.example.system.service.TestCaseService;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@org.springframework.stereotype.Service
public class JudgeProblemService implements com.example.api.JudgeProblemLookup {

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
    @Override
    public ProblemDTO getProblemForJudge(String id) {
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

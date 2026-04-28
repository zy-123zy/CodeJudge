package com.example.system.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.common.core.result.R;
import com.example.common.security.annotation.RequireRole;
import com.example.system.dto.ProblemCreateReq;
import com.example.system.dto.ProblemUpdateReq;
import com.example.system.entity.Problem;
import com.example.system.entity.TestCase;
import com.example.system.mapper.ProblemListItemMapper;
import com.example.system.service.ProblemService;
import com.example.system.service.TestCaseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 题目管理 Controller
 */
@Tag(name = "题目管理", description = "题目 CRUD 与多维度筛选")
@RestController
@RequestMapping("/problem")
public class ProblemController {

    @Autowired
    private ProblemService problemService;

    @Autowired
    private TestCaseService testCaseService;

    @Autowired
    private ProblemListItemMapper problemListItemMapper;

    /**
     * 题目列表（分页 + 筛选 + 排序）
     */
    @Operation(summary = "题目列表")
    @GetMapping("/list")
    public R<IPage<Problem>> listProblems(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) List<String> tagIds,
            @RequestParam(defaultValue = "createTime") String orderBy,
            @RequestParam(defaultValue = "DESC") String orderDir) {

        IPage<Problem> result = problemService.listProblems(page, size, title, difficulty, tagIds, orderBy, orderDir);
        return R.ok(result);
    }

    /**
     * 题目详情（含标签，公开访问）
     */
    @Operation(summary = "题目详情")
    @GetMapping("/{id}")
    public R<Problem> getProblemById(@PathVariable String id) {
        Problem problem = problemService.getProblemById(id);
        return R.ok(problem);
    }

    /**
     * 题目详情（含用户最近提交摘要，需认证）
     */
    @Operation(summary = "题目详情（含用户提交摘要）")
    @GetMapping("/{id}/detail")
    public R<Problem> getProblemDetail(@PathVariable String id,
                                       @RequestHeader(value = "X-User-Id", required = false) String userId) {
        Problem problem = problemService.getProblemDetail(id, userId);
        return R.ok(problem);
    }

    /**
     * 管理员创建题目
     */
    @Operation(summary = "管理员创建题目")
    @RequireRole("admin")
    @PostMapping
    public R<Problem> createProblem(@RequestBody ProblemCreateReq req) {
        Problem problem = new Problem();
        problem.setTitle(req.getTitle());
        problem.setDescription(req.getDescription());
        problem.setInputDesc(req.getInputDesc());
        problem.setOutputDesc(req.getOutputDesc());
        problem.setHint(req.getHint());
        problem.setTimeLimit(req.getTimeLimit());
        problem.setMemoryLimit(req.getMemoryLimit());
        problem.setDifficulty(req.getDifficulty());
        problem.setIsPublic(req.getIsPublic());
        Problem created = problemService.createProblem(problem);
        return R.ok(created);
    }

    /**
     * 管理员编辑题目
     */
    @Operation(summary = "管理员编辑题目")
    @RequireRole("admin")
    @PutMapping("/{id}")
    public R<Problem> updateProblem(@PathVariable String id, @RequestBody ProblemUpdateReq req) {
        Problem update = new Problem();
        update.setTitle(req.getTitle());
        update.setDescription(req.getDescription());
        update.setInputDesc(req.getInputDesc());
        update.setOutputDesc(req.getOutputDesc());
        update.setHint(req.getHint());
        update.setTimeLimit(req.getTimeLimit());
        update.setMemoryLimit(req.getMemoryLimit());
        update.setDifficulty(req.getDifficulty());
        update.setIsPublic(req.getIsPublic());
        Problem updated = problemService.updateProblem(id, update);
        return R.ok(updated);
    }

    /**
     * 管理员软删除题目
     */
    @Operation(summary = "管理员删除题目")
    @RequireRole("admin")
    @DeleteMapping("/{id}")
    public R<Void> deleteProblem(@PathVariable String id) {
        problemService.deleteProblem(id);
        return R.ok();
    }

    // ---- 测试用例管理（管理员） ----

    /**
     * 获取指定题目的测试用例列表
     */
    @Operation(summary = "获取测试用例列表")
    @RequireRole("admin")
    @GetMapping("/{id}/test-cases")
    public R<List<TestCase>> getTestCases(@PathVariable String id) {
        List<TestCase> testCases = testCaseService.getTestCasesByProblemId(id);
        return R.ok(testCases);
    }

    /**
     * 新增测试用例
     */
    @Operation(summary = "新增测试用例")
    @RequireRole("admin")
    @PostMapping("/{id}/test-case")
    public R<TestCase> addTestCase(@PathVariable String id, @RequestBody TestCase testCase) {
        testCase.setProblemId(id);
        TestCase created = testCaseService.addTestCase(testCase);
        return R.ok(created);
    }

    /**
     * 编辑测试用例
     */
    @Operation(summary = "编辑测试用例")
    @RequireRole("admin")
    @PutMapping("/test-case/{id}")
    public R<TestCase> updateTestCase(@PathVariable String id, @RequestBody TestCase update) {
        TestCase result = testCaseService.updateTestCase(id, update);
        return R.ok(result);
    }

    /**
     * 删除测试用例
     */
    @Operation(summary = "删除测试用例")
    @RequireRole("admin")
    @DeleteMapping("/test-case/{id}")
    public R<Void> deleteTestCase(@PathVariable String id) {
        testCaseService.deleteTestCase(id);
        return R.ok();
    }

    /**
     * 获取题目判题所需完整信息（含测试用例，仅供判题机内部调用）
     */
    @Operation(summary = "获取题目判题信息（内部接口）")
    @GetMapping("/{id}/judge")
    public R<Map<String, Object>> getProblemForJudge(@PathVariable String id) {
        Problem problem = problemService.getProblemById(id);
        if (problem == null) {
            return R.fail(404, "题目不存在");
        }
        List<TestCase> testCases = testCaseService.getTestCasesByProblemId(id);
        List<String> problemListIds = problemListItemMapper.selectListIdsByProblemId(id);
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("id", problem.getId());
        result.put("title", problem.getTitle());
        result.put("difficulty", problem.getDifficulty());
        result.put("timeLimit", problem.getTimeLimit());
        result.put("memoryLimit", problem.getMemoryLimit());
        result.put("passCount", problem.getPassCount());
        result.put("submitCount", problem.getSubmitCount());
        result.put("testCases", testCases);
        result.put("problemListIds", problemListIds);
        return R.ok(result);
    }

    /**
     * 批量上传测试用例（接收 OSS ZIP 文件 URL）
     */
    @Operation(summary = "批量上传测试用例")
    @RequireRole("admin")
    @PostMapping("/{id}/test-cases/batch")
    public R<Integer> batchUploadTestCases(@PathVariable String id, @RequestBody Map<String, Object> body) {
        String ossUrl = (String) body.get("ossUrl");
        // OSS ZIP 解析留给后续迭代实现，此处接收已解析的 testCases 列表
        @SuppressWarnings("unchecked")
        List<Map<String, String>> rawCases = (List<Map<String, String>>) body.get("testCases");

        if (rawCases == null || rawCases.isEmpty()) {
            return R.fail(400, "测试用例列表不能为空");
        }

        List<TestCase> testCases = rawCases.stream().map(m -> {
            TestCase tc = new TestCase();
            tc.setInput(m.get("input"));
            tc.setExpectedOutput(m.get("expectedOutput"));
            return tc;
        }).toList();

        int count = testCaseService.batchUploadTestCases(id, testCases);
        return R.ok(count);
    }
}

package com.example.system.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.common.core.result.R;
import com.example.common.security.annotation.RequireRole;
import com.example.system.entity.ProblemList;
import com.example.system.entity.ProblemListItem;
import com.example.system.service.ProblemListService;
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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 题单管理 Controller
 */
@Tag(name = "题单管理", description = "题单 CRUD、浏览、收藏与进度")
@RestController
@RequestMapping("/api/system")
public class ProblemListController {

    @Autowired
    private ProblemListService problemListService;

    // ======================== 浏览 ========================

    /**
     * 题单列表浏览（分页 + 按类型筛选 + 热度排序）
     */
    @Operation(summary = "题单列表浏览")
    @GetMapping("/problem-list")
    public R<IPage<ProblemList>> browseProblemLists(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String type) {
        IPage<ProblemList> result = problemListService.browseProblemLists(page, size, type);
        return R.ok(result);
    }

    /**
     * 热门题单（Redis 缓存）
     */
    @Operation(summary = "热门题单缓存接口")
    @GetMapping("/problem-list/hot")
    public R<List<ProblemList>> getHotProblemLists(
            @RequestParam(required = false) String type) {
        List<ProblemList> result = problemListService.getHotProblemLists(type);
        return R.ok(result);
    }

    // ======================== 管理端 CRUD ========================

    /**
     * 管理员创建题单
     */
    @Operation(summary = "管理员创建题单")
    @RequireRole("admin")
    @PostMapping("/problem-list")
    public R<ProblemList> createProblemList(@RequestBody ProblemList problemList) {
        ProblemList created = problemListService.createProblemList(problemList);
        return R.ok(created);
    }

    /**
     * 管理员编辑题单（含题目列表排序调整）
     */
    @Operation(summary = "管理员编辑题单")
    @RequireRole("admin")
    @PutMapping("/problem-list/{id}")
    public R<ProblemList> updateProblemList(@PathVariable String id,
                                            @RequestBody Map<String, Object> body) {
        ProblemList update = new ProblemList();
        // 解析基本字段
        if (body.containsKey("name")) update.setName((String) body.get("name"));
        if (body.containsKey("coverUrl")) update.setCoverUrl((String) body.get("coverUrl"));
        if (body.containsKey("description")) update.setDescription((String) body.get("description"));
        if (body.containsKey("type")) update.setType((String) body.get("type"));

        ProblemList result = problemListService.updateProblemList(id, update);

        // 如果请求中包含题目列表，更新关联
        if (body.containsKey("items")) {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> rawItems = (List<Map<String, Object>>) body.get("items");
            if (rawItems != null) {
                List<ProblemListItem> items = rawItems.stream().map(m -> {
                    ProblemListItem item = new ProblemListItem();
                    item.setProblemId((String) m.get("problemId"));
                    if (m.containsKey("sortOrder") && m.get("sortOrder") != null) {
                        item.setSortOrder(((Number) m.get("sortOrder")).intValue());
                    }
                    return item;
                }).toList();
                problemListService.updateProblemListItems(id, items);
            }
        }

        return R.ok(result);
    }

    /**
     * 管理员软删除题单
     */
    @Operation(summary = "管理员删除题单")
    @RequireRole("admin")
    @DeleteMapping("/problem-list/{id}")
    public R<Void> deleteProblemList(@PathVariable String id) {
        problemListService.deleteProblemList(id);
        return R.ok();
    }

    // ======================== 详情 + 进度 ========================

    /**
     * 题单详情（含用户完成状态 + 进度条）
     */
    @Operation(summary = "题单详情")
    @GetMapping("/problem-list/{id}")
    public R<Map<String, Object>> getProblemListDetail(
            @PathVariable String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        ProblemList problemList = problemListService.getProblemListDetail(id, userId);

        List<Map<String, Object>> problems = problemListService.getProblemListProblems(id, userId);

        Map<String, Object> progress = problemListService.getProgress(id, userId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("problemList", problemList);
        result.put("problems", problems);
        result.put("progress", progress);
        return R.ok(result);
    }

    // ======================== 收藏 ========================

    /**
     * 收藏题单（需 JWT 鉴权）
     */
    @Operation(summary = "收藏题单")
    @PostMapping("/problem-list/{id}/favorite")
    public R<Void> favoriteProblemList(
            @PathVariable String id,
            @RequestHeader(value = "X-User-Id") String userId) {
        problemListService.favoriteProblemList(userId, id);
        return R.ok();
    }

    /**
     * 取消收藏
     */
    @Operation(summary = "取消收藏")
    @DeleteMapping("/problem-list/{id}/favorite")
    public R<Void> unfavoriteProblemList(
            @PathVariable String id,
            @RequestHeader(value = "X-User-Id") String userId) {
        problemListService.unfavoriteProblemList(userId, id);
        return R.ok();
    }

    /**
     * 用户收藏列表（分页）
     */
    @Operation(summary = "收藏列表")
    @GetMapping("/user/favorites")
    public R<IPage<ProblemList>> getUserFavorites(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestHeader(value = "X-User-Id") String userId) {
        IPage<ProblemList> result = problemListService.getUserFavorites(page, size, userId);
        return R.ok(result);
    }
}

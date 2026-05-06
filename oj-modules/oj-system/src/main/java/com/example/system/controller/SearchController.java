package com.example.system.controller;

import com.example.common.core.result.R;
import com.example.system.service.SearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 搜索 Controller（公开访问）
 */
@Tag(name = "搜索", description = "全文搜索、搜索建议与题单搜索")
@RestController
@RequestMapping("/api/search")
public class SearchController {

    @Autowired
    private SearchService searchService;

    /**
     * 搜索题目（全文搜索 + 筛选 + 排序）
     */
    @Operation(summary = "搜索题目")
    @GetMapping("/problem")
    public R<Map<String, Object>> searchProblems(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) List<String> tags,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(defaultValue = "score") String sortBy) {
        Map<String, Object> result = searchService.searchProblems(keyword, difficulty, tags, pageNum, pageSize, sortBy);
        return R.ok(result);
    }

    /**
     * 搜索建议词（prefix 匹配）
     */
    @Operation(summary = "搜索建议词")
    @GetMapping("/suggest")
    public R<List<String>> searchSuggest(@RequestParam String keyword) {
        List<String> suggestions = searchService.searchSuggest(keyword);
        return R.ok(suggestions);
    }

    /**
     * 搜索题单（全文搜索 + 类型筛选）
     */
    @Operation(summary = "搜索题单")
    @GetMapping("/problem-list")
    public R<Map<String, Object>> searchProblemLists(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        Map<String, Object> result = searchService.searchProblemLists(keyword, type, pageNum, pageSize);
        return R.ok(result);
    }
}

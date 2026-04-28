package com.example.system.service;

import java.util.List;
import java.util.Map;

/**
 * 搜索服务接口（基于 Elasticsearch）
 */
public interface SearchService {

    /**
     * 搜索题目（全文搜索 + 筛选 + 排序 + 高亮）
     *
     * @param keyword    搜索关键词（matchQuery title + description IK 分词）
     * @param difficulty 难度筛选（可选）
     * @param tags       标签筛选（可选）
     * @param pageNum    页码（从 1 开始）
     * @param pageSize   每页条数
     * @param sortBy     排序字段：score / passCount / createTime
     * @return 搜索结果（含高亮 + 分页信息）
     */
    Map<String, Object> searchProblems(String keyword, String difficulty, List<String> tags,
                                       int pageNum, int pageSize, String sortBy);

    /**
     * 搜索建议词（Completion Suggester，prefix 匹配 title.suggest）
     *
     * @param prefix 前缀关键词
     * @return Top 10 建议词列表
     */
    List<String> searchSuggest(String prefix);

    /**
     * 搜索题单（全文搜索 + 类型筛选 + 排序）
     *
     * @param keyword  搜索关键词（matchQuery name + description）
     * @param type     类型筛选（可选）
     * @param pageNum  页码（从 1 开始）
     * @param pageSize 每页条数
     * @return 搜索结果（含分页信息）
     */
    Map<String, Object> searchProblemLists(String keyword, String type, int pageNum, int pageSize);
}

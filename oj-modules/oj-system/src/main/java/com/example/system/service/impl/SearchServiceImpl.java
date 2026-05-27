package com.example.system.service.impl;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Operator;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.RangeQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.TermQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.WildcardQuery;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.CompletionSuggester;
import co.elastic.clients.elasticsearch.core.search.FieldSuggester;
import co.elastic.clients.elasticsearch.core.search.Highlight;
import co.elastic.clients.elasticsearch.core.search.HighlightField;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.elasticsearch.core.search.Suggester;
import co.elastic.clients.elasticsearch.core.search.Suggestion;
import com.example.common.core.constant.Constants;
import com.example.system.config.EsIndexConfig;
import com.example.system.service.SearchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 搜索服务实现（基于 Elasticsearch 8.x Java Client）
 */
@Service
public class SearchServiceImpl implements SearchService {

    private static final Logger log = LoggerFactory.getLogger(SearchServiceImpl.class);

    private static final List<String> ALLOWED_SORT_FIELDS = List.of("score", "passCount", "createTime");

    @Autowired
    private ElasticsearchClient esClient;

    // ======================== Problem Search ========================

    @Override
    public Map<String, Object> searchProblems(String keyword, String difficulty, List<String> tags,
                                              int pageNum, int pageSize, String sortBy) {
        try {
            if (pageNum < 1) pageNum = 1;
            final int effectivePageSize = (pageSize < 1 || pageSize > Constants.MAX_PAGE_SIZE)
                    ? Constants.DEFAULT_PAGE_SIZE : pageSize;
            final String effectiveSortBy = (sortBy == null || !ALLOWED_SORT_FIELDS.contains(sortBy))
                    ? "score" : sortBy;

            int from = (pageNum - 1) * effectivePageSize;

            // 构建 Bool Query
            BoolQuery.Builder boolBuilder = new BoolQuery.Builder();

            // 关键词匹配：IK 分词整词优先，同时支持通配符模糊搜索
            if (keyword != null && !keyword.isEmpty()) {
                String keywordPattern = "*" + escapeWildcard(keyword.trim()) + "*";
                boolBuilder.should(Query.of(q -> q
                        .multiMatch(mm -> mm
                                .fields("title", "description")
                                .query(keyword)
                                .operator(Operator.And)
                        )));
                boolBuilder.should(Query.of(q -> q
                        .wildcard(WildcardQuery.of(w -> w
                                .field("title")
                                .value(keywordPattern)
                                .caseInsensitive(true)))));
                boolBuilder.should(Query.of(q -> q
                        .wildcard(WildcardQuery.of(w -> w
                                .field("description")
                                .value(keywordPattern)
                                .caseInsensitive(true)))));
                boolBuilder.minimumShouldMatch("1");
            }

            // filter: 仅搜索公开且未删除的题目
            boolBuilder.filter(Query.of(q -> q.term(TermQuery.of(t -> t.field("isPublic").value(1)))));
            boolBuilder.filter(Query.of(q -> q.term(TermQuery.of(t -> t.field("isDeleted").value(0)))));

            // filter: 难度筛选
            if (difficulty != null && !difficulty.isEmpty()) {
                boolBuilder.filter(Query.of(q -> q.term(TermQuery.of(t -> t.field("difficulty").value(difficulty)))));
            }

            // filter: 标签筛选（AND 逻辑：需同时包含所有指定标签）
            if (tags != null && !tags.isEmpty()) {
                for (String tag : tags) {
                    boolBuilder.filter(Query.of(q -> q.term(TermQuery.of(t -> t.field("tags").value(tag)))));
                }
            }

            // 高亮配置
            Highlight highlight = Highlight.of(h -> h
                    .fields("title", HighlightField.of(hf -> hf
                            .preTags("<em>")
                            .postTags("</em>")
                            .numberOfFragments(0)))
                    .fields("description", HighlightField.of(hf -> hf
                            .preTags("<em>")
                            .postTags("</em>")
                            .numberOfFragments(1)
                            .fragmentSize(150))));

            // 排序
            List<co.elastic.clients.elasticsearch._types.SortOptions> sorts = new ArrayList<>();
            if ("score".equals(sortBy)) {
                sorts.add(co.elastic.clients.elasticsearch._types.SortOptions.of(s -> s
                        .score(sc -> sc.order(SortOrder.Desc))));
            } else {
                sorts.add(co.elastic.clients.elasticsearch._types.SortOptions.of(s -> s
                        .field(f -> f.field(effectiveSortBy).order(SortOrder.Desc))));
            }

            // 构建 SearchRequest
            SearchRequest request = SearchRequest.of(s -> s
                    .index(EsIndexConfig.PROBLEM_INDEX)
                    .query(q -> q.bool(boolBuilder.build()))
                    .highlight(highlight)
                    .sort(sorts)
                    .from(from)
                    .size(effectivePageSize));

            SearchResponse<Map> response = esClient.search(request, Map.class);

            // 组装返回结果
            List<Map<String, Object>> resultList = new ArrayList<>();
            for (Hit<Map> hit : response.hits().hits()) {
                Map<String, Object> item = new LinkedHashMap<>(hit.source());

                // 注入 ES _id
                if (item != null) {
                    item.put("id", hit.id());
                }

                // 注入高亮
                Map<String, List<String>> highlights = hit.highlight();
                if (highlights != null) {
                    Map<String, String> hlMap = new LinkedHashMap<>();
                    for (Map.Entry<String, List<String>> entry : highlights.entrySet()) {
                        if (entry.getValue() != null && !entry.getValue().isEmpty()) {
                            hlMap.put(entry.getKey(), entry.getValue().get(0));
                        }
                    }
                    if (!hlMap.isEmpty()) {
                        item.put("_highlight", hlMap);
                    }
                }

                resultList.add(item);
            }

            long total = response.hits().total() != null ? response.hits().total().value() : 0;

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("list", resultList);
            result.put("total", total);
            result.put("pageNum", pageNum);
            result.put("pageSize", pageSize);
            return result;

        } catch (Exception e) {
            log.error("ES 题目搜索失败, keyword={}", keyword, e);
            return buildEmptyResult(pageNum, pageSize);
        }
    }

    // ======================== Suggest ========================

    @Override
    public List<String> searchSuggest(String prefix) {
        if (prefix == null || prefix.isEmpty()) {
            return Collections.emptyList();
        }

        try {
            Suggester suggester = Suggester.of(sg -> sg
                    .suggesters("title_suggest", FieldSuggester.of(fs -> fs
                            .completion(CompletionSuggester.of(cs -> cs
                                    .field("title_suggest")
                                    .size(10)
                                    .skipDuplicates(true)))
                            .prefix(prefix))));

            co.elastic.clients.elasticsearch.core.SearchRequest request =
                    co.elastic.clients.elasticsearch.core.SearchRequest.of(s -> s
                            .index(EsIndexConfig.PROBLEM_INDEX)
                            .suggest(suggester));

            co.elastic.clients.elasticsearch.core.SearchResponse<Map> response =
                    esClient.search(request, Map.class);

            List<String> suggestions = new ArrayList<>();
            List<Suggestion<Map>> suggestResults = response.suggest().get("title_suggest");
            if (suggestResults != null) {
                for (Suggestion<Map> suggestion : suggestResults) {
                    if (suggestion.completion() != null) {
                        suggestion.completion().options().forEach(opt -> {
                            if (opt.text() != null && !opt.text().isEmpty()) {
                                suggestions.add(opt.text());
                            }
                        });
                    }
                }
            }

            return suggestions.stream().distinct().limit(10).collect(Collectors.toList());

        } catch (Exception e) {
            log.error("ES 搜索建议失败, prefix={}", prefix, e);
            return Collections.emptyList();
        }
    }

    // ======================== ProblemList Search ========================

    @Override
    public Map<String, Object> searchProblemLists(String keyword, String type, int pageNum, int pageSize) {
        try {
            if (pageNum < 1) pageNum = 1;
            final int effectivePageSize = (pageSize < 1 || pageSize > Constants.MAX_PAGE_SIZE)
                    ? Constants.DEFAULT_PAGE_SIZE : pageSize;

            int from = (pageNum - 1) * effectivePageSize;

            // 构建 Bool Query
            BoolQuery.Builder boolBuilder = new BoolQuery.Builder();

            // 关键词匹配：IK 分词整词优先，同时支持通配符模糊搜索
            if (keyword != null && !keyword.isEmpty()) {
                String keywordPattern = "*" + escapeWildcard(keyword.trim()) + "*";
                boolBuilder.should(Query.of(q -> q
                        .multiMatch(mm -> mm
                                .fields("name", "description")
                                .query(keyword)
                                .operator(Operator.And)
                        )));
                boolBuilder.should(Query.of(q -> q
                        .wildcard(WildcardQuery.of(w -> w
                                .field("name")
                                .value(keywordPattern)
                                .caseInsensitive(true)))));
                boolBuilder.should(Query.of(q -> q
                        .wildcard(WildcardQuery.of(w -> w
                                .field("description")
                                .value(keywordPattern)
                                .caseInsensitive(true)))));
                boolBuilder.minimumShouldMatch("1");
            }

            // filter: 仅搜索未删除的题单
            boolBuilder.filter(Query.of(q -> q.term(TermQuery.of(t -> t.field("isDeleted").value(0)))));

            // filter: 类型筛选
            if (type != null && !type.isEmpty()) {
                boolBuilder.filter(Query.of(q -> q.term(TermQuery.of(t -> t.field("type").value(type)))));
            }

            // Build search request (sort by completeCount desc)
            SearchRequest request = SearchRequest.of(s -> s
                    .index(EsIndexConfig.PROBLEM_LIST_INDEX)
                    .query(q -> q.bool(boolBuilder.build()))
                    .sort(sorts -> sorts.field(f -> f.field("completeCount").order(SortOrder.Desc)))
                    .from(from)
                    .size(effectivePageSize));

            SearchResponse<Map> response = esClient.search(request, Map.class);

            List<Map<String, Object>> resultList = new ArrayList<>();
            for (Hit<Map> hit : response.hits().hits()) {
                Map<String, Object> item = new LinkedHashMap<>(hit.source());
                if (item != null) {
                    item.put("id", hit.id());
                }
                resultList.add(item);
            }

            long total = response.hits().total() != null ? response.hits().total().value() : 0;

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("list", resultList);
            result.put("total", total);
            result.put("pageNum", pageNum);
            result.put("pageSize", pageSize);
            return result;

        } catch (Exception e) {
            log.error("ES 题单搜索失败, keyword={}", keyword, e);
            return buildEmptyResult(pageNum, pageSize);
        }
    }

    // ======================== 内部方法 ========================

    /**
     * 转义通配符查询中的特殊字符，避免用户输入 * ? 影响查询语法
     */
    private String escapeWildcard(String keyword) {
        return keyword.replace("\\", "\\\\")
                .replace("*", "\\*")
                .replace("?", "\\?");
    }

    private Map<String, Object> buildEmptyResult(int pageNum, int pageSize) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("list", Collections.emptyList());
        result.put("total", 0L);
        result.put("pageNum", pageNum);
        result.put("pageSize", pageSize);
        return result;
    }
}

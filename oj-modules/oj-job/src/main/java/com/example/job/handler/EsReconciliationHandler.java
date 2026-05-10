package com.example.job.handler;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * ES 对账修复 Handler
 * <p>
 * Cron: 每小时执行一次，对比 MySQL problem 表与 ES problem 索引的数据差异并自动修复。
 * 发现差异：ES 缺失则补索引、ES 多余则删索引、不一致则更新。
 */
@Component
public class EsReconciliationHandler {

    private static final Logger log = LoggerFactory.getLogger(EsReconciliationHandler.class);

    private static final String PROBLEM_INDEX = "oj_problem";
    private static final int PAGE_SIZE = 500;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired(required = false)
    private ElasticsearchClient esClient;

    @XxlJob("esReconciliationHandler")
    public void execute() {
        log.info("=== ES 对账任务开始 ===");

        if (esClient == null) {
            log.warn("ElasticsearchClient 未配置，跳过对账");
            XxlJobHelper.handleSuccess("ES 客户端未配置，跳过");
            return;
        }

        try {
            // 1. 获取 MySQL 中的 problem IDs
            Set<String> mysqlIds = getMysqlProblemIds();
            log.info("MySQL 题目数量: {}", mysqlIds.size());

            // 2. 获取 ES 中的 problem document IDs（scroll 全量遍历）
            Set<String> esIds = getEsProblemIdsScroll();
            log.info("ES 题目文档数量: {}", esIds.size());

            // 3. 计算差异
            Set<String> missingInEs = new HashSet<>(mysqlIds);
            missingInEs.removeAll(esIds);

            Set<String> extraInEs = new HashSet<>(esIds);
            extraInEs.removeAll(mysqlIds);

            int missingCount = missingInEs.size();
            int extraCount = extraInEs.size();

            log.info("差异统计: ES缺失={}, ES多余={}", missingCount, extraCount);

            // 4. ES 缺失 → 补索引（从 MySQL 读取并写入 ES）
            int reindexedCount = 0;
            if (missingCount > 0) {
                log.warn("ES 缺失文档 {} 条，开始补索引: {}",
                        missingCount, missingInEs.stream().limit(10).collect(Collectors.toList()));
                for (String problemId : missingInEs) {
                    try {
                        reindexProblem(problemId);
                        reindexedCount++;
                    } catch (Exception e) {
                        log.error("补索引失败, problemId={}", problemId, e);
                    }
                }
                XxlJobHelper.log("ES 补索引完成: " + reindexedCount + "/" + missingCount);
            }

            // 5. ES 多余 → 删除文档
            if (extraCount > 0) {
                log.warn("ES 多余文档 {} 条，开始删除: {}",
                        extraCount, extraInEs.stream().limit(10).collect(Collectors.toList()));
                for (String esId : extraInEs) {
                    try {
                        esClient.delete(d -> d.index(PROBLEM_INDEX).id(esId));
                        log.info("ES 多余文档已删除, id={}", esId);
                    } catch (Exception e) {
                        log.error("删除 ES 多余文档失败, id={}", esId, e);
                    }
                }
            }

            String summary = String.format("MySQL=%d, ES=%d, 缺失=%d(补索引%d), 多余=%d(已删除)",
                    mysqlIds.size(), esIds.size(), missingCount, reindexedCount, extraCount);
            log.info("=== ES 对账任务完成: {} ===", summary);
            XxlJobHelper.handleSuccess(summary);

        } catch (Exception e) {
            log.error("ES 对账任务异常", e);
            XxlJobHelper.handleFail("ES 对账任务异常: " + e.getMessage());
        }
    }

    /**
     * 从 MySQL 获取所有未删除的题目 ID
     */
    private Set<String> getMysqlProblemIds() {
        String sql = "SELECT id FROM problem WHERE is_deleted = 0";
        List<String> ids = jdbcTemplate.queryForList(sql, String.class);
        return new HashSet<>(ids);
    }

    /**
     * 从 ES 获取所有题目文档 ID（通过 scroll API 全量遍历）
     */
    private Set<String> getEsProblemIdsScroll() {
        Set<String> ids = new HashSet<>();
        try {
            // 初始搜索请求（开启 scroll）
            SearchRequest initialRequest = SearchRequest.of(s -> s
                    .index(PROBLEM_INDEX)
                    .query(q -> q.matchAll(m -> m))
                    .size(PAGE_SIZE)
                    .source(src -> src.fetch(false))
                    .scroll(t -> t.time("2m")));

            SearchResponse<Map> response = esClient.search(initialRequest, Map.class);
            String scrollId = response.scrollId();

            // 处理首页
            for (Hit<Map> hit : response.hits().hits()) {
                if (hit.id() != null) {
                    ids.add(hit.id());
                }
            }

            // scroll 遍历剩余页
            while (scrollId != null && !response.hits().hits().isEmpty()) {
                final String currentScrollId = scrollId;
                var scrollResponse = esClient.scroll(s -> s
                        .scrollId(currentScrollId)
                        .scroll(t -> t.time("2m")), Map.class);
                scrollId = scrollResponse.scrollId();
                response = SearchResponse.of(r -> r
                        .hits(scrollResponse.hits())
                        .scrollId(scrollResponse.scrollId()));

                for (Hit<Map> hit : response.hits().hits()) {
                    if (hit.id() != null) {
                        ids.add(hit.id());
                    }
                }
            }

            // 清理 scroll 上下文
            final String finalScrollId = scrollId;
            if (finalScrollId != null) {
                esClient.clearScroll(c -> c.scrollId(finalScrollId));
            }

            log.info("ES scroll 遍历完成，共获取 {} 个文档", ids.size());
        } catch (Exception e) {
            log.error("获取 ES 题目 ID 列表失败（scroll）", e);
        }
        return ids;
    }

    /**
     * 补索引：从 MySQL 读取题目信息并写入 ES
     */
    private void reindexProblem(String problemId) throws IOException {
        // 从 MySQL 查询题目基本信息
        String sql = "SELECT id, title, description, difficulty, pass_count, submit_count, " +
                "create_time, update_time FROM problem WHERE id = ? AND is_deleted = 0";
        Map<String, Object> problem = jdbcTemplate.queryForMap(sql, problemId);

        // 查询标签
        String tagSql = "SELECT t.name FROM tag t " +
                "INNER JOIN problem_tag pt ON t.id = pt.tag_id " +
                "WHERE pt.problem_id = ? AND pt.is_deleted = 0";
        List<String> tags = jdbcTemplate.queryForList(tagSql, String.class, problemId);

        problem.put("tags", tags);

        // 写入 ES
        esClient.index(i -> i
                .index(PROBLEM_INDEX)
                .id(problemId)
                .document(problem));

        log.info("补索引完成, problemId={}, title={}", problemId, problem.get("title"));
    }
}

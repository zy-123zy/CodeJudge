package com.example.job.handler;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import com.example.system.config.EsIndexConfig;
import com.example.system.mq.consumer.EsSyncConsumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/** 每小时重建题目、题单的最新文档，并清理已删除的文档。 */
@Component
public class EsReconciliationHandler {
    private static final Logger log = LoggerFactory.getLogger(EsReconciliationHandler.class);
    private static final int PAGE_SIZE = 500;

    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private ElasticsearchClient esClient;
    @Autowired
    private EsSyncConsumer esSyncConsumer;

    @Scheduled(cron = "0 5 * * * *")
    public void execute() {
        reconcile("problem", EsIndexConfig.PROBLEM_INDEX);
        reconcile("problem_list", EsIndexConfig.PROBLEM_LIST_INDEX);
    }

    private void reconcile(String entityType, String index) {
        try {
            // 表名仅来自上方固定调用。分页读取所有 ID，也处理逻辑删除记录。
            String lastId = "";
            while (true) {
                List<String> ids = jdbcTemplate.queryForList(
                        "SELECT id FROM " + entityType + " WHERE id > ? ORDER BY id LIMIT ?",
                        String.class, lastId, PAGE_SIZE);
                for (String id : ids) {
                    sync(entityType, id);
                }
                if (ids.size() < PAGE_SIZE) {
                    break;
                }
                lastId = ids.get(ids.size() - 1);
            }
            // 检查 ES 的全部 ID，查询最新数据库状态，覆盖物理删除及并发修改。
            String scrollId = null;
            try {
                var response = esClient.search(SearchRequest.of(s -> s.index(index)
                        .size(PAGE_SIZE).source(src -> src.fetch(false))
                        .query(q -> q.matchAll(m -> m)).scroll(t -> t.time("2m"))), Map.class);
                scrollId = response.scrollId();
                var hits = response.hits().hits();
                while (!hits.isEmpty()) {
                    for (var hit : hits) {
                        sync(entityType, hit.id());
                    }
                    if (scrollId == null) {
                        break;
                    }
                    String currentScrollId = scrollId;
                    var next = esClient.scroll(s -> s.scrollId(currentScrollId)
                            .scroll(t -> t.time("2m")), Map.class);
                    scrollId = next.scrollId();
                    hits = next.hits().hits();
                }
            } finally {
                if (scrollId != null) {
                    String finalScrollId = scrollId;
                    esClient.clearScroll(c -> c.scrollId(finalScrollId));
                }
            }
            log.info("ES 对账完成, index={}", index);
        } catch (Exception e) {
            log.error("ES 对账失败，下次调度重试, index={}", index, e);
        }
    }

    private void sync(String entityType, String id) throws java.io.IOException {
        // 与 MQ 消费共用映射、标签 ID、搜索建议及删除处理。
        esSyncConsumer.handleUpdate(entityType, id);
    }
}

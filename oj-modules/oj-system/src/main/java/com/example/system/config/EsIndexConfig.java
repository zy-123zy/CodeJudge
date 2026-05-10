package com.example.system.config;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.mapping.CompletionProperty;
import co.elastic.clients.elasticsearch._types.mapping.Property;
import co.elastic.clients.elasticsearch.indices.CreateIndexRequest;
import co.elastic.clients.elasticsearch.indices.ExistsRequest;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;

/**
 * Elasticsearch 索引初始化配置
 * 应用启动时检查 problem 和 problem_list 索引是否存在，不存在则自动创建
 */
@Configuration
public class EsIndexConfig {

    private static final Logger log = LoggerFactory.getLogger(EsIndexConfig.class);

    public static final String PROBLEM_INDEX = "problem";
    public static final String PROBLEM_LIST_INDEX = "problem_list";

    @Autowired
    private ElasticsearchClient esClient;

    @PostConstruct
    public void initIndexes() {
        ensureProblemIndex();
        ensureProblemListIndex();
    }

    /**
     * 确保 problem 索引存在
     * mapping: title/description IK 分词 + completion suggester, difficulty/tags keyword,
     *          passCount/submitCount/passRate/createTime
     */
    private void ensureProblemIndex() {
        try {
            ExistsRequest existsReq = ExistsRequest.of(e -> e.index(PROBLEM_INDEX));
            boolean exists = esClient.indices().exists(existsReq).value();
            if (exists) {
                log.info("ES 索引 [{}] 已存在，跳过创建", PROBLEM_INDEX);
                return;
            }

            CreateIndexRequest request = CreateIndexRequest.of(c -> c
                    .index(PROBLEM_INDEX)
                    .settings(s -> s
                            .numberOfShards("1")
                            .numberOfReplicas("0")
                            .analysis(a -> a
                                    .analyzer("ik_max_word_analyzer", an -> an
                                            .custom(ca -> ca.tokenizer("ik_max_word")))
                                    .analyzer("ik_smart_analyzer", an -> an
                                            .custom(ca -> ca.tokenizer("ik_smart")))
                            )
                    )
                    .mappings(m -> m
                            .properties("id", Property.of(p -> p.keyword(k -> k)))
                            .properties("title", Property.of(p -> p.text(t -> t
                                    .analyzer("ik_max_word_analyzer")
                                    .searchAnalyzer("ik_smart_analyzer"))))
                            .properties("description", Property.of(p -> p.text(t -> t
                                    .analyzer("ik_max_word_analyzer")
                                    .searchAnalyzer("ik_smart_analyzer"))))
                            .properties("inputDesc", Property.of(p -> p.text(t -> t
                                    .analyzer("ik_max_word_analyzer")
                                    .searchAnalyzer("ik_smart_analyzer"))))
                            .properties("outputDesc", Property.of(p -> p.text(t -> t
                                    .analyzer("ik_max_word_analyzer")
                                    .searchAnalyzer("ik_smart_analyzer"))))
                            .properties("difficulty", Property.of(p -> p.keyword(k -> k)))
                            .properties("tags", Property.of(p -> p.keyword(k -> k)))
                            .properties("passCount", Property.of(p -> p.integer(ip -> ip)))
                            .properties("submitCount", Property.of(p -> p.integer(ip -> ip)))
                            .properties("passRate", Property.of(p -> p.double_(dp -> dp)))
                            .properties("isPublic", Property.of(p -> p.integer(ip -> ip)))
                            .properties("isDeleted", Property.of(p -> p.integer(ip -> ip)))
                            .properties("createTime", Property.of(p -> p.date(d -> d)))
                            .properties("title_suggest", Property.of(p -> p.completion(CompletionProperty.of(cp -> cp))))
                    )
            );

            esClient.indices().create(request);
            log.info("ES 索引 [{}] 创建成功（IK 分词 + completion suggester）", PROBLEM_INDEX);
        } catch (Exception e) {
            log.warn("ES 索引 [{}] 创建失败（ES 可能未启动），跳过索引初始化：{}", PROBLEM_INDEX, e.getMessage());
        }
    }

    /**
     * 确保 problem_list 索引存在
     * mapping: name/description IK 分词, type keyword, completeCount/problemCount/createTime
     */
    private void ensureProblemListIndex() {
        try {
            ExistsRequest existsReq = ExistsRequest.of(e -> e.index(PROBLEM_LIST_INDEX));
            boolean exists = esClient.indices().exists(existsReq).value();
            if (exists) {
                log.info("ES 索引 [{}] 已存在，跳过创建", PROBLEM_LIST_INDEX);
                return;
            }

            CreateIndexRequest request = CreateIndexRequest.of(c -> c
                    .index(PROBLEM_LIST_INDEX)
                    .settings(s -> s
                            .numberOfShards("1")
                            .numberOfReplicas("0")
                            .analysis(a -> a
                                    .analyzer("ik_max_word_analyzer", an -> an
                                            .custom(ca -> ca.tokenizer("ik_max_word")))
                                    .analyzer("ik_smart_analyzer", an -> an
                                            .custom(ca -> ca.tokenizer("ik_smart")))
                            )
                    )
                    .mappings(m -> m
                            .properties("id", Property.of(p -> p.keyword(k -> k)))
                            .properties("name", Property.of(p -> p.text(t -> t
                                    .analyzer("ik_max_word_analyzer")
                                    .searchAnalyzer("ik_smart_analyzer"))))
                            .properties("description", Property.of(p -> p.text(t -> t
                                    .analyzer("ik_max_word_analyzer")
                                    .searchAnalyzer("ik_smart_analyzer"))))
                            .properties("type", Property.of(p -> p.keyword(k -> k)))
                            .properties("completeCount", Property.of(p -> p.integer(ip -> ip)))
                            .properties("problemCount", Property.of(p -> p.integer(ip -> ip)))
                            .properties("isDeleted", Property.of(p -> p.integer(ip -> ip)))
                            .properties("createTime", Property.of(p -> p.date(d -> d)))
                    )
            );

            esClient.indices().create(request);
            log.info("ES 索引 [{}] 创建成功（IK 分词）", PROBLEM_LIST_INDEX);
        } catch (Exception e) {
            log.warn("ES 索引 [{}] 创建失败（ES 可能未启动），跳过索引初始化：{}", PROBLEM_LIST_INDEX, e.getMessage());
        }
    }
}

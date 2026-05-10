package com.example.system.mq.consumer;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.Refresh;
import co.elastic.clients.elasticsearch.core.DeleteRequest;
import co.elastic.clients.elasticsearch.core.IndexRequest;
import co.elastic.clients.elasticsearch.core.UpdateRequest;
import com.example.common.core.constant.Constants;
import com.example.common.core.constant.MqExchange;
import com.example.system.config.EsIndexConfig;
import com.example.system.entity.Problem;
import com.example.system.entity.ProblemList;
import com.example.system.mapper.ProblemListMapper;
import com.example.system.mapper.ProblemMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * ES 同步消息消费者
 * 监听 es.sync.queue，消费 MQ 消息并同步到 Elasticsearch
 */
@Component
public class EsSyncConsumer {

    private static final Logger log = LoggerFactory.getLogger(EsSyncConsumer.class);

    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private ElasticsearchClient esClient;

    @Autowired
    private ProblemMapper problemMapper;

    @Autowired
    private ProblemListMapper problemListMapper;

    /**
     * 监听 ES 同步队列
     *
     * @param messageBody 消息体 JSON 字符串
     * @param channel     RabbitMQ Channel（用于手动 ACK/NACK）
     * @param deliveryTag 投递标签
     */
    @RabbitListener(queues = MqExchange.ES_SYNC_QUEUE, ackMode = "MANUAL")
    public void onMessage(Map<String, Object> message, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        log.debug("收到 ES 同步消息: {}", message);

        try {

            String operation = (String) message.get("operation");
            String entityType = (String) message.get("entityType");
            String entityId = (String) message.get("entityId");

            if (operation == null || entityType == null || entityId == null) {
                log.warn("ES 同步消息字段缺失, message={}", message);
                channel.basicAck(deliveryTag, false);
                return;
            }

            // 根据操作类型和实体类型分发
            switch (operation) {
                case "create" -> handleCreate(entityType, entityId);
                case "update" -> handleUpdate(entityType, entityId);
                case "delete" -> handleDelete(entityType, entityId);
                default -> log.warn("未知 ES 同步操作类型: {}", operation);
            }

            // 成功 → 手动 ACK
            channel.basicAck(deliveryTag, false);
            log.info("ES 同步成功: {} {} id={}", operation, entityType, entityId);

        } catch (Exception e) {
            log.error("ES 同步失败, message={}", message, e);
            try {
                // 失败 → NACK requeue（自动重试，超出限次进入 DLX）
                channel.basicNack(deliveryTag, false, true);
            } catch (IOException ioEx) {
                log.error("NACK 发送失败", ioEx);
            }
        }
    }

    // ======================== 操作处理 ========================

    /**
     * 处理 create：查询 MySQL 完整信息 → 写入 ES
     */
    private void handleCreate(String entityType, String entityId) throws IOException {
        switch (entityType) {
            case "problem" -> {
                Problem problem = problemMapper.selectById(entityId);
                if (problem == null || problem.getIsDeleted() == Constants.IS_DELETED) {
                    log.warn("题目不存在或已删除, id={}, 跳过 ES 索引", entityId);
                    return;
                }
                Map<String, Object> doc = buildProblemDoc(problem);
                IndexRequest<Map<String, Object>> request = IndexRequest.of(i -> i
                        .index(EsIndexConfig.PROBLEM_INDEX)
                        .id(entityId)
                        .document(doc)
                        .refresh(Refresh.True));
                esClient.index(request);
                log.info("题目已索引到 ES: id={}", entityId);
            }
            case "problem_list" -> {
                ProblemList problemList = problemListMapper.selectById(entityId);
                if (problemList == null || problemList.getIsDeleted() == Constants.IS_DELETED) {
                    log.warn("题单不存在或已删除, id={}, 跳过 ES 索引", entityId);
                    return;
                }
                Map<String, Object> doc = buildProblemListDoc(problemList);
                IndexRequest<Map<String, Object>> request = IndexRequest.of(i -> i
                        .index(EsIndexConfig.PROBLEM_LIST_INDEX)
                        .id(entityId)
                        .document(doc)
                        .refresh(Refresh.True));
                esClient.index(request);
                log.info("题单已索引到 ES: id={}", entityId);
            }
            default -> log.warn("未知实体类型: {}", entityType);
        }
    }

    /**
     * 处理 update：查询最新信息 → 更新 ES 文档
     */
    private void handleUpdate(String entityType, String entityId) throws IOException {
        switch (entityType) {
            case "problem" -> {
                Problem problem = problemMapper.selectById(entityId);
                if (problem == null || problem.getIsDeleted() == Constants.IS_DELETED) {
                    // 已删除 → 从 ES 删除
                    handleDelete("problem", entityId);
                    return;
                }
                Map<String, Object> doc = buildProblemDoc(problem);
                UpdateRequest<Object, Object> request = UpdateRequest.of(u -> u
                        .index(EsIndexConfig.PROBLEM_INDEX)
                        .id(entityId)
                        .doc(doc)
                        .docAsUpsert(true)
                        .refresh(Refresh.True));
                esClient.update(request, Object.class);
                log.info("题目 ES 文档已更新: id={}", entityId);
            }
            case "problem_list" -> {
                ProblemList problemList = problemListMapper.selectById(entityId);
                if (problemList == null || problemList.getIsDeleted() == Constants.IS_DELETED) {
                    handleDelete("problem_list", entityId);
                    return;
                }
                Map<String, Object> doc = buildProblemListDoc(problemList);
                UpdateRequest<Object, Object> request = UpdateRequest.of(u -> u
                        .index(EsIndexConfig.PROBLEM_LIST_INDEX)
                        .id(entityId)
                        .doc(doc)
                        .docAsUpsert(true)
                        .refresh(Refresh.True));
                esClient.update(request, Object.class);
                log.info("题单 ES 文档已更新: id={}", entityId);
            }
            default -> log.warn("未知实体类型: {}", entityType);
        }
    }

    /**
     * 处理 delete：从 ES 删除文档
     */
    private void handleDelete(String entityType, String entityId) throws IOException {
        switch (entityType) {
            case "problem" -> {
                DeleteRequest request = DeleteRequest.of(d -> d
                        .index(EsIndexConfig.PROBLEM_INDEX)
                        .id(entityId)
                        .refresh(Refresh.True));
                esClient.delete(request);
                log.info("题目 ES 文档已删除: id={}", entityId);
            }
            case "problem_list" -> {
                DeleteRequest request = DeleteRequest.of(d -> d
                        .index(EsIndexConfig.PROBLEM_LIST_INDEX)
                        .id(entityId)
                        .refresh(Refresh.True));
                esClient.delete(request);
                log.info("题单 ES 文档已删除: id={}", entityId);
            }
            default -> log.warn("未知实体类型: {}", entityType);
        }
    }

    // ======================== 文档构建 ========================

    /**
     * 构建 Problem ES 文档
     */
    private Map<String, Object> buildProblemDoc(Problem problem) {
        Map<String, Object> doc = new LinkedHashMap<>();
        doc.put("id", problem.getId());
        doc.put("title", problem.getTitle());
        doc.put("description", problem.getDescription());
        doc.put("inputDesc", problem.getInputDesc());
        doc.put("outputDesc", problem.getOutputDesc());
        doc.put("difficulty", problem.getDifficulty());
        doc.put("passCount", problem.getPassCount());
        doc.put("submitCount", problem.getSubmitCount());

        // 计算通过率
        double passRate = 0.0;
        if (problem.getSubmitCount() != null && problem.getSubmitCount() > 0) {
            passRate = (double) problem.getPassCount() / problem.getSubmitCount();
        }
        doc.put("passRate", Math.round(passRate * 100.0) / 100.0);

        doc.put("isPublic", problem.getIsPublic());
        doc.put("isDeleted", problem.getIsDeleted());

        // 标签列表
        List<String> tagIds = problemMapper.selectTagIdsByProblemId(problem.getId());
        doc.put("tags", tagIds != null ? tagIds : List.of());

        // title_suggest: Completion Suggester 输入
        doc.put("title_suggest", Map.of("input", List.of(problem.getTitle())));

        // 时间字段
        if (problem.getCreateTime() != null) {
            doc.put("createTime", problem.getCreateTime().atZone(ZoneOffset.UTC).format(DateTimeFormatter.ISO_INSTANT));
        }

        return doc;
    }

    /**
     * 构建 ProblemList ES 文档
     */
    private Map<String, Object> buildProblemListDoc(ProblemList problemList) {
        Map<String, Object> doc = new LinkedHashMap<>();
        doc.put("id", problemList.getId());
        doc.put("name", problemList.getName());
        doc.put("description", problemList.getDescription());
        doc.put("type", problemList.getType());
        doc.put("completeCount", problemList.getCompleteCount());
        doc.put("problemCount", problemList.getProblemCount() != null ? problemList.getProblemCount() : 0);
        doc.put("isDeleted", problemList.getIsDeleted());

        if (problemList.getCreateTime() != null) {
            doc.put("createTime", problemList.getCreateTime().atZone(ZoneOffset.UTC).format(DateTimeFormatter.ISO_INSTANT));
        }

        return doc;
    }
}

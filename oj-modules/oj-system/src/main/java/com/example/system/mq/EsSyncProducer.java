package com.example.system.mq;

import com.example.common.core.constant.MqExchange;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * ES 同步消息生产者
 * 在 MySQL CRUD 成功后异步发送 MQ 消息，触发 ES 索引同步
 */
@Component
public class EsSyncProducer {

    private static final Logger log = LoggerFactory.getLogger(EsSyncProducer.class);

    @Autowired
    private RabbitTemplate rabbitTemplate;

    // ======================== Problem ========================

    /** 题目创建 → ES 同步 */
    public void sendProblemCreate(String problemId) {
        Map<String, Object> message = buildMessage("create", "problem", problemId);
        sendAfterCommit(MqExchange.TOPIC_EXCHANGE, MqExchange.ROUTING_ES_SYNC_PROBLEM_CREATE, message);
    }

    /** 题目更新 → ES 同步 */
    public void sendProblemUpdate(String problemId) {
        Map<String, Object> message = buildMessage("update", "problem", problemId);
        sendAfterCommit(MqExchange.TOPIC_EXCHANGE, MqExchange.ROUTING_ES_SYNC_PROBLEM_UPDATE, message);
    }

    /** 题目删除 → ES 同步 */
    public void sendProblemDelete(String problemId) {
        Map<String, Object> message = buildMessage("delete", "problem", problemId);
        sendAfterCommit(MqExchange.TOPIC_EXCHANGE, MqExchange.ROUTING_ES_SYNC_PROBLEM_DELETE, message);
    }

    // ======================== ProblemList ========================

    /** 题单创建 → ES 同步 */
    public void sendProblemListCreate(String listId) {
        Map<String, Object> message = buildMessage("create", "problem_list", listId);
        sendAfterCommit(MqExchange.TOPIC_EXCHANGE, MqExchange.ROUTING_ES_SYNC_PROBLEM_LIST_CREATE, message);
    }

    /** 题单更新 → ES 同步 */
    public void sendProblemListUpdate(String listId) {
        Map<String, Object> message = buildMessage("update", "problem_list", listId);
        sendAfterCommit(MqExchange.TOPIC_EXCHANGE, MqExchange.ROUTING_ES_SYNC_PROBLEM_LIST_UPDATE, message);
    }

    /** 题单删除 → ES 同步 */
    public void sendProblemListDelete(String listId) {
        Map<String, Object> message = buildMessage("delete", "problem_list", listId);
        sendAfterCommit(MqExchange.TOPIC_EXCHANGE, MqExchange.ROUTING_ES_SYNC_PROBLEM_LIST_DELETE, message);
    }

    // ======================== 内部方法 ========================

    private void sendAfterCommit(String exchange, String routingKey, Map<String, Object> message) {
        Runnable send = () -> {
            rabbitTemplate.convertAndSend(exchange, routingKey, message);
            log.info("ES 同步消息已发送, routingKey={}, entityId={}", routingKey, message.get("entityId"));
        };
        if (org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
            org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                    new org.springframework.transaction.support.TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            send.run();
                        }
                    });
        } else {
            send.run();
        }
    }

    private Map<String, Object> buildMessage(String operation, String entityType, String entityId) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("operation", operation);       // create / update / delete
        message.put("entityType", entityType);     // problem / problem_list
        message.put("entityId", entityId);
        message.put("timestamp", Instant.now().toEpochMilli());
        return message;
    }
}

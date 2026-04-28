package com.example.common.core.constant;

/**
 * RabbitMQ 交换机、队列、路由键常量
 */
public final class MqExchange {

    private MqExchange() {
        // 工具类禁止实例化
    }

    // ========== Exchange ==========

    /** 主 Topic 交换机 */
    public static final String TOPIC_EXCHANGE = "oj.exchange";

    /** 死信交换机 */
    public static final String DLX_EXCHANGE = "oj.dlx.exchange";

    // ========== Queue ==========

    /** 判题队列 */
    public static final String JUDGE_QUEUE = "judge.queue";

    /** 判题死信队列 */
    public static final String JUDGE_DLX_QUEUE = "judge.dlx.queue";

    /** ES 同步队列 */
    public static final String ES_SYNC_QUEUE = "es.sync.queue";

    /** ES 同步死信队列 */
    public static final String ES_SYNC_DLX_QUEUE = "es.sync.dlx.queue";

    /** WebSocket 通知队列 */
    public static final String WS_NOTIFY_QUEUE = "ws.notify.queue";

    // ========== Routing Key ==========

    /** 判题提交 */
    public static final String ROUTING_JUDGE_SUBMIT = "judge.submit";

    /** 判题结果通知 */
    public static final String ROUTING_JUDGE_RESULT_NOTIFY = "judge.result.notify";

    /** ES 同步 - 题目创建 */
    public static final String ROUTING_ES_SYNC_PROBLEM_CREATE = "es.sync.problem.create";

    /** ES 同步 - 题目更新 */
    public static final String ROUTING_ES_SYNC_PROBLEM_UPDATE = "es.sync.problem.update";

    /** ES 同步 - 题目删除 */
    public static final String ROUTING_ES_SYNC_PROBLEM_DELETE = "es.sync.problem.delete";

    /** ES 同步 - 题单创建 */
    public static final String ROUTING_ES_SYNC_PROBLEM_LIST_CREATE = "es.sync.problem-list.create";

    /** ES 同步 - 题单更新 */
    public static final String ROUTING_ES_SYNC_PROBLEM_LIST_UPDATE = "es.sync.problem-list.update";

    /** ES 同步 - 题单删除 */
    public static final String ROUTING_ES_SYNC_PROBLEM_LIST_DELETE = "es.sync.problem-list.delete";
}

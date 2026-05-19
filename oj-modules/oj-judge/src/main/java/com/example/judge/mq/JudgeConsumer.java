package com.example.judge.mq;

import com.example.common.core.constant.MqExchange;
import com.example.judge.service.JudgeService;
import com.example.judge.ws.JudgeWebSocketHandler;
import com.rabbitmq.client.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 判题 MQ 消费者
 * <p>
 * 监听 judge.queue，接收判题提交消息并调用 JudgeService 执行判题。
 * 失败重试最多 3 次，超过后进入死信队列 judge.dlx。
 */
@Component
public class JudgeConsumer {

    private static final Logger log = LoggerFactory.getLogger(JudgeConsumer.class);

    private static final int MAX_RETRY_COUNT = 3;
    private static final String RETRY_COUNT_HEADER = "x-retry-count";

    @Autowired
    private JudgeService judgeService;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired(required = false)
    private JudgeWebSocketHandler judgeWebSocketHandler;

    /**
     * 监听判题队列
     */
    @RabbitListener(queues = MqExchange.JUDGE_QUEUE)
    public void onMessage(Map<String, Object> msg, Message message, Channel channel) {
        String submissionId = (String) msg.get("submissionId");
        String problemId = (String) msg.get("problemId");
        String language = (String) msg.get("language");
        String code = (String) msg.get("code");
        String userId = (String) msg.get("userId");

        log.info("收到判题消息, submissionId={}, problemId={}, language={}",
                submissionId, problemId, language);

        try {
            // 执行判题
            Map<String, Object> result = judgeService.judge(
                    submissionId, problemId, language, code, userId);

            log.info("判题完成, submissionId={}, status={}",
                    submissionId, result.get("status"));

            // 先完成 WS 推送 / MQ 通知等后续操作，成功后再 ACK
            // 若 onJudgeComplete 中任一子步骤抛出异常，消息可重试
            onJudgeComplete(submissionId, problemId, language, userId, result);

            // 手动 ACK（onJudgeComplete 成功后确认消息）
            channel.basicAck(message.getMessageProperties().getDeliveryTag(), false);

        } catch (Exception e) {
            log.error("判题异常, submissionId={}", submissionId, e);

            // 获取重试次数（从 header 读取）
            Integer retryCount = message.getMessageProperties() != null
                    ? (Integer) message.getMessageProperties().getHeader(RETRY_COUNT_HEADER)
                    : null;
            int currentRetry = retryCount != null ? retryCount : 0;

            int nextRetry = currentRetry + 1;
            if (nextRetry <= MAX_RETRY_COUNT) {
                // 重试：重新发送消息到队列并设置递增的 x-retry-count header
                try {
                    rabbitTemplate.convertAndSend(MqExchange.TOPIC_EXCHANGE,
                            MqExchange.ROUTING_JUDGE_SUBMIT, msg,
                            newMsg -> {
                                newMsg.getMessageProperties().setHeader(RETRY_COUNT_HEADER, nextRetry);
                                return newMsg;
                            });
                    // ACK 原消息（不再 requeue，新消息已入队）
                    channel.basicAck(message.getMessageProperties().getDeliveryTag(), false);
                    log.warn("判题重试 {}/{}, submissionId={}", nextRetry, MAX_RETRY_COUNT, submissionId);
                } catch (IOException ioEx) {
                    log.error("重试发布失败, submissionId={}", submissionId, ioEx);
                    // 发布失败则 NACK requeue 兜底
                    try {
                        channel.basicNack(message.getMessageProperties().getDeliveryTag(), false, true);
                    } catch (IOException ignored) {}
                }
            } else {
                // 超过最大重试次数，进入死信队列（NACK 不重新入队）
                try {
                    channel.basicNack(message.getMessageProperties().getDeliveryTag(), false, false);
                    log.error("判题超过最大重试次数, submissionId={}, 进入死信队列", submissionId);
                } catch (IOException ioEx) {
                    log.error("NACK 死信失败, submissionId={}", submissionId, ioEx);
                }
            }
        }
    }

    /**
     * 判题完成后的钩子方法（由 T007-02 / T008-04 扩充）
     *
     * @param submissionId 提交 ID
     * @param problemId    题目 ID
     * @param language     编程语言
     * @param userId       用户 ID
     * @param result       判题结果
     */
    protected void onJudgeComplete(String submissionId, String problemId,
                                    String language, String userId, Map<String, Object> result) {
        // T008-04: WebSocket 推送判题结果
        if (judgeWebSocketHandler != null) {
            try {
                judgeWebSocketHandler.sendJudgeResult(submissionId, result);
                log.debug("WebSocket 推送成功, submissionId={}", submissionId);
            } catch (Exception e) {
                log.error("WebSocket 推送异常, submissionId={}", submissionId, e);
            }
        }

        // T008-04: 发送 MQ 结果通知
        try {
            Map<String, Object> notifyMsg = new LinkedHashMap<>(result);
            notifyMsg.put("userId", userId);
            rabbitTemplate.convertAndSend(MqExchange.TOPIC_EXCHANGE,
                    MqExchange.ROUTING_JUDGE_RESULT_NOTIFY, notifyMsg);
        } catch (Exception e) {
            log.error("MQ 结果通知发送失败, submissionId={}", submissionId, e);
        }
    }

}

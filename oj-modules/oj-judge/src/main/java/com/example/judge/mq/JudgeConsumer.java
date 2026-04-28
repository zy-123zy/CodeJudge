package com.example.judge.mq;

import com.example.common.core.constant.MqExchange;
import com.example.common.core.constant.RedisKey;
import com.example.common.core.utils.WeekMonthUtils;
import com.example.judge.mapper.SubmissionMapper;
import com.example.judge.service.JudgeService;
import com.example.judge.ws.JudgeWebSocketHandler;
import com.rabbitmq.client.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;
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

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private SubmissionMapper submissionMapper;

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

            // 先完成榜单/WS推送/MQ通知等后续操作，成功后再 ACK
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
    @SuppressWarnings("unchecked")
    protected void onJudgeComplete(String submissionId, String problemId,
                                    String language, String userId, Map<String, Object> result) {
        String status = (String) result.get("status");

        // T007-02: AC 触发排行榜更新
        if ("accepted".equals(status)) {
            // 检查是否首次通过（排除当前提交）
            int existingAcCount = submissionMapper.countAcceptedExcludingSelf(
                    userId, problemId, submissionId);

            if (existingAcCount == 0) {
                // 首次 AC：更新排行榜
                updateLeaderboardOnFirstAc(userId, problemId, result);
            }
        }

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
            rabbitTemplate.convertAndSend(MqExchange.TOPIC_EXCHANGE,
                    MqExchange.ROUTING_JUDGE_RESULT_NOTIFY, result);
        } catch (Exception e) {
            log.error("MQ 结果通知发送失败, submissionId={}", submissionId, e);
        }
    }

    /**
     * 首次 AC 时更新 Redis 排行榜（T007-02）
     */
    private void updateLeaderboardOnFirstAc(String userId, String problemId,
                                             Map<String, Object> result) {
        try {
            // 全站榜 ZINCRBY leaderboard:all 1 userId
            redisTemplate.opsForZSet().incrementScore(RedisKey.LEADERBOARD_ALL, userId, 1);
            log.info("排行榜更新: 全站榜 +1, userId={}, problemId={}", userId, problemId);

            // 周榜 ZINCRBY leaderboard:week:{weekId} 1 userId
            int weekId = WeekMonthUtils.computeWeekId();
            String weekKey = RedisKey.LEADERBOARD_WEEK + weekId;
            redisTemplate.opsForZSet().incrementScore(weekKey, userId, 1);
            log.info("排行榜更新: 周榜 +1, userId={}, weekId={}", userId, weekId);

            // 月榜 ZINCRBY leaderboard:month:{monthId} 1 userId
            int monthId = WeekMonthUtils.computeMonthId();
            String monthKey = RedisKey.LEADERBOARD_MONTH + monthId;
            redisTemplate.opsForZSet().incrementScore(monthKey, userId, 1);
            log.info("排行榜更新: 月榜 +1, userId={}, monthId={}", userId, monthId);

            // 题单榜：若题目属于题单，ZINCRBY leaderboard:problem-list:{listId} 1 userId
            Object listIdsObj = result.get("problemListIds");
            if (listIdsObj instanceof List) {
                List<String> problemListIds = (List<String>) listIdsObj;
                for (String listId : problemListIds) {
                    String listKey = RedisKey.LEADERBOARD_PROBLEM_LIST + listId;
                    redisTemplate.opsForZSet().incrementScore(listKey, userId, 1);
                    log.info("排行榜更新: 题单榜 +1, userId={}, listId={}", userId, listId);
                }
            }
        } catch (Exception e) {
            log.error("排行榜更新失败, userId={}, problemId={}", userId, problemId, e);
        }
    }

}

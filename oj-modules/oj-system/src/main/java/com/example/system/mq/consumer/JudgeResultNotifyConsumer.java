package com.example.system.mq.consumer;

import com.example.common.core.constant.MqExchange;
import com.example.common.core.constant.RedisKey;
import com.example.common.core.utils.WeekMonthUtils;
import com.example.system.entity.Submission;
import com.example.system.mapper.SubmissionMapper;
import com.example.system.service.ProblemListService;
import com.example.system.service.ProblemService;
import com.rabbitmq.client.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Consumes judge.result.notify and closes the stats/leaderboard/ES update chain.
 */
@Component
public class JudgeResultNotifyConsumer {

    private static final Logger log = LoggerFactory.getLogger(JudgeResultNotifyConsumer.class);

    @Autowired
    private ProblemService problemService;

    @Autowired
    private ProblemListService problemListService;

    @Autowired
    private SubmissionMapper submissionMapper;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @RabbitListener(queues = MqExchange.WS_NOTIFY_QUEUE, ackMode = "MANUAL")
    public void onMessage(Map<String, Object> msg, Channel channel,
                          @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        String submissionId = (String) msg.get("submissionId");
        String status = (String) msg.get("status");
        if (submissionId == null || status == null) {
            log.warn("judge result notify missing submissionId/status, msg={}", msg);
            ack(channel, deliveryTag);
            return;
        }

        String problemId = (String) msg.get("problemId");
        String userId = (String) msg.get("userId");
        if (problemId == null || userId == null) {
            Submission submission = submissionMapper.selectById(submissionId);
            if (submission == null) {
                log.warn("judge result notify submission not found, submissionId={}", submissionId);
                ack(channel, deliveryTag);
                return;
            }
            if (problemId == null) {
                problemId = submission.getProblemId();
            }
            if (userId == null) {
                userId = submission.getUserId();
            }
        }
        if (problemId == null || userId == null) {
            log.warn("judge result notify cannot resolve problem/user, submissionId={}", submissionId);
            ack(channel, deliveryTag);
            return;
        }

        try {
            problemService.incrementSubmitCount(problemId, userId);
            if ("accepted".equals(status)) {
                boolean firstAc = problemService.incrementPassCount(problemId, userId, submissionId);
                // 每次 AC 都检查题单完成状态；Redis 标记保证每个用户每题单只计一次
                problemListService.incrementCompleteIfAllSolved(
                        userId, extractProblemListIds(msg.get("problemListIds")));
                if (firstAc) {
                    updateLeaderboardOnFirstAc(userId, problemId, msg);
                }
            }

            try {
                redisTemplate.delete(RedisKey.userStatsKey(userId));
            } catch (Exception e) {
                log.warn("user stats cache evict failed, userId={}", userId, e);
            }

            ack(channel, deliveryTag);
        } catch (Exception e) {
            log.error("judge result stats update failed, submissionId={}", submissionId, e);
            nack(channel, deliveryTag);
        }
    }

    private void updateLeaderboardOnFirstAc(String userId, String problemId, Map<String, Object> msg) {
        redisTemplate.opsForZSet().incrementScore(RedisKey.LEADERBOARD_ALL, userId, 1);
        int weekId = WeekMonthUtils.computeWeekId();
        redisTemplate.opsForZSet().incrementScore(RedisKey.LEADERBOARD_WEEK + weekId, userId, 1);
        int monthId = WeekMonthUtils.computeMonthId();
        redisTemplate.opsForZSet().incrementScore(RedisKey.LEADERBOARD_MONTH + monthId, userId, 1);

        Object listIdsObj = msg.get("problemListIds");
        if (listIdsObj instanceof List) {
            for (Object listId : (List<?>) listIdsObj) {
                if (listId != null) {
                    redisTemplate.opsForZSet().incrementScore(
                            RedisKey.LEADERBOARD_PROBLEM_LIST + listId, userId, 1);
                }
            }
        }
        log.info("leaderboard updated on first AC, userId={}, problemId={}", userId, problemId);
    }

    private List<String> extractProblemListIds(Object raw) {
        if (!(raw instanceof List)) {
            return Collections.emptyList();
        }
        return ((List<?>) raw).stream()
                .filter(Objects::nonNull)
                .map(String::valueOf)
                .collect(Collectors.toList());
    }

    private void ack(Channel channel, long deliveryTag) {
        try {
            channel.basicAck(deliveryTag, false);
        } catch (IOException e) {
            log.warn("ack failed, deliveryTag={}", deliveryTag, e);
        }
    }

    private void nack(Channel channel, long deliveryTag) {
        try {
            channel.basicNack(deliveryTag, false, true);
        } catch (IOException e) {
            log.warn("nack failed, deliveryTag={}", deliveryTag, e);
        }
    }
}

package com.example.judge.mq;

import com.example.common.core.constant.MqExchange;
import com.example.judge.entity.Submission;
import com.example.judge.mapper.JudgeSubmissionMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 判题死信队列消费者
 * <p>
 * 当判题消息重试超过上限后进入 judge.dlx 死信队列，由本消费者兜底处理：
 * 将对应 submission 标记为 system_error，并通过 WebSocket 通知前端判题失败。
 * 避免 submission 永久停留在 running 状态。
 */
@Component
public class JudgeDlxConsumer {

    private static final Logger log = LoggerFactory.getLogger(JudgeDlxConsumer.class);

    @Autowired
    private JudgeSubmissionMapper submissionMapper;

    @Autowired(required = false)
    private JudgeConsumer judgeConsumer;

    /**
     * 监听判题死信队列，兜底标记 submission 为 system_error
     */
    @RabbitListener(queues = MqExchange.JUDGE_DLX_QUEUE, ackMode = "AUTO")
    public void onDlxMessage(Map<String, Object> msg) {
        String submissionId = (String) msg.get("submissionId");
        String problemId = (String) msg.get("problemId");
        String userId = (String) msg.get("userId");

        log.error("判题消息进入死信队列, submissionId={}, problemId={}, userId={}",
                submissionId, problemId, userId);

        if (submissionId == null) {
            log.warn("死信消息缺少 submissionId，跳过处理");
            return;
        }

        // 检查当前状态：已完成的判题不应该被死信覆盖
        Submission submission = submissionMapper.selectById(submissionId);
        if (submission == null) {
            log.warn("死信消息对应 submission 不存在, submissionId={}", submissionId);
            return;
        }
        if (!"running".equals(submission.getStatus())) {
            log.info("死信消息到达时 submission 已结束, submissionId={}, currentStatus={}, 跳过覆盖",
                    submissionId, submission.getStatus());
            return;
        }

        // 兜底：将 submission 标记为 system_error
        String errorInfo = "判题失败：重试次数耗尽，请联系管理员或稍后重试";
        try {
            submissionMapper.updateResult(submissionId, "system_error",
                    0, 0, 0, 0, errorInfo);
            log.info("死信兜底处理完成, submissionId={}, 状态已更新为 system_error", submissionId);

            // 尝试通过 WebSocket 推送失败通知
            if (judgeConsumer != null) {
                try {
                    Map<String, Object> result = new LinkedHashMap<>();
                    result.put("submissionId", submissionId);
                    result.put("userId", userId);
                    result.put("problemId", problemId);
                    result.put("status", "system_error");
                    result.put("errorInfo", errorInfo);
                    result.put("timeUsed", 0);
                    result.put("memoryUsed", 0);
                    result.put("passedCases", 0);
                    result.put("totalCases", 0);
                    judgeConsumer.onJudgeComplete(submissionId, problemId, null, userId, result);
                } catch (Exception e) {
                    log.warn("死信消息 WebSocket 推送失败, submissionId={}", submissionId, e);
                }
            }
        } catch (Exception e) {
            log.error("死信兜底处理异常 - 消息将被拒绝(不重入队), submissionId={}", submissionId, e);
            // 抛出 AmqpRejectAndDontRequeueException 通知 RabbitMQ 拒绝此消息且不要 requeue。
            // JUDGE_DLX_QUEUE 本身没有死信交换机，循环 requeue 会无限重试。
            // 不使用 AmqpRejectAndDontRequeueException 时 Spring AMQP 会默认 auto-ack，
            // 导致消息静默丢失且无法通过监控发现。
            throw new AmqpRejectAndDontRequeueException(
                    "DLX processing failed for submission " + submissionId, e);
        }
    }
}

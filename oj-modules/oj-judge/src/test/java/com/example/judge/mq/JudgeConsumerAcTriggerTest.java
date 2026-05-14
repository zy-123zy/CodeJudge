package com.example.judge.mq;

import com.example.common.core.constant.MqExchange;
import com.example.judge.service.JudgeService;
import com.example.judge.ws.JudgeWebSocketHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class JudgeConsumerAcTriggerTest {

    @Mock
    private JudgeService judgeService;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @Mock
    private JudgeWebSocketHandler judgeWebSocketHandler;

    @InjectMocks
    private JudgeConsumer judgeConsumer;

    @Test
    void testOnJudgeCompleteSendsResultNotifyWithUserId() {
        Map<String, Object> result = new java.util.LinkedHashMap<>(Map.of(
                "status", "accepted",
                "problemId", "PROB_001",
                "problemListIds", List.of("LIST_001"),
                "submissionId", "SUB_001"
        ));

        judgeConsumer.onJudgeComplete("SUB_001", "PROB_001", "java", "USER_001", result);

        verify(judgeWebSocketHandler).sendJudgeResult(eq("SUB_001"), anyMap());
        verify(rabbitTemplate).convertAndSend(eq(MqExchange.TOPIC_EXCHANGE),
                eq(MqExchange.ROUTING_JUDGE_RESULT_NOTIFY),
                (Object) argThat(msg -> "USER_001".equals(((Map<?, ?>) msg).get("userId"))));
    }

    @Test
    void testOnJudgeCompleteStillSendsNotifyForNonAc() {
        Map<String, Object> result = new java.util.LinkedHashMap<>(Map.of(
                "status", "wa",
                "problemId", "PROB_001",
                "submissionId", "SUB_002"
        ));

        judgeConsumer.onJudgeComplete("SUB_002", "PROB_001", "cpp", "USER_001", result);

        verify(rabbitTemplate).convertAndSend(eq(MqExchange.TOPIC_EXCHANGE),
                eq(MqExchange.ROUTING_JUDGE_RESULT_NOTIFY),
                (Object) argThat(msg -> "USER_001".equals(((Map<?, ?>) msg).get("userId"))));
    }
}

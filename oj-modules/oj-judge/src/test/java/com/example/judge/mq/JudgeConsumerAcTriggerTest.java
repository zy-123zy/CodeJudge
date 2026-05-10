package com.example.judge.mq;

import com.example.judge.mapper.SubmissionMapper;
import com.example.judge.service.JudgeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JudgeConsumerAcTriggerTest {

    @Mock
    private JudgeService judgeService;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ZSetOperations<String, Object> zSetOperations;

    @Mock
    private SubmissionMapper submissionMapper;

    @InjectMocks
    private JudgeConsumer judgeConsumer;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForZSet()).thenReturn(zSetOperations);
    }

    @Test
    void testFirstAcUpdatesAllLeaderboards() {
        // 首次 AC
        when(submissionMapper.countAcceptedExcludingSelf("USER_001", "PROB_001", "SUB_001"))
                .thenReturn(0);

        Map<String, Object> result = Map.of(
                "status", "accepted",
                "problemId", "PROB_001",
                "problemListIds", List.of("LIST_001", "LIST_002"),
                "submissionId", "SUB_001",
                "timeUsed", 100,
                "memoryUsed", 1024,
                "passedCases", 5,
                "totalCases", 5
        );

        judgeConsumer.onJudgeComplete("SUB_001", "PROB_001", "java", "USER_001", result);

        // 验证全站榜 ZINCRBY
        verify(zSetOperations).incrementScore(eq("leaderboard:all"), eq("USER_001"), eq(1.0));
        // 验证周榜 ZINCRBY
        verify(zSetOperations).incrementScore(startsWith("leaderboard:week:"), eq("USER_001"), eq(1.0));
        // 验证月榜 ZINCRBY
        verify(zSetOperations).incrementScore(startsWith("leaderboard:month:"), eq("USER_001"), eq(1.0));
        // 验证题单榜 ZINCRBY
        verify(zSetOperations).incrementScore(eq("leaderboard:problem-list:LIST_001"), eq("USER_001"), eq(1.0));
        verify(zSetOperations).incrementScore(eq("leaderboard:problem-list:LIST_002"), eq("USER_001"), eq(1.0));
    }

    @Test
    void testNotFirstAcDoesNotUpdateLeaderboard() {
        // 非首次 AC（已有历史 AC 记录）
        when(submissionMapper.countAcceptedExcludingSelf("USER_001", "PROB_001", "SUB_002"))
                .thenReturn(1);

        Map<String, Object> result = Map.of(
                "status", "accepted",
                "problemListIds", List.of("LIST_001")
        );

        judgeConsumer.onJudgeComplete("SUB_002", "PROB_001", "java", "USER_001", result);

        // 验证不更新任何排行榜
        verify(zSetOperations, never()).incrementScore(anyString(), anyString(), anyDouble());
    }

    @Test
    void testNonAcDoesNotUpdateLeaderboard() {
        Map<String, Object> result = Map.of("status", "wa");

        judgeConsumer.onJudgeComplete("SUB_003", "PROB_001", "cpp", "USER_001", result);

        // 验证不查询 AC 记录
        verify(submissionMapper, never()).countAcceptedExcludingSelf(anyString(), anyString(), anyString());
        verify(zSetOperations, never()).incrementScore(anyString(), anyString(), anyDouble());
    }

    @Test
    void testAcWithoutProblemListIds() {
        when(submissionMapper.countAcceptedExcludingSelf("USER_001", "PROB_002", "SUB_004"))
                .thenReturn(0);

        Map<String, Object> result = Map.of(
                "status", "accepted",
                "problemListIds", null
        );

        judgeConsumer.onJudgeComplete("SUB_004", "PROB_002", "python3", "USER_001", result);

        // 验证全站榜更新了但题单榜未更新
        verify(zSetOperations).incrementScore(eq("leaderboard:all"), eq("USER_001"), eq(1.0));
        verify(zSetOperations, never()).incrementScore(startsWith("leaderboard:problem-list:"), anyString(), anyDouble());
    }
}

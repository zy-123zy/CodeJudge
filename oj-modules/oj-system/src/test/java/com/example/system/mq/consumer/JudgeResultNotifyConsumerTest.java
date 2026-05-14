package com.example.system.mq.consumer;

import com.example.system.entity.Submission;
import com.example.system.mapper.SubmissionMapper;
import com.example.system.service.ProblemListService;
import com.example.system.service.ProblemService;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JudgeResultNotifyConsumerTest {

    @Mock
    private ProblemService problemService;

    @Mock
    private ProblemListService problemListService;

    @Mock
    private SubmissionMapper submissionMapper;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ZSetOperations<String, Object> zSetOperations;

    @Mock
    private Channel channel;

    @InjectMocks
    private JudgeResultNotifyConsumer consumer;

    @Test
    void testFirstAcUpdatesStatsLeaderboardAndAck() throws Exception {
        when(redisTemplate.opsForZSet()).thenReturn(zSetOperations);

        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("submissionId", "SUB_001");
        msg.put("problemId", "P001");
        msg.put("userId", "U001");
        msg.put("status", "accepted");
        msg.put("problemListIds", List.of("LIST_001"));

        when(problemService.incrementPassCount("P001", "U001", "SUB_001")).thenReturn(true);

        consumer.onMessage(msg, channel, 1L);

        verify(problemService).incrementSubmitCount("P001", "U001");
        verify(problemService).incrementPassCount("P001", "U001", "SUB_001");
        verify(zSetOperations).incrementScore(eq("leaderboard:all"), eq("U001"), eq(1.0));
        verify(zSetOperations).incrementScore(startsWith("leaderboard:week:"), eq("U001"), eq(1.0));
        verify(zSetOperations).incrementScore(startsWith("leaderboard:month:"), eq("U001"), eq(1.0));
        verify(zSetOperations).incrementScore(eq("leaderboard:problem-list:LIST_001"), eq("U001"), eq(1.0));
        verify(problemListService).incrementCompleteIfAllSolved("U001", List.of("LIST_001"));
        verify(redisTemplate).delete("user:stats:U001");
        verify(channel).basicAck(1L, false);
    }

    @Test
    void testNotFirstAcSkipsLeaderboard() throws Exception {
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("submissionId", "SUB_002");
        msg.put("problemId", "P001");
        msg.put("userId", "U001");
        msg.put("status", "accepted");
        msg.put("problemListIds", List.of("LIST_001"));

        when(problemService.incrementPassCount("P001", "U001", "SUB_002")).thenReturn(false);

        consumer.onMessage(msg, channel, 2L);

        verify(problemService).incrementSubmitCount("P001", "U001");
        verify(zSetOperations, never()).incrementScore(anyString(), anyString(), anyDouble());
        verify(problemListService).incrementCompleteIfAllSolved("U001", List.of("LIST_001"));
        verify(channel).basicAck(2L, false);
    }

    @Test
    void testNonAcceptedSkipsPassCount() throws Exception {
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("submissionId", "SUB_003");
        msg.put("problemId", "P001");
        msg.put("userId", "U001");
        msg.put("status", "wa");

        consumer.onMessage(msg, channel, 3L);

        verify(problemService).incrementSubmitCount("P001", "U001");
        verify(problemService, never()).incrementPassCount(anyString(), anyString(), anyString());
        verify(problemListService, never()).incrementCompleteIfAllSolved(anyString(), anyList());
        verify(channel).basicAck(3L, false);
    }

    @Test
    void testStatsFailureNacks() throws Exception {
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("submissionId", "SUB_004");
        msg.put("problemId", "P001");
        msg.put("userId", "U001");
        msg.put("status", "accepted");

        doThrow(new RuntimeException("db down"))
                .when(problemService).incrementSubmitCount("P001", "U001");

        consumer.onMessage(msg, channel, 4L);

        verify(channel).basicNack(4L, false, true);
        verify(channel, never()).basicAck(anyLong(), anyBoolean());
    }

    @Test
    void testFallsBackToSubmissionRow() throws Exception {
        when(redisTemplate.opsForZSet()).thenReturn(zSetOperations);

        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("submissionId", "SUB_005");
        msg.put("status", "accepted");

        Submission submission = Submission.builder()
                .id("SUB_005")
                .problemId("P001")
                .userId("U001")
                .build();
        when(submissionMapper.selectById("SUB_005")).thenReturn(submission);
        when(problemService.incrementPassCount("P001", "U001", "SUB_005")).thenReturn(true);

        consumer.onMessage(msg, channel, 5L);

        verify(problemService).incrementSubmitCount("P001", "U001");
        verify(problemService).incrementPassCount("P001", "U001", "SUB_005");
        verify(channel).basicAck(5L, false);
    }
}

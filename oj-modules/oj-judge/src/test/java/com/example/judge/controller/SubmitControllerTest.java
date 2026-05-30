package com.example.judge.controller;

import com.example.common.core.result.R;
import com.example.judge.entity.Submission;
import com.example.judge.mapper.JudgeSubmissionMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubmitControllerTest {

    @Mock
    private JudgeSubmissionMapper submissionMapper;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private SubmitController submitController;

    @BeforeEach
    void setUp() {
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void testSubmitSuccess() {
        when(valueOperations.setIfAbsent(eq("rate-limit:submit:USER_001"), eq("1"), any(Duration.class)))
                .thenReturn(true);
        doAnswer(invocation -> {
            Submission submission = invocation.getArgument(0);
            submission.setId("SUB_001");
            return 1;
        }).when(submissionMapper).insert(any(Submission.class));

        Map<String, Object> body = Map.of(
                "problemId", "PROB_001",
                "language", "java",
                "code", "public class Main { public static void main(String[] args) {} }"
        );

        R<Map<String, Object>> result = submitController.submit("USER_001", body);

        assertEquals(200, result.getCode());
        assertNotNull(result.getData());
        assertNotNull(result.getData().get("submissionId"));

        ArgumentCaptor<Submission> subCaptor = ArgumentCaptor.forClass(Submission.class);
        verify(submissionMapper).insert(subCaptor.capture());
        Submission saved = subCaptor.getValue();
        assertEquals("PROB_001", saved.getProblemId());
        assertEquals("USER_001", saved.getUserId());
        assertEquals("java", saved.getLanguage());
        assertEquals("pending", saved.getStatus());

        verify(rabbitTemplate).convertAndSend(eq("oj.exchange"), eq("judge.submit"),
                anyMap(), any(MessagePostProcessor.class));
    }

    @Test
    void testSubmit_Unauthorized() {
        Map<String, Object> body = Map.of("problemId", "P1", "language", "java", "code", "code");

        R<Map<String, Object>> result = submitController.submit(null, body);

        assertEquals(401, result.getCode());
        assertTrue(result.getMessage().contains("登录"));
    }

    @Test
    void testSubmit_EmptyCode() {
        Map<String, Object> body = Map.of("problemId", "P1", "language", "java", "code", "");

        R<Map<String, Object>> result = submitController.submit("USER_001", body);

        assertEquals(400, result.getCode());
        assertTrue(result.getMessage().contains("代码不能为空"));
    }

    @Test
    void testSubmit_NullCode() {
        Map<String, Object> body = Map.of("problemId", "P1", "language", "java");
        // code is null

        R<Map<String, Object>> result = submitController.submit("USER_001", body);

        assertEquals(400, result.getCode());
        assertTrue(result.getMessage().contains("代码不能为空"));
    }

    @Test
    void testSubmit_ExcessiveCodeLength() {
        String hugeCode = "a".repeat(11 * 1024 * 1024); // 11MB
        Map<String, Object> body = Map.of("problemId", "P1", "language", "java", "code", hugeCode);

        R<Map<String, Object>> result = submitController.submit("USER_001", body);

        assertEquals(400, result.getCode());
        assertTrue(result.getMessage().contains("10MB"));
    }

    @Test
    void testSubmit_InvalidLanguage() {
        Map<String, Object> body = Map.of("problemId", "P1", "language", "ruby", "code", "code");

        R<Map<String, Object>> result = submitController.submit("USER_001", body);

        assertEquals(400, result.getCode());
        assertTrue(result.getMessage().contains("不支持"));
    }

    @Test
    void testSubmit_RateLimitExceeded() {
        when(valueOperations.setIfAbsent(eq("rate-limit:submit:USER_001"), eq("1"), any(Duration.class)))
                .thenReturn(false);

        Map<String, Object> body = Map.of("problemId", "P1", "language", "java", "code", "code");

        R<Map<String, Object>> result = submitController.submit("USER_001", body);

        assertEquals(429, result.getCode());
        assertTrue(result.getMessage().contains("频繁"));
        verify(submissionMapper, never()).insert(any());
    }

    @Test
    void testSubmit_MissingProblemId() {
        Map<String, Object> body = Map.of("language", "java", "code", "code");

        R<Map<String, Object>> result = submitController.submit("USER_001", body);

        assertEquals(400, result.getCode());
        assertTrue(result.getMessage().contains("题目"));
    }

    @Test
    void testSubmit_CppLanguage() {
        when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        when(submissionMapper.insert(any(Submission.class))).thenReturn(1);

        Map<String, Object> body = Map.of(
                "problemId", "PROB_002",
                "language", "cpp",
                "code", "#include <iostream>"
        );

        R<Map<String, Object>> result = submitController.submit("USER_001", body);

        assertEquals(200, result.getCode());
        ArgumentCaptor<Submission> subCaptor = ArgumentCaptor.forClass(Submission.class);
        verify(submissionMapper).insert(subCaptor.capture());
        assertEquals("cpp", subCaptor.getValue().getLanguage());
    }

    @Test
    void testSubmit_Python3Language() {
        when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        when(submissionMapper.insert(any(Submission.class))).thenReturn(1);

        Map<String, Object> body = Map.of(
                "problemId", "PROB_003",
                "language", "python3",
                "code", "print('hello')"
        );

        R<Map<String, Object>> result = submitController.submit("USER_001", body);

        assertEquals(200, result.getCode());
        ArgumentCaptor<Submission> subCaptor = ArgumentCaptor.forClass(Submission.class);
        verify(submissionMapper).insert(subCaptor.capture());
        assertEquals("python3", subCaptor.getValue().getLanguage());
    }
}

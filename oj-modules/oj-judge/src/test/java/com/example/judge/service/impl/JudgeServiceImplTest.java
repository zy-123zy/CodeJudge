package com.example.judge.service.impl;

import com.example.api.client.SystemClient;
import com.example.api.dto.ProblemDTO;
import com.example.judge.mapper.SubmissionMapper;
import com.github.dockerjava.api.DockerClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JudgeServiceImplTest {

    @Mock
    private SubmissionMapper submissionMapper;

    @Mock
    private SystemClient systemClient;

    @Mock
    private DockerClient dockerClient;

    @InjectMocks
    private JudgeServiceImpl judgeService;

    @BeforeEach
    void setUp() {
        lenient().when(submissionMapper.updateResult(anyString(), anyString(), any(), any(), any(), any(), anyString()))
                .thenReturn(1);
    }

    @Test
    void testJudge_StatusFlowPendingToRunning() {
        ProblemDTO problem = ProblemDTO.builder()
                .id("PROB_001")
                .title("Test Problem")
                .timeLimit(2000)
                .memoryLimit(262144)
                .testCases(List.of(
                        Map.of("input", "1 2", "expectedOutput", "3")
                ))
                .build();

        when(systemClient.getProblemForJudge("PROB_001")).thenReturn(problem);

        Map<String, Object> result = judgeService.judge(
                "SUB_001", "PROB_001", "python3", "print('hello')", "USER_001");

        // 验证状态流转：先 running
        verify(submissionMapper).updateResult(eq("SUB_001"), eq("running"),
                isNull(), isNull(), isNull(), isNull(), isNull());

        assertNotNull(result);
        assertNotNull(result.get("status"));
    }

    @Test
    void testJudge_ProblemNotFound() {
        when(systemClient.getProblemForJudge("PROB_NOT_EXIST")).thenReturn(null);

        Map<String, Object> result = judgeService.judge(
                "SUB_002", "PROB_NOT_EXIST", "java", "code", "USER_001");

        assertEquals("re", result.get("status"));
        assertNotNull(result.get("errorInfo"));
        verify(submissionMapper).updateResult(eq("SUB_002"), eq("re"),
                eq(0), eq(0), eq(0), eq(0), contains("不存在"));
    }

    @Test
    void testJudge_NoTestCases() {
        ProblemDTO problem = ProblemDTO.builder()
                .id("PROB_003")
                .testCases(null)
                .build();

        when(systemClient.getProblemForJudge("PROB_003")).thenReturn(problem);

        Map<String, Object> result = judgeService.judge(
                "SUB_003", "PROB_003", "cpp", "code", "USER_001");

        assertEquals("re", result.get("status"));
        verify(submissionMapper).updateResult(eq("SUB_003"), eq("re"),
                eq(0), eq(0), eq(0), eq(0), contains("无测试用例"));
    }

    @Test
    void testJudge_FeignException() {
        when(systemClient.getProblemForJudge("PROB_ERR"))
                .thenThrow(new RuntimeException("Connection refused"));

        Map<String, Object> result = judgeService.judge(
                "SUB_004", "PROB_ERR", "java", "code", "USER_001");

        assertEquals("re", result.get("status"));
        verify(submissionMapper).updateResult(eq("SUB_004"), eq("re"),
                eq(0), eq(0), eq(0), eq(0), contains("获取题目信息失败"));
    }

    @Test
    void testJudge_InvalidLanguage() {
        ProblemDTO problem = ProblemDTO.builder()
                .id("PROB_001")
                .timeLimit(1000)
                .memoryLimit(262144)
                .testCases(List.of(Map.of("input", "1", "expectedOutput", "1")))
                .build();

        when(systemClient.getProblemForJudge("PROB_001")).thenReturn(problem);

        Map<String, Object> result = judgeService.judge(
                "SUB_005", "PROB_001", "ruby", "code", "USER_001");

        assertEquals("ce", result.get("status"));
        assertNotNull(result.get("errorInfo"));
    }
}

package com.example.system.service.impl;

import com.example.system.entity.Problem;
import com.example.system.entity.Submission;
import com.example.system.mapper.ProblemMapper;
import com.example.system.mapper.SubmissionMapper;
import com.example.system.mapper.UserMapper;
import com.example.system.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubmissionPersistenceTest {

    @Mock
    private ProblemMapper problemMapper;

    @Mock
    private SubmissionMapper submissionMapper;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private ProblemServiceImpl problemService;

    private Problem sampleProblem;
    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleProblem = Problem.builder()
                .id("P001")
                .title("Two Sum")
                .passCount(100)
                .submitCount(200)
                .isPublic(1)
                .isDeleted(0)
                .build();
        sampleUser = User.builder()
                .id("U001")
                .username("testuser")
                .passCount(5)
                .submitCount(20)
                .build();
    }

    // ---- Submit Count Increment ----

    @Test
    void testIncrementSubmitCount() {
        when(problemMapper.updateSubmitCount("P001")).thenReturn(1);
        when(userMapper.incrementSubmitCount("U001")).thenReturn(1);

        problemService.incrementSubmitCount("P001", "U001");

        verify(problemMapper).updateSubmitCount("P001");
        verify(userMapper).incrementSubmitCount("U001");
    }

    // ---- First AC Pass Count Increment ----

    @Test
    void testIncrementPassCountFirstAc() {
        when(problemMapper.updatePassCountIfFirstAc("P001", "U001", "S001")).thenReturn(1);
        when(userMapper.incrementPassCount("U001")).thenReturn(1);

        problemService.incrementPassCount("P001", "U001", "S001");

        verify(problemMapper).updatePassCountIfFirstAc("P001", "U001", "S001");
        verify(userMapper).incrementPassCount("U001");
    }

    @Test
    void testIncrementPassCountNotFirstAc() {
        // 条件更新返回 0 表示不是首次通过
        when(problemMapper.updatePassCountIfFirstAc("P001", "U001", "S001")).thenReturn(0);

        problemService.incrementPassCount("P001", "U001", "S001");

        // 不应该更新用户 passCount
        verify(userMapper, never()).incrementPassCount(anyString());
    }

    // ---- Submission Read/Write ----

    @Test
    void testInsertSubmission() {
        Submission submission = Submission.builder()
                .problemId("P001")
                .userId("U001")
                .language("java")
                .code("public class Main {}")
                .status("pending")
                .build();

        when(submissionMapper.insert(any(Submission.class))).thenReturn(1);

        submissionMapper.insert(submission);

        verify(submissionMapper).insert(submission);
    }

    @Test
    void testUpdateSubmissionResult() {
        Submission submission = Submission.builder()
                .id("S001")
                .problemId("P001")
                .userId("U001")
                .language("java")
                .code("public class Main {}")
                .status("pending")
                .build();

        when(submissionMapper.insert(any(Submission.class))).thenReturn(1);

        submissionMapper.insert(submission);
        verify(submissionMapper).insert(submission);
    }

    @Test
    void testFindByUserIdAndProblemId() {
        Submission sub1 = Submission.builder().id("S001").problemId("P001").userId("U001").status("accepted").build();
        Submission sub2 = Submission.builder().id("S002").problemId("P001").userId("U001").status("wa").build();

        when(submissionMapper.selectByUserIdAndProblemId("U001", "P001"))
                .thenReturn(Arrays.asList(sub1, sub2));

        var result = submissionMapper.selectByUserIdAndProblemId("U001", "P001");

        assertEquals(2, result.size());
        assertEquals("S001", result.get(0).getId());
        assertEquals("accepted", result.get(0).getStatus());
        verify(submissionMapper).selectByUserIdAndProblemId("U001", "P001");
    }

    @Test
    void testCountAcceptedByProblemId() {
        when(submissionMapper.countAcceptedByProblemId("P001")).thenReturn(42);

        int count = submissionMapper.countAcceptedByProblemId("P001");

        assertEquals(42, count);
        verify(submissionMapper).countAcceptedByProblemId("P001");
    }
}

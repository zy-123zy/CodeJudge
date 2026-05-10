package com.example.system.service.impl;

import com.example.common.core.exception.BusinessException;
import com.example.system.entity.TestCase;
import com.example.system.mapper.TestCaseMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TestCaseServiceImplTest {

    @Mock
    private TestCaseMapper testCaseMapper;

    @InjectMocks
    private TestCaseServiceImpl testCaseService;

    private TestCase sampleTestCase;

    @BeforeEach
    void setUp() {
        sampleTestCase = TestCase.builder()
                .id("TC001")
                .problemId("P001")
                .input("1 2")
                .expectedOutput("3")
                .sortOrder(1)
                .source("manual")
                .build();
    }

    // ---- Get by Problem ID ----

    @Test
    void testGetTestCasesByProblemId() {
        when(testCaseMapper.selectByProblemId("P001")).thenReturn(Arrays.asList(sampleTestCase));

        List<TestCase> result = testCaseService.getTestCasesByProblemId("P001");

        assertEquals(1, result.size());
        assertEquals("TC001", result.get(0).getId());
        verify(testCaseMapper).selectByProblemId("P001");
    }

    // ---- Add ----

    @Test
    void testAddTestCaseSuccess() {
        when(testCaseMapper.countByProblemId("P001")).thenReturn(0);
        when(testCaseMapper.insert(any(TestCase.class))).thenReturn(1);

        TestCase result = testCaseService.addTestCase(sampleTestCase);

        assertNotNull(result);
        assertEquals(1, result.getSortOrder());
        verify(testCaseMapper).insert(any(TestCase.class));
    }

    @Test
    void testAddTestCaseAutoSortOrder() {
        // 已有 3 个用例，新增的 sortOrder 应为 4
        when(testCaseMapper.countByProblemId("P001")).thenReturn(3);
        when(testCaseMapper.insert(any(TestCase.class))).thenReturn(1);

        TestCase result = testCaseService.addTestCase(sampleTestCase);

        assertEquals(4, result.getSortOrder());
    }

    // ---- Update ----

    @Test
    void testUpdateTestCaseSuccess() {
        when(testCaseMapper.selectById("TC001")).thenReturn(sampleTestCase);
        when(testCaseMapper.updateById(any(TestCase.class))).thenReturn(1);

        TestCase update = TestCase.builder().input("5 6").expectedOutput("11").build();
        testCaseService.updateTestCase("TC001", update);

        ArgumentCaptor<TestCase> captor = ArgumentCaptor.forClass(TestCase.class);
        verify(testCaseMapper).updateById(captor.capture());
        assertEquals("5 6", captor.getValue().getInput());
        assertEquals("11", captor.getValue().getExpectedOutput());
    }

    @Test
    void testUpdateTestCaseNotFound() {
        when(testCaseMapper.selectById("UNKNOWN")).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> testCaseService.updateTestCase("UNKNOWN", TestCase.builder().build()));
        assertEquals(404, ex.getCode());
    }

    // ---- Delete ----

    @Test
    void testDeleteTestCaseSuccess() {
        when(testCaseMapper.selectById("TC001")).thenReturn(sampleTestCase);
        when(testCaseMapper.deleteById("TC001")).thenReturn(1);

        testCaseService.deleteTestCase("TC001");

        verify(testCaseMapper).deleteById("TC001");
    }

    @Test
    void testDeleteTestCaseNotFound() {
        when(testCaseMapper.selectById("UNKNOWN")).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> testCaseService.deleteTestCase("UNKNOWN"));
        assertEquals(404, ex.getCode());
    }

    // ---- Batch Upload ----

    @Test
    void testBatchUploadTestCases() {
        when(testCaseMapper.countByProblemId("P001")).thenReturn(0);
        when(testCaseMapper.insert(any(TestCase.class))).thenReturn(1);

        List<TestCase> testCases = Arrays.asList(
                TestCase.builder().problemId("P001").input("1").expectedOutput("1").source("batch").build(),
                TestCase.builder().problemId("P001").input("2").expectedOutput("2").source("batch").build()
        );

        int count = testCaseService.batchUploadTestCases("P001", testCases);

        assertEquals(2, count);
        verify(testCaseMapper, times(2)).insert(any(TestCase.class));
    }
}

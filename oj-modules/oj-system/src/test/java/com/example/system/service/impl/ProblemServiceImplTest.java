package com.example.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.common.core.exception.BusinessException;
import com.example.system.entity.Problem;
import com.example.system.entity.ProblemTag;
import com.example.system.entity.Tag;
import com.example.system.mapper.ProblemMapper;
import com.example.system.mapper.ProblemTagMapper;
import com.example.system.mapper.TagMapper;
import com.example.system.mapper.TestCaseMapper;
import com.example.system.mq.EsSyncProducer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProblemServiceImplTest {

    @Mock
    private ProblemMapper problemMapper;

    @Mock
    private TagMapper tagMapper;

    @Mock
    private ProblemTagMapper problemTagMapper;

    @Mock
    private TestCaseMapper testCaseMapper;

    @Mock
    private EsSyncProducer esSyncProducer;

    @InjectMocks
    private ProblemServiceImpl problemService;

    private Problem sampleProblem;

    @BeforeEach
    void setUp() {
        sampleProblem = Problem.builder()
                .id("P001")
                .title("Two Sum")
                .description("Given an array of integers...")
                .inputDesc("Array of integers")
                .outputDesc("Indices of two numbers")
                .difficulty("easy")
                .timeLimit(1000)
                .memoryLimit(256000)
                .isPublic(1)
                .isDeleted(0)
                .passCount(100)
                .submitCount(200)
                .createBy("U001")
                .build();
    }

    // ---- Create ----

    @Test
    void testCreateProblemSuccess() {
        when(problemMapper.insert(any(Problem.class))).thenReturn(1);

        Problem result = problemService.createProblem(sampleProblem);

        assertNotNull(result);
        assertEquals("Two Sum", result.getTitle());
        verify(problemMapper).insert(any(Problem.class));
    }

    @Test
    void testCreateProblemWithTags() {
        when(problemMapper.insert(any(Problem.class))).thenReturn(1);
        when(problemTagMapper.deleteByProblemId("P001")).thenReturn(0);
        when(tagMapper.selectBatchIds(Collections.singletonList("T001")))
                .thenReturn(Collections.singletonList(Tag.builder().id("T001").name("Array").build()));

        sampleProblem.setTagIds(Collections.singletonList("T001"));
        Problem result = problemService.createProblem(sampleProblem);

        assertNotNull(result);
        verify(problemTagMapper).deleteByProblemId("P001");
        verify(problemTagMapper).insert(any(ProblemTag.class));
    }

    // ---- Update ----

    @Test
    void testUpdateProblemSuccess() {
        when(problemMapper.selectById("P001")).thenReturn(sampleProblem);
        when(problemMapper.updateById(any(Problem.class))).thenReturn(1);

        Problem updated = Problem.builder().title("Two Sum Updated").difficulty("medium").build();
        problemService.updateProblem("P001", updated);

        ArgumentCaptor<Problem> captor = ArgumentCaptor.forClass(Problem.class);
        verify(problemMapper).updateById(captor.capture());
        assertEquals("Two Sum Updated", captor.getValue().getTitle());
        assertEquals("medium", captor.getValue().getDifficulty());
    }

    @Test
    void testUpdateProblemNotFound() {
        when(problemMapper.selectById("UNKNOWN")).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> problemService.updateProblem("UNKNOWN", Problem.builder().build()));
        assertEquals(404, ex.getCode());
        assertTrue(ex.getMessage().contains("题目不存在"));
    }

    // ---- Delete (soft) ----

    @Test
    void testDeleteProblemSuccess() {
        when(problemMapper.selectById("P001")).thenReturn(sampleProblem);
        when(problemTagMapper.deleteByProblemId("P001")).thenReturn(2);
        when(testCaseMapper.deleteByProblemId("P001")).thenReturn(5);
        when(problemMapper.softDeleteById("P001")).thenReturn(1);

        problemService.deleteProblem("P001");

        verify(problemTagMapper).deleteByProblemId("P001");
        verify(testCaseMapper).deleteByProblemId("P001");
        verify(problemMapper).softDeleteById("P001");
        verify(problemMapper, never()).updateById(any(Problem.class));
    }

    @Test
    void testDeleteProblemNotFound() {
        when(problemMapper.selectById("UNKNOWN")).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> problemService.deleteProblem("UNKNOWN"));
        assertEquals(404, ex.getCode());
    }

    // ---- List with filter ----

    @Test
    void testListProblemsWithTitleFilter() {
        Page<Problem> page = new Page<>(1, 10);
        when(problemMapper.selectPageWithFilter(any(Page.class), eq("sum"), isNull(), isNull(), isNull(), eq("createTime"), eq("DESC")))
                .thenReturn(page);

        IPage<Problem> result = problemService.listProblems(1, 10, "sum", null, null, "createTime", "DESC");

        assertNotNull(result);
        verify(problemMapper).selectPageWithFilter(any(Page.class), eq("sum"), isNull(), isNull(), isNull(), eq("createTime"), eq("DESC"));
    }

    @Test
    void testListProblemsWithTagsFilter() {
        List<String> tagIds = Arrays.asList("T001", "T002");
        Page<Problem> page = new Page<>(1, 10);
        when(problemMapper.selectPageWithFilter(any(Page.class), isNull(), isNull(), eq(tagIds), eq(2), eq("passCount"), eq("DESC")))
                .thenReturn(page);

        IPage<Problem> result = problemService.listProblems(1, 10, null, null, tagIds, "passCount", "DESC");

        assertNotNull(result);
        verify(problemMapper).selectPageWithFilter(any(Page.class), isNull(), isNull(), eq(tagIds), eq(2), eq("passCount"), eq("DESC"));
    }

    // ---- Get by ID ----

    @Test
    void testGetProblemByIdWithTags() {
        when(problemMapper.selectById("P001")).thenReturn(sampleProblem);
        when(problemMapper.selectTagIdsByProblemId("P001")).thenReturn(Arrays.asList("T001", "T002"));
        Tag tag1 = Tag.builder().id("T001").name("Array").category("algorithm").build();
        Tag tag2 = Tag.builder().id("T002").name("Hash Table").category("algorithm").build();
        when(tagMapper.selectBatchIds(Arrays.asList("T001", "T002"))).thenReturn(Arrays.asList(tag1, tag2));

        Problem result = problemService.getProblemById("P001");

        assertNotNull(result);
        assertEquals("Two Sum", result.getTitle());
    }

    @Test
    void testGetProblemByIdNotFound() {
        when(problemMapper.selectById("UNKNOWN")).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> problemService.getProblemById("UNKNOWN"));
        assertEquals(404, ex.getCode());
    }

    // ---- Soft-delete visibility ----

    @Test
    void testSoftDeletedProblemNotVisible() {
        sampleProblem.setIsDeleted(1);
        when(problemMapper.selectById("P001")).thenReturn(sampleProblem);

        // 软删除的题目通过 getProblemById 应抛出异常
        BusinessException ex = assertThrows(BusinessException.class,
                () -> problemService.getProblemById("P001"));
        assertEquals(404, ex.getCode());
        assertTrue(ex.getMessage().contains("已删除"));
    }
}

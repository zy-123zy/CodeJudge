package com.example.system.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.common.core.exception.BusinessException;
import com.example.system.entity.Problem;
import com.example.system.entity.ProblemList;
import com.example.system.entity.ProblemListFavorite;
import com.example.system.entity.ProblemListItem;
import com.example.system.mapper.ProblemListFavoriteMapper;
import com.example.system.mapper.ProblemListItemMapper;
import com.example.system.mapper.ProblemListMapper;
import com.example.system.mapper.ProblemMapper;
import com.example.system.mapper.SubmissionMapper;
import com.example.system.mq.EsSyncProducer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProblemListServiceImplTest {

    @Mock
    private ProblemListMapper problemListMapper;

    @Mock
    private ProblemListItemMapper problemListItemMapper;

    @Mock
    private ProblemListFavoriteMapper problemListFavoriteMapper;

    @Mock
    private ProblemMapper problemMapper;

    @Mock
    private SubmissionMapper submissionMapper;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    @Mock
    private EsSyncProducer esSyncProducer;

    @InjectMocks
    private ProblemListServiceImpl problemListService;

    private ProblemList sampleProblemList;

    @BeforeEach
    void setUp() {
        sampleProblemList = ProblemList.builder()
                .id("PL001")
                .name("算法入门")
                .description("适合初学者的算法题单")
                .type("topic")
                .coverUrl("http://oss.example.com/cover.png")
                .completeCount(10)
                .isDeleted(0)
                .createBy("U001")
                .build();
    }

    // ---- Create ----

    @Test
    void testCreateProblemListSuccess() {
        when(problemListMapper.insert(any(ProblemList.class))).thenReturn(1);
        when(redisTemplate.delete(anyString())).thenReturn(true);

        ProblemList result = problemListService.createProblemList(sampleProblemList);

        assertNotNull(result);
        assertEquals("算法入门", result.getName());
        assertEquals(0, result.getIsDeleted());
        assertEquals(0, result.getCompleteCount());
        verify(problemListMapper).insert(any(ProblemList.class));
    }

    // ---- Update ----

    @Test
    void testUpdateProblemListSuccess() {
        when(problemListMapper.selectById("PL001")).thenReturn(sampleProblemList);
        when(problemListMapper.updateById(any(ProblemList.class))).thenReturn(1);
        when(redisTemplate.delete(anyString())).thenReturn(true);

        ProblemList update = ProblemList.builder().name("算法入门 V2").build();
        problemListService.updateProblemList("PL001", update);

        ArgumentCaptor<ProblemList> captor = ArgumentCaptor.forClass(ProblemList.class);
        verify(problemListMapper).updateById(captor.capture());
        assertEquals("算法入门 V2", captor.getValue().getName());
    }

    @Test
    void testUpdateProblemListNotFound() {
        when(problemListMapper.selectById("UNKNOWN")).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> problemListService.updateProblemList("UNKNOWN", ProblemList.builder().build()));
        assertEquals(404, ex.getCode());
        assertTrue(ex.getMessage().contains("题单不存在"));
    }

    // ---- Delete (soft) ----

    @Test
    void testDeleteProblemListSuccess() {
        when(problemListMapper.selectById("PL001")).thenReturn(sampleProblemList);
        when(problemListMapper.deleteById("PL001")).thenReturn(1);
        when(redisTemplate.delete(anyString())).thenReturn(true);

        problemListService.deleteProblemList("PL001");

        verify(problemListItemMapper).deleteByListId("PL001");
        verify(problemListMapper).deleteById("PL001");
    }

    @Test
    void testDeleteProblemListNotFound() {
        when(problemListMapper.selectById("UNKNOWN")).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> problemListService.deleteProblemList("UNKNOWN"));
        assertEquals(404, ex.getCode());
    }

    // ---- Browse (by type filter + hot order) ----

    @Test
    void testBrowseProblemListsByType() {
        Page<ProblemList> page = new Page<>(1, 10);
        when(problemListMapper.selectPageByType(any(Page.class), eq("topic"))).thenReturn(page);

        IPage<ProblemList> result = problemListService.browseProblemLists(1, 10, "topic");

        assertNotNull(result);
        verify(problemListMapper).selectPageByType(any(Page.class), eq("topic"));
    }

    // ---- Hot Problem Lists (Redis cache) ----

    @Test
    @SuppressWarnings("unchecked")
    void testGetHotProblemListsCacheMiss() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenReturn(null);
        when(problemListMapper.selectHotByType(eq("topic"), eq(10)))
                .thenReturn(Collections.singletonList(sampleProblemList));
        doNothing().when(valueOperations).set(anyString(), any(), anyLong(), any());

        List<ProblemList> result = problemListService.getHotProblemLists("topic");

        assertNotNull(result);
        assertEquals(1, result.size());
        verify(problemListMapper).selectHotByType("topic", 10);
        verify(valueOperations).set(anyString(), any(), anyLong(), any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void testGetHotProblemListsCacheHit() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenReturn(Collections.singletonList(sampleProblemList));

        List<ProblemList> result = problemListService.getHotProblemLists("topic");

        assertNotNull(result);
        assertEquals(1, result.size());
        verify(problemListMapper, never()).selectHotByType(anyString(), anyInt());
    }

    @Test
    @SuppressWarnings("unchecked")
    void testGetHotProblemListsWithoutTypeQueriesAll() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenReturn(null);
        when(problemListMapper.selectHotByType(isNull(), eq(10)))
                .thenReturn(Collections.singletonList(sampleProblemList));
        doNothing().when(valueOperations).set(anyString(), any(), anyLong(), any());

        List<ProblemList> result = problemListService.getHotProblemLists(null);

        assertNotNull(result);
        assertEquals(1, result.size());
        verify(problemListMapper).selectHotByType(isNull(), eq(10));
        verify(valueOperations).set(eq("problem:list:hot:all"), any(), anyLong(), any());
    }

    // ---- Update Problem List Items ----

    @Test
    void testUpdateProblemListItemsSuccess() {
        when(problemListMapper.selectById("PL001")).thenReturn(sampleProblemList);
        when(problemListItemMapper.insert(any(ProblemListItem.class))).thenReturn(1);

        List<ProblemListItem> items = Arrays.asList(
                ProblemListItem.builder().problemId("P001").sortOrder(0).build(),
                ProblemListItem.builder().problemId("P002").sortOrder(1).build()
        );
        problemListService.updateProblemListItems("PL001", items);

        verify(problemListItemMapper).deleteByListId("PL001");
        verify(problemListItemMapper, times(2)).insert(any(ProblemListItem.class));
    }

    @Test
    void testUpdateProblemListItemsNotFound() {
        when(problemListMapper.selectById("UNKNOWN")).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> problemListService.updateProblemListItems("UNKNOWN", Collections.emptyList()));
        assertEquals(404, ex.getCode());
    }

    // ---- Detail + Progress ----

    @Test
    void testGetProblemListDetailSuccess() {
        when(problemListMapper.selectById("PL001")).thenReturn(sampleProblemList);

        ProblemListItem item1 = ProblemListItem.builder().problemId("P001").sortOrder(0).build();
        ProblemListItem item2 = ProblemListItem.builder().problemId("P002").sortOrder(1).build();
        when(problemListItemMapper.selectByListIdOrderBySort("PL001"))
                .thenReturn(Arrays.asList(item1, item2));

        when(submissionMapper.selectAcceptedProblemIds("U001", Arrays.asList("P001", "P002")))
                .thenReturn(Collections.singletonList("P001"));

        Problem p1 = Problem.builder().id("P001").title("Two Sum").difficulty("easy").isDeleted(0).build();
        Problem p2 = Problem.builder().id("P002").title("Add Two Numbers").difficulty("medium").isDeleted(0).build();
        when(problemMapper.selectById("P001")).thenReturn(p1);
        when(problemMapper.selectById("P002")).thenReturn(p2);

        ProblemList result = problemListService.getProblemListDetail("PL001", "U001");

        assertNotNull(result);
        assertEquals("算法入门", result.getName());
        assertEquals(2, result.getProblemCount());
    }

    @Test
    void testGetProgress() {
        ProblemListItem item1 = ProblemListItem.builder().problemId("P001").sortOrder(0).build();
        ProblemListItem item2 = ProblemListItem.builder().problemId("P002").sortOrder(1).build();
        when(problemListItemMapper.selectByListIdOrderBySort("PL001"))
                .thenReturn(Arrays.asList(item1, item2));

        when(submissionMapper.selectAcceptedProblemIds("U001", Arrays.asList("P001", "P002")))
                .thenReturn(Collections.singletonList("P001"));

        Map<String, Object> progress = problemListService.getProgress("PL001", "U001");

        assertEquals(1, progress.get("passedCount"));
        assertEquals(2, progress.get("totalCount"));
    }

    // ---- Favorite ----

    @Test
    void testFavoriteProblemListSuccess() {
        when(problemListMapper.selectById("PL001")).thenReturn(sampleProblemList);
        when(problemListFavoriteMapper.selectByUserIdAndListId("U001", "PL001")).thenReturn(null);
        when(problemListFavoriteMapper.insert(any(ProblemListFavorite.class))).thenReturn(1);

        problemListService.favoriteProblemList("U001", "PL001");

        ArgumentCaptor<ProblemListFavorite> captor = ArgumentCaptor.forClass(ProblemListFavorite.class);
        verify(problemListFavoriteMapper).insert(captor.capture());
        assertEquals("U001", captor.getValue().getUserId());
        assertEquals("PL001", captor.getValue().getListId());
    }

    @Test
    void testFavoriteProblemListDuplicate() {
        when(problemListMapper.selectById("PL001")).thenReturn(sampleProblemList);
        ProblemListFavorite existing = ProblemListFavorite.builder().id("F001").userId("U001").listId("PL001").build();
        when(problemListFavoriteMapper.selectByUserIdAndListId("U001", "PL001")).thenReturn(existing);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> problemListService.favoriteProblemList("U001", "PL001"));
        assertEquals(409, ex.getCode());
        assertTrue(ex.getMessage().contains("已收藏"));
    }

    @Test
    void testUnfavoriteProblemListSuccess() {
        ProblemListFavorite existing = ProblemListFavorite.builder().id("F001").userId("U001").listId("PL001").build();
        when(problemListFavoriteMapper.selectByUserIdAndListId("U001", "PL001")).thenReturn(existing);
        when(problemListFavoriteMapper.deleteById("F001")).thenReturn(1);

        problemListService.unfavoriteProblemList("U001", "PL001");

        verify(problemListFavoriteMapper).deleteById("F001");
    }

    @Test
    void testUnfavoriteNotFound() {
        when(problemListFavoriteMapper.selectByUserIdAndListId("U001", "PL001")).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> problemListService.unfavoriteProblemList("U001", "PL001"));
        assertEquals(404, ex.getCode());
    }

    // ---- User Favorites ----

    @Test
    void testGetUserFavorites() {
        Page<ProblemList> page = new Page<>(1, 10);
        when(problemListFavoriteMapper.selectFavoritesByUserId(any(Page.class), eq("U001")))
                .thenReturn(page);

        IPage<ProblemList> result = problemListService.getUserFavorites(1, 10, "U001");

        assertNotNull(result);
        verify(problemListFavoriteMapper).selectFavoritesByUserId(any(Page.class), eq("U001"));
    }

    // ---- Complete Count ----

    @Test
    void testIncrementCompleteIfAllSolved() {
        ProblemListItem item1 = ProblemListItem.builder().problemId("P001").sortOrder(0).build();
        ProblemListItem item2 = ProblemListItem.builder().problemId("P002").sortOrder(1).build();
        when(problemListItemMapper.selectByListIdOrderBySort("PL001"))
                .thenReturn(Arrays.asList(item1, item2));
        when(submissionMapper.selectAcceptedProblemIds("U001", Arrays.asList("P001", "P002")))
                .thenReturn(Arrays.asList("P001", "P002"));
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(anyString(), any())).thenReturn(true);
        when(problemListMapper.incrementCompleteCount("PL001")).thenReturn(1);
        when(problemListMapper.selectById("PL001")).thenReturn(sampleProblemList);
        when(redisTemplate.delete(anyString())).thenReturn(true);

        problemListService.incrementCompleteIfAllSolved("U001", Collections.singletonList("PL001"));

        verify(problemListMapper).incrementCompleteCount("PL001");
        verify(valueOperations).setIfAbsent(eq("problem-list:completed:U001:PL001"), any());
        verify(esSyncProducer).sendProblemListUpdate("PL001");
    }

    @Test
    void testIncrementCompleteSkipsWhenNotAllSolved() {
        ProblemListItem item1 = ProblemListItem.builder().problemId("P001").sortOrder(0).build();
        ProblemListItem item2 = ProblemListItem.builder().problemId("P002").sortOrder(1).build();
        when(problemListItemMapper.selectByListIdOrderBySort("PL001"))
                .thenReturn(Arrays.asList(item1, item2));
        when(submissionMapper.selectAcceptedProblemIds("U001", Arrays.asList("P001", "P002")))
                .thenReturn(Collections.singletonList("P001"));

        problemListService.incrementCompleteIfAllSolved("U001", Collections.singletonList("PL001"));

        verify(problemListMapper, never()).incrementCompleteCount(anyString());
    }

    @Test
    void testIncrementCompleteSkipsWhenAlreadyMarked() {
        ProblemListItem item1 = ProblemListItem.builder().problemId("P001").sortOrder(0).build();
        when(problemListItemMapper.selectByListIdOrderBySort("PL001"))
                .thenReturn(Collections.singletonList(item1));
        when(submissionMapper.selectAcceptedProblemIds("U001", Collections.singletonList("P001")))
                .thenReturn(Collections.singletonList("P001"));
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(anyString(), any())).thenReturn(false);

        problemListService.incrementCompleteIfAllSolved("U001", Collections.singletonList("PL001"));

        verify(problemListMapper, never()).incrementCompleteCount(anyString());
    }
}

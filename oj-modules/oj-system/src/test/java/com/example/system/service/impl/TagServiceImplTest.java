package com.example.system.service.impl;

import com.example.common.core.exception.BusinessException;
import com.example.system.entity.Tag;
import com.example.system.mapper.ProblemTagMapper;
import com.example.system.mapper.TagMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TagServiceImplTest {

    @Mock
    private TagMapper tagMapper;

    @Mock
    private ProblemTagMapper problemTagMapper;

    @InjectMocks
    private TagServiceImpl tagService;

    private Tag algTag1;
    private Tag algTag2;
    private Tag diffTag;

    @BeforeEach
    void setUp() {
        algTag1 = Tag.builder().id("T001").name("Array").category("algorithm").build();
        algTag2 = Tag.builder().id("T002").name("Hash Table").category("algorithm").build();
        diffTag = Tag.builder().id("T003").name("Easy").category("difficulty").build();
    }

    // ---- Create ----

    @Test
    void testCreateTagSuccess() {
        when(tagMapper.insert(any(Tag.class))).thenReturn(1);

        Tag tag = tagService.createTag("DP", "algorithm");

        assertNotNull(tag);
        assertEquals("DP", tag.getName());
        assertEquals("algorithm", tag.getCategory());
        verify(tagMapper).insert(any(Tag.class));
    }

    @Test
    void testCreateTagEmptyName() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> tagService.createTag("", "algorithm"));
        assertEquals(400, ex.getCode());
        assertTrue(ex.getMessage().contains("标签名称不能为空"));
    }

    // ---- Delete ----

    @Test
    void testDeleteTagSuccess() {
        when(tagMapper.selectById("T001")).thenReturn(algTag1);
        when(problemTagMapper.deleteByTagId("T001")).thenReturn(3);
        when(tagMapper.deleteById("T001")).thenReturn(1);

        tagService.deleteTag("T001");

        verify(problemTagMapper).deleteByTagId("T001");
        verify(tagMapper).deleteById("T001");
    }

    @Test
    void testDeleteTagNotFound() {
        when(tagMapper.selectById("UNKNOWN")).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> tagService.deleteTag("UNKNOWN"));
        assertEquals(404, ex.getCode());
    }

    // ---- List All Tags (grouped by category) ----

    @Test
    void testListAllTagsGroupedByCategory() {
        when(tagMapper.selectAllOrderByCategory()).thenReturn(Arrays.asList(algTag1, algTag2, diffTag));

        Map<String, List<Tag>> result = tagService.listAllTags();

        assertEquals(2, result.size());
        assertTrue(result.containsKey("algorithm"));
        assertTrue(result.containsKey("difficulty"));
        assertEquals(2, result.get("algorithm").size());
        assertEquals(1, result.get("difficulty").size());
        assertEquals("Array", result.get("algorithm").get(0).getName());
        assertEquals("Hash Table", result.get("algorithm").get(1).getName());
        assertEquals("Easy", result.get("difficulty").get(0).getName());
    }

    @Test
    void testListAllTagsEmpty() {
        when(tagMapper.selectAllOrderByCategory()).thenReturn(Arrays.asList());

        Map<String, List<Tag>> result = tagService.listAllTags();

        assertTrue(result.isEmpty());
    }

    // ---- Add Problem Tag ----

    @Test
    void testAddProblemTagSuccess() {
        when(problemTagMapper.insert(any())).thenReturn(1);

        tagService.addProblemTag("P001", "T001");

        verify(problemTagMapper).insert(any());
    }

    // ---- Remove Problem Tag ----

    @Test
    void testRemoveProblemTagSuccess() {
        when(problemTagMapper.deleteByProblemIdAndTagId("P001", "T001")).thenReturn(1);

        tagService.removeProblemTag("P001", "T001");

        verify(problemTagMapper).deleteByProblemIdAndTagId("P001", "T001");
    }
}

package com.example.system.controller;

import com.example.system.entity.ProblemList;
import com.example.system.entity.ProblemListItem;
import com.example.system.service.ProblemListService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 题单管理 Controller 单元测试
 */
class ProblemListControllerTest {

    private ProblemListController controller;
    private ProblemListService problemListService;

    @BeforeEach
    void setUp() {
        controller = new ProblemListController();
        problemListService = mock(ProblemListService.class);
        ReflectionTestUtils.setField(controller, "problemListService", problemListService);
    }

    @Test
    void createProblemListPersistsItems() {
        ProblemList created = new ProblemList();
        created.setId("PL001");
        when(problemListService.createProblemList(any(ProblemList.class))).thenReturn(created);

        Map<String, Object> body = Map.of(
                "name", "测试题单",
                "type", "topic",
                "items", List.of(Map.of("problemId", "P001", "sortOrder", 0))
        );

        controller.createProblemList(body);

        verify(problemListService).updateProblemListItems(eq("PL001"), anyList());
    }

    @Test
    void createProblemListWithoutItemsSkipsItemUpdate() {
        ProblemList created = new ProblemList();
        created.setId("PL002");
        when(problemListService.createProblemList(any(ProblemList.class))).thenReturn(created);

        controller.createProblemList(Map.of("name", "空题单", "type", "topic"));

        verify(problemListService, never()).updateProblemListItems(any(), anyList());
    }

    @Test
    void updateProblemListParsesItems() {
        ProblemList existing = new ProblemList();
        existing.setId("PL003");
        when(problemListService.updateProblemList(eq("PL003"), any(ProblemList.class))).thenReturn(existing);

        Map<String, Object> body = Map.of(
                "name", "更新题单",
                "items", List.of(
                        Map.of("problemId", "P001", "sortOrder", 0),
                        Map.of("problemId", "P002", "sortOrder", 1)
                )
        );

        controller.updateProblemList("PL003", body);

        verify(problemListService).updateProblemListItems(eq("PL003"), anyList());
    }
}

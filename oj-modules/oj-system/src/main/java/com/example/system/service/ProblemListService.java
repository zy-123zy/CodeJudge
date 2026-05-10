package com.example.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.system.entity.ProblemList;
import com.example.system.entity.ProblemListItem;

import java.util.List;
import java.util.Map;

/**
 * 题单服务接口
 */
public interface ProblemListService {

    ProblemList createProblemList(ProblemList problemList);

    ProblemList updateProblemList(String id, ProblemList update);

    void deleteProblemList(String id);

    IPage<ProblemList> browseProblemLists(int page, int size, String type);

    List<ProblemList> getHotProblemLists(String type);

    void updateProblemListItems(String listId, List<ProblemListItem> items);

    ProblemList getProblemListDetail(String listId, String userId);

    void favoriteProblemList(String userId, String listId);

    void unfavoriteProblemList(String userId, String listId);

    IPage<ProblemList> getUserFavorites(int page, int size, String userId);

    Map<String, Object> getProgress(String listId, String userId);

    List<Map<String, Object>> getProblemListProblems(String listId, String userId);

    /**
     * 聚合题单详情（一次查询取代 getProblemListDetail + getProblemListProblems + getProgress 三次 DB 遍历）
     *
     * @return Map 包含 problemList / problems / progress 三个字段
     */
    Map<String, Object> getProblemListDetailAggregated(String listId, String userId);
}

package com.example.system.service;

import java.util.List;
import java.util.Map;

/**
 * 排行榜服务接口
 */
public interface LeaderboardService {

    /**
     * 获取全站排行榜 Top100
     *
     * @return 排行榜条目列表（含 userId / score / nickname / avatarUrl / rank）
     */
    List<Map<String, Object>> getAllLeaderboard();

    /**
     * 获取周期排行榜（week / month）
     *
     * @param type 周期类型：week / month
     * @return 排行榜条目列表
     */
    List<Map<String, Object>> getPeriodLeaderboard(String type);

    /**
     * 获取题单排行榜
     *
     * @param listId 题单 ID
     * @return 排行榜条目列表
     */
    List<Map<String, Object>> getProblemListLeaderboard(String listId);

    /**
     * 获取个人在各榜的排名与击败百分比
     *
     * @param userId 用户 ID
     * @return 个人排名信息（含各榜排名、分数、击败百分比）
     */
    Map<String, Object> getSelfRank(String userId);
}

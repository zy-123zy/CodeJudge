package com.example.system.service.impl;

import com.example.common.core.constant.RedisKey;
import com.example.common.core.utils.WeekMonthUtils;
import com.example.system.entity.User;
import com.example.system.mapper.UserMapper;
import com.example.system.service.LeaderboardService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 排行榜服务实现（基于 Redis Sorted Set）
 */
@Service
public class LeaderboardServiceImpl implements LeaderboardService {

    private static final Logger log = LoggerFactory.getLogger(LeaderboardServiceImpl.class);

    private static final int TOP_N = 100;
    private static final String TYPE_WEEK = "week";
    private static final String TYPE_MONTH = "month";
    private static final String TYPE_ALL = "all";

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private UserMapper userMapper;

    @Override
    public List<Map<String, Object>> getAllLeaderboard() {
        return queryLeaderboard(RedisKey.LEADERBOARD_ALL);
    }

    @Override
    public List<Map<String, Object>> getPeriodLeaderboard(String type) {
        String key;
        if (TYPE_WEEK.equals(type)) {
            key = RedisKey.LEADERBOARD_WEEK + WeekMonthUtils.computeWeekId();
        } else if (TYPE_MONTH.equals(type)) {
            key = RedisKey.LEADERBOARD_MONTH + WeekMonthUtils.computeMonthId();
        } else {
            return Collections.emptyList();
        }
        return queryLeaderboard(key);
    }

    @Override
    public List<Map<String, Object>> getProblemListLeaderboard(String listId) {
        String key = RedisKey.LEADERBOARD_PROBLEM_LIST + listId;
        return queryLeaderboard(key);
    }

    @Override
    public Map<String, Object> getSelfRank(String userId) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userId", userId);

        // 全站榜排名
        result.put("all", buildRankInfo(RedisKey.LEADERBOARD_ALL, userId));

        // 周榜排名
        String weekKey = RedisKey.LEADERBOARD_WEEK + WeekMonthUtils.computeWeekId();
        result.put("week", buildRankInfo(weekKey, userId));

        // 月榜排名
        String monthKey = RedisKey.LEADERBOARD_MONTH + WeekMonthUtils.computeMonthId();
        result.put("month", buildRankInfo(monthKey, userId));

        return result;
    }

    // ======================== 内部方法 ========================

    /**
     * 查询排行榜 Top100 并补全用户信息
     */
    private List<Map<String, Object>> queryLeaderboard(String key) {
        Set<ZSetOperations.TypedTuple<Object>> typedTuples =
                redisTemplate.opsForZSet().reverseRangeWithScores(key, 0, TOP_N - 1);

        if (typedTuples == null || typedTuples.isEmpty()) {
            return Collections.emptyList();
        }

        // 收集所有 userId
        List<String> userIds = new ArrayList<>();
        List<Map<String, Object>> rawEntries = new ArrayList<>();
        int rank = 0;

        for (ZSetOperations.TypedTuple<Object> tuple : typedTuples) {
            rank++;
            String userId = String.valueOf(tuple.getValue());
            Double score = tuple.getScore();
            userIds.add(userId);

            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("rank", rank);
            entry.put("userId", userId);
            entry.put("score", score != null ? score.intValue() : 0);
            rawEntries.add(entry);
        }

        // 批量查询用户信息
        List<User> users = userMapper.selectByIds(userIds);
        Map<String, User> userMap = users.stream()
                .collect(Collectors.toMap(User::getId, u -> u, (a, b) -> a));

        // 补全 nickname / avatarUrl
        for (Map<String, Object> entry : rawEntries) {
            String uid = (String) entry.get("userId");
            User user = userMap.get(uid);
            entry.put("nickname", user != null ? user.getNickname() : "未知用户");
            entry.put("avatarUrl", user != null ? user.getAvatarUrl() : "");
        }

        return rawEntries;
    }

    /**
     * 构建单个榜单的个人排名信息
     */
    private Map<String, Object> buildRankInfo(String key, String userId) {
        Map<String, Object> info = new LinkedHashMap<>();

        Long rankObj = redisTemplate.opsForZSet().reverseRank(key, userId);
        Double score = redisTemplate.opsForZSet().score(key, userId);

        long rank = rankObj != null ? rankObj + 1 : -1; // 0-based to 1-based
        info.put("rank", rank > 0 ? rank : -1); // -1 表示未上榜
        info.put("score", score != null ? score.intValue() : 0);

        // 计算击败百分比
        Long totalCount = redisTemplate.opsForZSet().zCard(key);
        if (rank > 0 && totalCount != null && totalCount > 1) {
            // ZCOUNT score < myScore (从小到大)
            Long lowerCount = redisTemplate.opsForZSet().count(key, Double.NEGATIVE_INFINITY,
                    score != null ? score - 0.1 : 0);
            if (lowerCount != null) {
                double percentage = 100.0 * lowerCount / (totalCount - 1);
                info.put("defeatPercent", Math.round(percentage * 10) / 10.0);
            } else {
                info.put("defeatPercent", 0.0);
            }
        } else {
            info.put("defeatPercent", 0.0);
        }

        return info;
    }

}

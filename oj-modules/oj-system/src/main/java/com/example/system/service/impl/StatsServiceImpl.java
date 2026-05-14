package com.example.system.service.impl;

import com.example.common.core.constant.RedisKey;
import com.example.system.dto.UserStatsResp;
import com.example.system.entity.User;
import com.example.system.mapper.SubmissionMapper;
import com.example.system.mapper.UserMapper;
import com.example.system.service.StatsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户刷题统计服务实现
 */
@Service
public class StatsServiceImpl implements StatsService {

    private static final Logger log = LoggerFactory.getLogger(StatsServiceImpl.class);

    /** 统计缓存 TTL：30 分钟 */
    private static final Duration STATS_CACHE_TTL = Duration.ofMinutes(30);

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private SubmissionMapper submissionMapper;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Override
    public UserStatsResp getUserStats(String userId) {
        String cacheKey = RedisKey.userStatsKey(userId);

        // 1. 先从 Redis 查询 Hash 缓存
        HashOperations<String, Object, Object> hashOps = redisTemplate.opsForHash();
        Map<Object, Object> cached = hashOps.entries(cacheKey);

        if (cached != null && !cached.isEmpty()) {
            log.debug("从 Redis 缓存获取用户统计, userId={}", userId);
            return mapToStatsResp(cached);
        }

        // 2. 缓存未命中，查询 MySQL 汇总
        log.debug("缓存未命中，查询 MySQL, userId={}", userId);
        User user = userMapper.selectById(userId);

        if (user == null) {
            return UserStatsResp.builder()
                    .passCount(0)
                    .submitCount(0)
                    .acRate(0.0)
                    .difficultyDistribution(new HashMap<>())
                    .build();
        }

        // 3. 组装统计结果
        int passCount = user.getPassCount() != null ? user.getPassCount() : 0;
        int submitCount = user.getSubmitCount() != null ? user.getSubmitCount() : 0;
        double acRate = submitCount > 0 ? (double) passCount / submitCount * 100.0 : 0.0;

        // 难度分布（从用户表中获取，后续可扩展为独立查询）
        Map<String, Integer> difficultyDistribution = new HashMap<>();
        difficultyDistribution.put("easy", 0);
        difficultyDistribution.put("medium", 0);
        difficultyDistribution.put("hard", 0);
        List<Map<String, Object>> acceptedByDifficulty = submissionMapper.countAcceptedProblemsByDifficulty(userId);
        if (acceptedByDifficulty != null) {
            for (Map<String, Object> row : acceptedByDifficulty) {
                String difficulty = row.get("difficulty") != null ? String.valueOf(row.get("difficulty")) : null;
                Object countObj = row.get("cnt");
                int count = countObj instanceof Number ? ((Number) countObj).intValue() : 0;
                if (difficulty != null && difficultyDistribution.containsKey(difficulty)) {
                    difficultyDistribution.put(difficulty, count);
                }
            }
        }

        UserStatsResp stats = UserStatsResp.builder()
                .passCount(passCount)
                .submitCount(submitCount)
                .acRate(Math.round(acRate * 10.0) / 10.0) // 保留 1 位小数
                .difficultyDistribution(difficultyDistribution)
                .build();

        // 4. 回填 Redis 缓存（Hash 结构）
        Map<String, Object> cacheMap = new HashMap<>();
        cacheMap.put("passCount", String.valueOf(passCount));
        cacheMap.put("submitCount", String.valueOf(submitCount));
        cacheMap.put("acRate", String.valueOf(stats.getAcRate()));
        // 难度分布也存入 Hash
        cacheMap.put("diffEasy", String.valueOf(difficultyDistribution.getOrDefault("easy", 0)));
        cacheMap.put("diffMedium", String.valueOf(difficultyDistribution.getOrDefault("medium", 0)));
        cacheMap.put("diffHard", String.valueOf(difficultyDistribution.getOrDefault("hard", 0)));

        hashOps.putAll(cacheKey, cacheMap);
        redisTemplate.expire(cacheKey, STATS_CACHE_TTL);

        log.debug("用户统计缓存已回填, userId={}", userId);
        return stats;
    }

    /**
     * 将 Redis Hash 缓存结果转换为 UserStatsResp
     */
    private UserStatsResp mapToStatsResp(Map<Object, Object> cached) {
        int passCount = parseInt(cached.get("passCount"));
        int submitCount = parseInt(cached.get("submitCount"));
        double acRate = parseDouble(cached.get("acRate"));

        Map<String, Integer> difficultyDistribution = new HashMap<>();
        difficultyDistribution.put("easy", parseInt(cached.get("diffEasy")));
        difficultyDistribution.put("medium", parseInt(cached.get("diffMedium")));
        difficultyDistribution.put("hard", parseInt(cached.get("diffHard")));

        return UserStatsResp.builder()
                .passCount(passCount)
                .submitCount(submitCount)
                .acRate(acRate)
                .difficultyDistribution(difficultyDistribution)
                .build();
    }

    private int parseInt(Object value) {
        if (value == null) return 0;
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private double parseDouble(Object value) {
        if (value == null) return 0.0;
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }
}

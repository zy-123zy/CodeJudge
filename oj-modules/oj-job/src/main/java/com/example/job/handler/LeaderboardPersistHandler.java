package com.example.job.handler;

import com.example.common.core.constant.RedisKey;
import com.example.common.core.utils.WeekMonthUtils;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * 排行榜持久化 Handler
 * <p>
 * Cron: 每小时执行一次，将 Redis Sorted Set 数据持久化到 MySQL leaderboard_record 表。
 */
@Component
public class LeaderboardPersistHandler {

    private static final Logger log = LoggerFactory.getLogger(LeaderboardPersistHandler.class);

    private static final int MAX_RETRY = 3;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @org.springframework.scheduling.annotation.Scheduled(cron = "0 15 * * * *")
    public void execute() {
        log.info("=== 排行榜持久化任务开始 ===");
        int totalPersisted = 0;

        // 需要持久化的榜单列表
        List<PersistTarget> targets = buildPersistTargets();

        for (PersistTarget target : targets) {
            int count = persistWithRetry(target);
            totalPersisted += count;
        }

        log.info("=== 排行榜持久化任务完成, 共同步 {} 条记录 ===", totalPersisted);
        XxlJobHelper.handleSuccess("共持久化 " + totalPersisted + " 条记录");
    }

    /**
     * 构建需要持久化的榜单目标列表
     */
    private List<PersistTarget> buildPersistTargets() {
        List<PersistTarget> targets = new ArrayList<>();

        // 全站榜
        targets.add(new PersistTarget(RedisKey.LEADERBOARD_ALL, "all", "0"));

        // 周榜
        int weekId = WeekMonthUtils.computeWeekId();
        targets.add(new PersistTarget(RedisKey.LEADERBOARD_WEEK + weekId, "week", String.valueOf(weekId)));

        // 月榜
        int monthId = WeekMonthUtils.computeMonthId();
        targets.add(new PersistTarget(RedisKey.LEADERBOARD_MONTH + monthId, "month", String.valueOf(monthId)));

        // 题单榜：SCAN 匹配 redis leaderboard:problem-list:* 获取所有活跃的题单榜
        Set<String> problemListKeys = redisTemplate.keys(RedisKey.LEADERBOARD_PROBLEM_LIST + "*");
        if (problemListKeys != null) {
            for (String key : problemListKeys) {
                String listId = key.substring(RedisKey.LEADERBOARD_PROBLEM_LIST.length());
                targets.add(new PersistTarget(key, "problem-list", listId));
            }
        }

        return targets;
    }

    /**
     * 持久化单个榜单（带重试）
     */
    private int persistWithRetry(PersistTarget target) {
        for (int attempt = 1; attempt <= MAX_RETRY; attempt++) {
            try {
                return doPersist(target);
            } catch (Exception e) {
                log.error("排行榜持久化失败, type={}, refId={}, attempt={}/{}",
                        target.type, target.refId, attempt, MAX_RETRY, e);
                if (attempt == MAX_RETRY) {
                    XxlJobHelper.log("持久化失败[type=" + target.type + ", refId=" + target.refId
                            + "]: " + e.getMessage());
                }
            }
        }
        return 0;
    }

    /**
     * 执行单个榜单持久化
     */
    private int doPersist(PersistTarget target) {
        Set<ZSetOperations.TypedTuple<Object>> entries =
                redisTemplate.opsForZSet().reverseRangeWithScores(target.redisKey, 0, -1);

        if (entries == null || entries.isEmpty()) {
            return 0;
        }

        List<Object[]> batchArgs = new ArrayList<>();
        int rank = 0;
        LocalDateTime now = LocalDateTime.now();

        for (ZSetOperations.TypedTuple<Object> entry : entries) {
            rank++;
            String userId = String.valueOf(entry.getValue());
            int score = entry.getScore() != null ? entry.getScore().intValue() : 0;

            batchArgs.add(new Object[]{
                    userId, target.type, target.refId, score, rank, now, now, now
            });
        }

        // UPSERT: ON DUPLICATE KEY UPDATE
        String sql = "INSERT INTO leaderboard_record (user_id, type, ref_id, score, rank_num, record_time, create_time, update_time) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE score = VALUES(score), rank_num = VALUES(rank_num), "
                + "record_time = VALUES(record_time), update_time = VALUES(update_time)";

        int[] results = jdbcTemplate.batchUpdate(sql, batchArgs);
        int count = results.length;

        log.info("排行榜持久化完成, type={}, refId={}, records={}", target.type, target.refId, count);
        return count;
    }

    /**
     * 持久化目标（内部类）
     */
    private static class PersistTarget {
        final String redisKey;
        final String type;
        final String refId;

        PersistTarget(String redisKey, String type, String refId) {
            this.redisKey = redisKey;
            this.type = type;
            this.refId = refId;
        }
    }
}

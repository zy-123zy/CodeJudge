package com.example.job.handler;

import com.example.common.core.constant.RedisKey;
import com.example.common.core.utils.WeekMonthUtils;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

/**
 * 排行榜周期重置 Handler
 * <p>
 * Cron: 每周日 23:59 重置周榜；每月最后一天 23:59 重置月榜。
 * 重置前先持久化当前榜单数据，持久化成功后才删除 Redis key。
 */
@Component
public class LeaderboardResetHandler {

    private static final Logger log = LoggerFactory.getLogger(LeaderboardResetHandler.class);

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private LeaderboardPersistHandler persistHandler;

    @org.springframework.scheduling.annotation.Scheduled(cron = "0 55 23 * * *")
    public void execute() {
        log.info("=== 排行榜周期重置任务开始 ===");
        LocalDate today = LocalDate.now();

        // 检查是否需要重置周榜（周日）
        boolean shouldResetWeek = isSunday(today);
        // 检查是否需要重置月榜（本月最后一天）
        boolean shouldResetMonth = isLastDayOfMonth(today);

        if (shouldResetWeek) {
            resetWeekLeaderboard();
        }

        if (shouldResetMonth) {
            resetMonthLeaderboard();
        }

        if (!shouldResetWeek && !shouldResetMonth) {
            log.info("非重置日，跳过。当前日期: {}", today);
            XxlJobHelper.handleSuccess("非重置日，跳过");
            return;
        }

        log.info("=== 排行榜周期重置任务完成 ===");
        XxlJobHelper.handleSuccess("周榜重置=" + shouldResetWeek + ", 月榜重置=" + shouldResetMonth);
    }

    /**
     * 重置周榜（先持久化，成功后才删除 Redis key）
     */
    private void resetWeekLeaderboard() {
        // 1. 先持久化当前周期数据（持久化失败则中止删除）
        log.info("开始持久化当前周榜数据...");
        try {
            persistHandler.execute();
        } catch (Exception e) {
            log.error("周榜重置前持久化失败，中止删除 Redis 数据防止数据丢失", e);
            XxlJobHelper.handleFail("周榜持久化失败，中止重置: " + e.getMessage());
            return;
        }

        // 2. 获取旧的周 ID（正确处理跨年边界）
        int oldWeekId = WeekMonthUtils.computeWeekId();
        int prevWeekId = WeekMonthUtils.computePrevWeekId();

        String oldKey = RedisKey.LEADERBOARD_WEEK + prevWeekId;
        String currentKey = RedisKey.LEADERBOARD_WEEK + oldWeekId;

        // 3. 重置当前周榜
        // 如果当前 key 存在旧数据（上一周期遗留），先持久化再删除
        Long oldSize = redisTemplate.opsForZSet().zCard(currentKey);
        if (oldSize != null && oldSize > 0) {
            log.info("当前周榜 key={} 仍有数据 {} 条，持久化后删除", currentKey, oldSize);
            redisTemplate.delete(currentKey);
        }

        // 清理旧一周的数据（已持久化过的）
        redisTemplate.delete(oldKey);

        log.info("周榜重置完成, prevWeekId={}, currentWeekId={}", prevWeekId, oldWeekId);
    }

    /**
     * 重置月榜（先持久化，成功后才删除 Redis key）
     */
    private void resetMonthLeaderboard() {
        // 1. 先持久化当前周期数据（持久化失败则中止删除）
        log.info("开始持久化当前月榜数据...");
        try {
            persistHandler.execute();
        } catch (Exception e) {
            log.error("月榜重置前持久化失败，中止删除 Redis 数据防止数据丢失", e);
            XxlJobHelper.handleFail("月榜持久化失败，中止重置: " + e.getMessage());
            return;
        }

        // 2. 计算旧的月 key（使用公共工具类正确处理跨年边界）
        int oldMonthId = WeekMonthUtils.computeMonthId();
        int prevMonthId = WeekMonthUtils.computePrevMonthId();

        String oldKey = RedisKey.LEADERBOARD_MONTH + prevMonthId;
        String currentKey = RedisKey.LEADERBOARD_MONTH + oldMonthId;

        // 3. 清理旧数据
        redisTemplate.delete(oldKey);
        redisTemplate.delete(currentKey);

        log.info("月榜重置完成, prevMonthId={}, currentMonthId={}", prevMonthId, oldMonthId);
    }

    private boolean isSunday(LocalDate date) {
        return date.getDayOfWeek() == DayOfWeek.SUNDAY;
    }

    private boolean isLastDayOfMonth(LocalDate date) {
        LocalDate lastDay = date.with(TemporalAdjusters.lastDayOfMonth());
        return date.equals(lastDay);
    }
}

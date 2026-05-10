package com.example.system.service;

import com.example.system.dto.UserStatsResp;

/**
 * 用户刷题统计服务接口
 */
public interface StatsService {

    /**
     * 获取用户刷题统计
     * <p>
     * 先从 Redis key=user:stats:{userId} 查询 Hash 缓存，
     * 未命中则查询 MySQL 数据汇总并回填缓存，TTL=30min。
     *
     * @param userId 用户 ID
     * @return 统计结果
     */
    UserStatsResp getUserStats(String userId);
}

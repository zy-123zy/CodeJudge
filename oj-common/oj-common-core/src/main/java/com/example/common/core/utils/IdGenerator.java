package com.example.common.core.utils;

import cn.hutool.core.lang.Snowflake;
import cn.hutool.core.util.IdUtil;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 分布式 ID 生成器（基于 Hutool 雪花算法）
 * <p>
 * workerId / datacenterId 可通过 Nacos / application.yml 配置，
 * 未注入时使用默认值 1/1。
 */
@Component
public final class IdGenerator {

    /** 默认雪花实例（Spring 未注入时 fallback） */
    private static volatile Snowflake snowflake = IdUtil.createSnowflake(1, 1);

    @Value("${snowflake.worker-id:1}")
    private long workerId;

    @Value("${snowflake.datacenter-id:1}")
    private long datacenterId;

    private IdGenerator() {
        // 工具类禁止实例化
    }

    @PostConstruct
    public void init() {
        snowflake = IdUtil.createSnowflake(workerId, datacenterId);
    }

    /**
     * 生成雪花 ID
     */
    public static long nextId() {
        return snowflake.nextId();
    }

    /**
     * 生成雪花 ID 字符串
     */
    public static String nextIdStr() {
        return snowflake.nextIdStr();
    }

    /**
     * 生成 UUID（去横线）
     */
    public static String fastUUID() {
        return IdUtil.fastSimpleUUID();
    }
}

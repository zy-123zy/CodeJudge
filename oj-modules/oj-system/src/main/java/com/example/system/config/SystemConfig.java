package com.example.system.config;

import com.alibaba.ttl.TransmittableThreadLocal;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * oj-system 模块配置：BCrypt 密码编码器 + TransmittableThreadLocal 上下文传递
 */
@Configuration
public class SystemConfig {

    /**
     * BCrypt 密码编码器 Bean
     */
    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * TransmittableThreadLocal：在线程池场景下传递 userId
     */
    @Bean
    public TransmittableThreadLocal<String> userIdThreadLocal() {
        return new TransmittableThreadLocal<>();
    }

    /**
     * TransmittableThreadLocal：在线程池场景下传递 requestId（链路追踪）
     */
    @Bean
    public TransmittableThreadLocal<String> requestIdThreadLocal() {
        return new TransmittableThreadLocal<>();
    }
}

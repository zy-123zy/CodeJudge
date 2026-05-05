package com.example.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Gateway 路由配置：定义后端微服务路由规则，使用 Nacos 服务发现 + lb:// 负载均衡
 */
@Configuration
public class RouteConfig {

    private static final String SYSTEM_SERVICE = "lb://oj-system";
    private static final String JUDGE_SERVICE = "lb://oj-judge";
    private static final String JOB_SERVICE = "lb://oj-job";

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                // oj-judge WebSocket 路由（判题结果实时推送，WebFlux 原生支持 ws 转发）
                .route("oj-judge-ws", r -> r
                        .path("/ws/**")
                        .filters(f -> f.stripPrefix(0))
                        .uri(JUDGE_SERVICE))
                // oj-judge 服务路由（具体路径优先匹配）
                .route("oj-judge", r -> r
                        .path("/api/judge/**")
                        .filters(f -> f.stripPrefix(0))
                        .uri(JUDGE_SERVICE))
                // oj-job 服务路由
                .route("oj-job", r -> r
                        .path("/api/job/**")
                        .filters(f -> f.stripPrefix(0))
                        .uri(JOB_SERVICE))
                // oj-system 服务路由（通配路由放最后，兜底匹配）
                .route("oj-system", r -> r
                        .path("/api/**")
                        .filters(f -> f.stripPrefix(0))
                        .uri(SYSTEM_SERVICE))
                .build();
    }
}

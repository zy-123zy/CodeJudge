package com.example.gateway.filter;

import com.example.common.core.constant.Constants;
import com.example.gateway.util.GatewayJwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 全局 JWT 鉴权过滤器
 * <p>
 * 校验 Authorization: Bearer <token>，调用 JwtUtil 验证与解析，
 * 提取 userId 和 role 添加到 X-User-Id / X-User-Role Header 转发到下游服务。
 * <p>
 * 公开路径（注册/登录/公开浏览/搜索/Swagger）跳过鉴权直接透传。
 */
@Component
public class AuthGlobalFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(AuthGlobalFilter.class);

    /** 精确匹配的公开路径（避免 startsWith 误匹配） */
    private static final Set<String> PUBLIC_EXACT_PATHS = new HashSet<>(Arrays.asList(
            "/api/system/user/login",
            "/api/system/user/register",
            "/api/system/problem/list",
            "/api/system/problem-list",
            "/api/system/leaderboard",
            "/doc.html"
    ));

    /** 前缀匹配的公开路径（仅用于需要路径参数的 REST 接口和 Swagger） */
    private static final List<String> PUBLIC_PATH_PREFIXES = Arrays.asList(
            "/api/system/problem/",
            "/api/system/search/",
            "/api/system/leaderboard",
            "/swagger-ui",
            "/v3/api-docs"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();

        // 检查是否为公开路径（跳过鉴权，直接透传）
        if (isPublicPath(path)) {
            log.debug("公开路径跳过鉴权: {}", path);
            return chain.filter(exchange);
        }

        // 获取 Authorization 头
        String authHeader = exchange.getRequest().getHeaders().getFirst(Constants.HEADER_AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith(Constants.TOKEN_PREFIX)) {
            log.warn("缺少或无效的 Authorization 头, path={}", path);
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }

        String token = authHeader.substring(Constants.TOKEN_PREFIX.length());

        // 验证 JWT Token
        try {
            String userId = GatewayJwtUtil.getUserId(token);
            String role = GatewayJwtUtil.getUserRole(token);

            if (userId == null || role == null) {
                log.warn("JWT Token 中缺少 userId 或 role, path={}", path);
                exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                return exchange.getResponse().setComplete();
            }

            // 提取 userId 和 role，添加到 Header 转发到下游服务
            ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                    .header(Constants.HEADER_USER_ID, userId)
                    .header(Constants.HEADER_USER_ROLE, role)
                    .build();

            log.debug("JWT 鉴权通过, userId={}, role={}, path={}", userId, role, path);
            return chain.filter(exchange.mutate().request(mutatedRequest).build());

        } catch (Exception e) {
            log.warn("JWT Token 验证失败, path={}, error={}", path, e.getMessage());
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }
    }

    /**
     * 判断路径是否在公开白名单中。
     * 先精确匹配，再前缀匹配，避免 startsWith 误匹配管理 API。
     */
    private boolean isPublicPath(String path) {
        // 精确匹配优先
        if (PUBLIC_EXACT_PATHS.contains(path)) {
            return true;
        }
        // 前缀匹配（仅用于需要路径参数的公开 GET 接口和 Swagger）
        return PUBLIC_PATH_PREFIXES.stream().anyMatch(path::startsWith);
    }

    @Override
    public int getOrder() {
        // 优先级较高（在链路追踪等基础设施过滤器之后）
        return -100;
    }
}

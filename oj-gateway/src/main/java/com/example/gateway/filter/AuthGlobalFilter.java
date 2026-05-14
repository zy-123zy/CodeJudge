package com.example.gateway.filter;

import com.example.common.core.constant.Constants;
import com.example.common.core.constant.RedisKey;
import com.example.gateway.util.GatewayJwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpMethod;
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

    @Autowired(required = false)
    private RedisTemplate<String, Object> redisTemplate;

    /** POST 公开路径（注册/登录） */
    private static final Set<String> PUBLIC_POST_EXACT_PATHS = new HashSet<>(Arrays.asList(
            "/api/user/login",
            "/api/user/register"
    ));

    /** GET 精确匹配的公开路径（避免 startsWith 误匹配） */
    private static final Set<String> PUBLIC_GET_EXACT_PATHS = new HashSet<>(Arrays.asList(
            "/api/problem/list",
            "/api/problem-list",
            "/api/problem-list/hot",
            "/api/leaderboard",
            "/api/leaderboard/week",
            "/api/leaderboard/month",
            "/api/tag/tags",
            "/doc.html"
    ));

    /**
     * 前缀匹配的公开路径（仅用于需要路径参数的公开 GET 接口和 Swagger）
     * 注意：内部接口 /api/internal/** 永远不放行（见 isPublicPath 显式拒绝）
     */
    private static final List<String> PUBLIC_PATH_PREFIXES = Arrays.asList(
            "/api/problem-list/",
            "/api/search/",
            "/api/leaderboard/problem-list/",
            "/swagger-ui",
            "/v3/api-docs",
            // WebSocket 握手放行：浏览器无法在 ws 握手时携带 Authorization 头，
            // 鉴权由 oj-judge 的 JudgeWebSocketHandler 在握手后通过首条消息 token 完成
            "/ws/"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        HttpMethod method = exchange.getRequest().getMethod();

        // 公开路径允许匿名访问；若携带合法 Token 则透传身份（可选登录场景）
        if (isPublicPath(path, method)) {
            ServerHttpRequest request = exchange.getRequest();
            String authHeader = request.getHeaders().getFirst(Constants.HEADER_AUTHORIZATION);
            if (authHeader != null && authHeader.startsWith(Constants.TOKEN_PREFIX)) {
                try {
                    String token = authHeader.substring(Constants.TOKEN_PREFIX.length());
                    String userId = GatewayJwtUtil.getUserId(token);
                    String role = GatewayJwtUtil.getUserRole(token);
                    if (userId != null && role != null) {
                        // 登录/注册即使携带旧 Token 也必须放行，否则旧端无法再次登录
                        boolean authPost = HttpMethod.POST.equals(method)
                                && PUBLIC_POST_EXACT_PATHS.contains(path);
                        if (!authPost && !isJwtVersionValid(userId, token)) {
                            log.warn("JWT session 版本不匹配，Token 已被登出失效, userId={}, path={}", userId, path);
                            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                            return exchange.getResponse().setComplete();
                        }
                        log.debug("公开路径携带合法 Token，透传身份, userId={}, path={}", userId, path);
                        ServerHttpRequest mutatedRequest = request.mutate()
                                .headers(headers -> {
                                    headers.remove(Constants.HEADER_USER_ID);
                                    headers.remove(Constants.HEADER_USER_ROLE);
                                })
                                .header(Constants.HEADER_USER_ID, userId)
                                .header(Constants.HEADER_USER_ROLE, role)
                                .build();
                        return chain.filter(exchange.mutate().request(mutatedRequest).build());
                    }
                } catch (Exception e) {
                    log.debug("公开路径可选 Token 校验失败，按匿名处理, path={}, error={}", path, e.getMessage());
                }
            }

            // 匿名或 Token 无效：移除伪造的身份头后透传
            log.debug("公开路径匿名访问: {}", path);
            ServerHttpRequest strippedRequest = request.mutate()
                    .headers(headers -> {
                        headers.remove(Constants.HEADER_USER_ID);
                        headers.remove(Constants.HEADER_USER_ROLE);
                    })
                    .build();
            return chain.filter(exchange.mutate().request(strippedRequest).build());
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

            // 校验 JWT session 版本号：与 Redis 中比对，实现登出使旧 Token 立即失效
            if (!isJwtVersionValid(userId, token)) {
                log.warn("JWT session 版本不匹配，Token 已被登出失效, userId={}, path={}", userId, path);
                exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                return exchange.getResponse().setComplete();
            }

            // 提取 userId 和 role，覆盖客户端伪造的身份头后转发到下游服务
            ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                    .headers(headers -> {
                        headers.remove(Constants.HEADER_USER_ID);
                        headers.remove(Constants.HEADER_USER_ROLE);
                    })
                    .header(Constants.HEADER_USER_ID, userId)
                    .header(Constants.HEADER_USER_ROLE, role)
                    .build();

            log.debug("JWT 鉴权通过, userId={}, role={}, path={}", userId, role, path);
            return chain.filter(exchange.mutate().request(mutatedRequest).build());

        } catch (Exception e) {
            log.warn("JWT Token 验证失败, path={}, exceptionType={}, error={}",
                    path, e.getClass().getSimpleName(), e.getMessage());
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }
    }

    /**
     * 判断路径是否在公开白名单中。
     * <ul>
     *   <li>内部接口 /api/internal/** 永远不放行，强制鉴权</li>
     *   <li>题目详情 GET /api/problem/{id} 公开，但题目的写/管理接口需鉴权</li>
     *   <li>其余先精确匹配，再前缀匹配，避免 startsWith 误匹配管理 API</li>
     * </ul>
     */
    private boolean isPublicPath(String path, HttpMethod method) {
        // 内部接口强制鉴权，绝不放行（含测试用例等敏感数据）
        if (path.startsWith("/api/internal/")) {
            return false;
        }
        // 登录/注册为 POST 公开接口
        if (HttpMethod.POST.equals(method) && PUBLIC_POST_EXACT_PATHS.contains(path)) {
            return true;
        }
        // 其余公开接口仅允许 GET，避免前缀把收藏/管理等写接口误放行
        if (!HttpMethod.GET.equals(method)) {
            return false;
        }
        if (PUBLIC_GET_EXACT_PATHS.contains(path)) {
            return true;
        }
        // 题目详情 GET 公开：/api/problem/{id}（仅单段路径参数，不含子资源/写操作）
        // 例如 /api/problem/PROB_001 放行，但 /api/problem/PROB_001/test-cases 不放行
        if (isPublicProblemDetailPath(path)) {
            return true;
        }
        // 前缀匹配（仅用于需要路径参数的公开 GET 接口和 Swagger）
        return PUBLIC_PATH_PREFIXES.stream().anyMatch(path::startsWith);
    }

    /**
     * 判断是否为公开的题目详情路径：/api/problem/{id}（单段 ID，无子路径）
     */
    private boolean isPublicProblemDetailPath(String path) {
        if (!path.startsWith("/api/problem/")) {
            return false;
        }
        String suffix = path.substring("/api/problem/".length());
        // 仅允许单段路径参数（如 PROB_001），排除 test-cases / judge / {id}/detail 等子资源
        return !suffix.isEmpty() && !suffix.contains("/");
    }

    /**
     * 校验 JWT session 版本：对比 Token 中的 jwtVersion 与 Redis 中存储的版本。
     * <p>
     * Redis key: jwt:session:version:{userId}<br>
     * 未在 Redis 中找到版本记录时视为有效（下行宽容，避免 Redis 故障导致全站不可用）。<br>
     * Redis 中存在版本记录时，必须严格匹配，否则 Token 视为已被登出作废。
     */
    private boolean isJwtVersionValid(String userId, String token) {
        if (redisTemplate == null) {
            // 无 Redis 连接时不做版本校验，避免网关拒绝所有请求
            return true;
        }
        try {
            String jwtVersion = GatewayJwtUtil.getJwtVersion(token);
            if (jwtVersion == null) {
                // Token 中没有 jwtVersion 声明（可能是旧版 Token），容许通过
                return true;
            }
            Object stored = redisTemplate.opsForValue().get(RedisKey.jwtSessionVersionKey(userId));
            if (stored == null) {
                // 未设置过 session 版本（未登出过），一律通过
                return true;
            }
            return jwtVersion.equals(stored.toString());
        } catch (Exception e) {
            // Redis 异常时下行宽容，避免 Redis 故障导致全站不可用
            log.warn("校验 JWT session 版本时 Redis 异常，默认放行, userId={}, error={}", userId, e.getMessage());
            return true;
        }
    }

    @Override
    public int getOrder() {
        // 优先级较高（在链路追踪等基础设施过滤器之后）
        return -100;
    }
}

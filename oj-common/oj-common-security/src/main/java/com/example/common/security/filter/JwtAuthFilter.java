package com.example.common.security.filter;

import com.example.common.core.constant.Constants;
import com.example.common.security.util.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 认证过滤器：解析 Authorization 头中的 Bearer Token，设置 SecurityContext 并注入 X-User-Id / X-User-Role 请求头
 */
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthFilter.class);

    @org.springframework.beans.factory.annotation.Autowired
    private org.springframework.data.redis.core.RedisTemplate<String, Object> redisTemplate;

    private boolean isSessionCurrent(String userId, String version) {
        try {
            Object stored = redisTemplate.opsForValue().get(
                    com.example.common.core.constant.RedisKey.jwtSessionVersionKey(userId));
            return version != null && version.equals(stored);
        } catch (org.springframework.dao.DataAccessException e) {
            // JWT 已通过验签和过期校验；Redis 故障时暂时跳过会话版本检查。
            log.warn("Redis 会话校验失败，降级放行已验证的 JWT, userId={}", userId, e);
            return true;
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        // 如果 InternalTokenFilter 已经设置了鉴权（微服务间 Feign 调用），跳过 JWT 校验
//        if (SecurityContextHolder.getContext().getAuthentication() != null) {
//            filterChain.doFilter(request, response);
//            return;
//        }

        String authHeader = request.getHeader(Constants.HEADER_AUTHORIZATION);
        HttpServletRequest requestToUse = new HeaderInjectingRequestWrapper(request, null, null);

        if (authHeader != null && authHeader.startsWith(Constants.TOKEN_PREFIX)) {
            String token = authHeader.substring(Constants.TOKEN_PREFIX.length());

            try {
                Claims claims = JwtUtil.parseToken(token);
                String userId = (String) claims.get(Constants.HEADER_USER_ID.toLowerCase().replace("-", "_"));
                String role = (String) claims.get(Constants.HEADER_USER_ROLE.toLowerCase().replace("-", "_"));

                if (userId != null && role != null && isSessionCurrent(userId, claims.get(JwtUtil.CLAIM_JWT_VERSION, String.class))) {
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    userId, null,
                                    Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + role)));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                    log.debug("JWT 认证成功, userId={}, role={}", userId, role);

                    // 注入 X-User-Id / X-User-Role 请求头，与网关行为保持一致
                    requestToUse = new HeaderInjectingRequestWrapper(request, userId, role);
                }
            } catch (Exception e) {
                log.warn("JWT Token 解析失败: {}", e.getMessage());
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(requestToUse, response);
    }

    /**
     * HTTP 请求包装器：允许注入自定义请求头，兼顾问关转发和直连场景
     */
    private static class HeaderInjectingRequestWrapper extends HttpServletRequestWrapper {

        private final Map<String, String> customHeaders = new HashMap<>();

        HeaderInjectingRequestWrapper(HttpServletRequest request, String userId, String role) {
            super(request);
            customHeaders.put(Constants.HEADER_USER_ID, userId);
            customHeaders.put(Constants.HEADER_USER_ROLE, role);
        }

        @Override
        public java.util.Enumeration<String> getHeaders(String name) {
            if (customHeaders.keySet().stream().anyMatch(key -> key.equalsIgnoreCase(name))
                    || Constants.HEADER_INTERNAL_TOKEN.equalsIgnoreCase(name)) {
                String value = getHeader(name);
                return value == null ? Collections.emptyEnumeration()
                        : Collections.enumeration(Collections.singletonList(value));
            }
            return super.getHeaders(name);
        }

        @Override
        public java.util.Enumeration<String> getHeaderNames() {
            java.util.List<String> names = Collections.list(super.getHeaderNames());
            names.removeIf(name -> Constants.HEADER_INTERNAL_TOKEN.equalsIgnoreCase(name)
                    || customHeaders.keySet().stream().anyMatch(key -> key.equalsIgnoreCase(name)));
            customHeaders.forEach((name, value) -> {
                if (value != null) names.add(name);
            });
            return Collections.enumeration(names);
        }

        @Override
        public String getHeader(String name) {
            for (Map.Entry<String, String> entry : customHeaders.entrySet()) {
                if (entry.getKey().equalsIgnoreCase(name)) {
                    return entry.getValue();
                }
            }
            if (Constants.HEADER_INTERNAL_TOKEN.equalsIgnoreCase(name)) {
                return null;
            }
            return super.getHeader(name);
        }
    }
}

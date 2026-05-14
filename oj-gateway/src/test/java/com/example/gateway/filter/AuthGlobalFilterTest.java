package com.example.gateway.filter;

import com.example.common.core.constant.Constants;
import com.example.common.core.constant.RedisKey;
import com.example.gateway.util.GatewayJwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * 网关全局鉴权过滤器测试
 * <p>
 * 覆盖：JWT 生成/验证/过期、公开路径按方法放行、伪造身份头剥离、
 * 有效 Token 注入 X-User-Id / X-User-Role、非公开写接口强制鉴权。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.nacos.config.enabled=false",
        "jwt.secret=test-secret-key-for-gateway-unit-test-64bytes-long!",
        "spring.main.web-application-type=reactive"
})
class AuthGlobalFilterTest {

    @Autowired
    private AuthGlobalFilter authGlobalFilter;

    @BeforeEach
    void disableRedisVersionCheck() throws Exception {
        // 单元测试不连 Redis，将可选的 RedisTemplate 置空，走无 Redis 的放行分支
        Field field = AuthGlobalFilter.class.getDeclaredField("redisTemplate");
        field.setAccessible(true);
        field.set(authGlobalFilter, null);
    }

    @Test
    void testPublicGetDetailWithTokenInjectsIdentity() {
        String token = GatewayJwtUtil.generateToken("USER_REAL", "user");
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/problem-list/PROBLIST_001")
                        .header(Constants.HEADER_AUTHORIZATION, "Bearer " + token)
                        .header(Constants.HEADER_USER_ID, "USER_FAKE")
                        .header(Constants.HEADER_USER_ROLE, "admin")
                        .build());

        List<ServerWebExchange> downstream = new ArrayList<>();
        authGlobalFilter.filter(exchange, capture(downstream)).block();

        assertNull(exchange.getResponse().getStatusCode());
        assertEquals(1, downstream.size());
        assertEquals("USER_REAL", downstream.get(0).getRequest().getHeaders().getFirst(Constants.HEADER_USER_ID));
        assertEquals("user", downstream.get(0).getRequest().getHeaders().getFirst(Constants.HEADER_USER_ROLE));
        assertEquals("Bearer " + token,
                downstream.get(0).getRequest().getHeaders().getFirst(Constants.HEADER_AUTHORIZATION));
    }

    @Test
    void testPublicGetDetailWithoutTokenStripsSpoofedHeaders() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/problem-list/PROBLIST_001")
                        .header(Constants.HEADER_USER_ID, "USER_FAKE")
                        .header(Constants.HEADER_USER_ROLE, "admin")
                        .build());

        List<ServerWebExchange> downstream = new ArrayList<>();
        authGlobalFilter.filter(exchange, capture(downstream)).block();

        assertNull(exchange.getResponse().getStatusCode());
        assertEquals(1, downstream.size());
        assertNull(downstream.get(0).getRequest().getHeaders().getFirst(Constants.HEADER_USER_ID));
        assertNull(downstream.get(0).getRequest().getHeaders().getFirst(Constants.HEADER_USER_ROLE));
    }

    @Test
    void testLoginWithoutTokenPassesThrough() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/user/login").build());

        List<ServerWebExchange> downstream = new ArrayList<>();
        authGlobalFilter.filter(exchange, capture(downstream)).block();

        assertNull(exchange.getResponse().getStatusCode());
        assertEquals(1, downstream.size());
    }

    @Test
    void testPostFavoriteWithoutTokenRejected() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/problem-list/PROBLIST_001/favorite").build());

        List<ServerWebExchange> downstream = new ArrayList<>();
        authGlobalFilter.filter(exchange, capture(downstream)).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
        assertTrue(downstream.isEmpty());
    }

    @Test
    void testPostFavoriteWithTokenInjectsIdentityAndOverridesSpoofedHeaders() {
        String token = GatewayJwtUtil.generateToken("USER_001", "admin");
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/problem-list/PROBLIST_001/favorite")
                        .header(Constants.HEADER_AUTHORIZATION, "Bearer " + token)
                        .header(Constants.HEADER_USER_ID, "USER_FAKE")
                        .header(Constants.HEADER_USER_ROLE, "user")
                        .build());

        List<ServerWebExchange> downstream = new ArrayList<>();
        authGlobalFilter.filter(exchange, capture(downstream)).block();

        assertNull(exchange.getResponse().getStatusCode());
        assertEquals(1, downstream.size());
        assertEquals("USER_001", downstream.get(0).getRequest().getHeaders().getFirst(Constants.HEADER_USER_ID));
        assertEquals("admin", downstream.get(0).getRequest().getHeaders().getFirst(Constants.HEADER_USER_ROLE));
    }

    @Test
    void testCurrentSessionVersionAccepted() throws Exception {
        String userId = "USER_001";
        String token = GatewayJwtUtil.generateToken(userId, "user");

        RedisTemplate<String, Object> redisTemplate = mock(RedisTemplate.class);
        ValueOperations<String, Object> valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(RedisKey.jwtSessionVersionKey(userId)))
                .thenReturn(GatewayJwtUtil.getJwtVersion(token));
        injectRedisTemplate(redisTemplate);

        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/problem-list/PROBLIST_001/favorite")
                        .header(Constants.HEADER_AUTHORIZATION, "Bearer " + token)
                        .build());

        List<ServerWebExchange> downstream = new ArrayList<>();
        authGlobalFilter.filter(exchange, capture(downstream)).block();

        assertNull(exchange.getResponse().getStatusCode());
        assertEquals(1, downstream.size());
    }

    @Test
    void testOldSessionVersionRejectedAfterReLogin() throws Exception {
        String userId = "USER_001";
        String oldToken = GatewayJwtUtil.generateToken(userId, "user");
        String newToken = GatewayJwtUtil.generateToken(userId, "user");

        RedisTemplate<String, Object> redisTemplate = mock(RedisTemplate.class);
        ValueOperations<String, Object> valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(RedisKey.jwtSessionVersionKey(userId)))
                .thenReturn(GatewayJwtUtil.getJwtVersion(newToken));
        injectRedisTemplate(redisTemplate);

        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/problem-list/PROBLIST_001/favorite")
                        .header(Constants.HEADER_AUTHORIZATION, "Bearer " + oldToken)
                        .build());

        List<ServerWebExchange> downstream = new ArrayList<>();
        authGlobalFilter.filter(exchange, capture(downstream)).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
        assertTrue(downstream.isEmpty());
    }

    @Test
    void testPublicGetWithStaleTokenRejected() throws Exception {
        String userId = "USER_001";
        String oldToken = GatewayJwtUtil.generateToken(userId, "user");
        String newToken = GatewayJwtUtil.generateToken(userId, "user");

        RedisTemplate<String, Object> redisTemplate = mock(RedisTemplate.class);
        ValueOperations<String, Object> valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(RedisKey.jwtSessionVersionKey(userId)))
                .thenReturn(GatewayJwtUtil.getJwtVersion(newToken));
        injectRedisTemplate(redisTemplate);

        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/problem-list/hot")
                        .header(Constants.HEADER_AUTHORIZATION, "Bearer " + oldToken)
                        .build());

        List<ServerWebExchange> downstream = new ArrayList<>();
        authGlobalFilter.filter(exchange, capture(downstream)).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
        assertTrue(downstream.isEmpty());
    }

    @Test
    void testLoginPostWithStaleTokenStillPasses() throws Exception {
        String userId = "USER_001";
        String oldToken = GatewayJwtUtil.generateToken(userId, "user");
        String newToken = GatewayJwtUtil.generateToken(userId, "user");

        RedisTemplate<String, Object> redisTemplate = mock(RedisTemplate.class);
        ValueOperations<String, Object> valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(RedisKey.jwtSessionVersionKey(userId)))
                .thenReturn(GatewayJwtUtil.getJwtVersion(newToken));
        injectRedisTemplate(redisTemplate);

        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/user/login")
                        .header(Constants.HEADER_AUTHORIZATION, "Bearer " + oldToken)
                        .build());

        List<ServerWebExchange> downstream = new ArrayList<>();
        authGlobalFilter.filter(exchange, capture(downstream)).block();

        assertNull(exchange.getResponse().getStatusCode());
        assertEquals(1, downstream.size());
    }

    @Test
    void testPostProblemListCreateRequiresAuth() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/problem-list").build());

        List<ServerWebExchange> downstream = new ArrayList<>();
        authGlobalFilter.filter(exchange, capture(downstream)).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
        assertTrue(downstream.isEmpty());
    }

    @Test
    void testProblemPutRequiresAuth() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.put("/api/problem/PROB_001").build());

        List<ServerWebExchange> downstream = new ArrayList<>();
        authGlobalFilter.filter(exchange, capture(downstream)).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
        assertTrue(downstream.isEmpty());
    }

    @Test
    void testJwtTokenGenerateAndParse() {
        String userId = "USER_007";
        String role = "user";
        String token = GatewayJwtUtil.generateToken(userId, role);

        assertNotNull(token);
        assertEquals(userId, GatewayJwtUtil.getUserId(token));
        assertEquals(role, GatewayJwtUtil.getUserRole(token));
    }

    @Test
    void testExpiredTokenShouldFail() throws InterruptedException {
        String token = GatewayJwtUtil.generateToken("USER_002", "user", 1L);
        assertNotNull(token);

        Thread.sleep(10);

        assertTrue(GatewayJwtUtil.isExpired(token), "Token 应该已过期");
    }

    @Test
    void testInvalidTokenShouldFailValidation() {
        String invalidToken = "this.is.an.invalid.token";
        assertFalse(GatewayJwtUtil.validateToken(invalidToken), "无效 Token 应该验证失败");
    }

    @Test
    void testAdminTokenHasCorrectRole() {
        String token = GatewayJwtUtil.generateToken("USER_999", "admin");
        assertEquals("admin", GatewayJwtUtil.getUserRole(token), "管理员 Token 应包含 admin 角色");
    }

    @Test
    void testAuthGlobalFilterComponentLoaded() {
        assertNotNull(authGlobalFilter, "AuthGlobalFilter 应该被 Spring 容器加载");
        assertEquals(-100, authGlobalFilter.getOrder(), "过滤器优先级应为 -100");
    }

    private GatewayFilterChain capture(List<ServerWebExchange> downstream) {
        return exchange -> {
            downstream.add(exchange);
            return Mono.empty();
        };
    }

    private void injectRedisTemplate(RedisTemplate<String, Object> redisTemplate) throws Exception {
        Field field = AuthGlobalFilter.class.getDeclaredField("redisTemplate");
        field.setAccessible(true);
        field.set(authGlobalFilter, redisTemplate);
    }
}

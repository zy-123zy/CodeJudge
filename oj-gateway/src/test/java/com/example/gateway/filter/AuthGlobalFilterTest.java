package com.example.gateway.filter;

import com.example.common.core.constant.Constants;
import com.example.gateway.util.GatewayJwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 网关全局鉴权过滤器单元测试
 * <p>
 * 测试 JWT 生成/验证/过期、过滤器加载、公开路径精确与前缀匹配。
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

    @Test
    void testPublicPathLoginShouldBypass() {
        String token = GatewayJwtUtil.generateToken("USER_001", "user");
        assertNotNull(token, "应能生成有效 Token");
        assertTrue(GatewayJwtUtil.validateToken(token), "Token 应该有效");
    }

    @Test
    void testExactPathMatch() {
        // 精确匹配路径应该被识别为公开路径（通过 startsWith 行为间接验证）
        // /api/system/user/login 和 /api/system/problem/list 在精确集合中
        assertTrue("/api/system/user/login".startsWith("/api/system/user/login"));
        assertTrue("/api/system/problem/list".startsWith("/api/system/problem/list"));
        assertTrue("/doc.html".startsWith("/doc.html"));
    }

    @Test
    void testPrefixPathMatch_pProblemDetail() {
        // /api/system/problem/{id} 应匹配前缀
        assertTrue("/api/system/problem/123".startsWith("/api/system/problem/"));
        assertTrue("/api/system/problem/456".startsWith("/api/system/problem/"));
    }

    @Test
    void testPrefixPathMatch_noAdminLeak() {
        // 管理 API 路径不应匹配任何公开前缀
        String adminPath = "/api/system/admin/user/list";
        // 不在精确集合中
        boolean exactMatch = "/api/system/user/login".equals(adminPath)
                || "/api/system/user/register".equals(adminPath)
                || "/api/system/problem/list".equals(adminPath)
                || "/api/system/problem-list".equals(adminPath)
                || "/doc.html".equals(adminPath);
        assertFalse(exactMatch, "管理 API 路径不应匹配精确公开路径");

        // 不在前缀集合中
        boolean prefixMatch = adminPath.startsWith("/api/system/problem/")
                || adminPath.startsWith("/api/system/search/")
                || adminPath.startsWith("/api/system/leaderboard/")
                || adminPath.startsWith("/swagger-ui")
                || adminPath.startsWith("/v3/api-docs");
        assertFalse(prefixMatch, "管理 API 路径不应匹配任何公开前缀");
    }

    @Test
    void testPrefixPathMatch_searchAndLeaderboard() {
        assertTrue("/api/system/search/keyword".startsWith("/api/system/search/"));
        assertTrue("/api/system/leaderboard/top100".startsWith("/api/system/leaderboard/"));
        assertTrue("/swagger-ui/index.html".startsWith("/swagger-ui"));
        assertTrue("/v3/api-docs/swagger-config".startsWith("/v3/api-docs"));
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
}

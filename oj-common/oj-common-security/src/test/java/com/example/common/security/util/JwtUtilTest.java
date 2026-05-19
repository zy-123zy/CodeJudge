package com.example.common.security.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/**
 * JWT 工具类单元测试
 */
class JwtUtilTest {

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(JwtUtil.class, "secretKey",
                Keys.hmacShaKeyFor("test-jwt-secret-key-for-unit-testing-must-be-64bytes-long!!"
                        .getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void testGenerateToken() {
        String token = JwtUtil.generateToken("1001", "user");
        assertNotNull(token);
        assertFalse(token.isEmpty());
    }

    @Test
    void testParseToken() {
        String token = JwtUtil.generateToken("1001", "user");
        Claims claims = JwtUtil.parseToken(token);

        assertEquals("1001", claims.get("x_user_id"));
        assertEquals("user", claims.get("x_user_role"));
    }

    @Test
    void testGetUserId() {
        String token = JwtUtil.generateToken("9999", "admin");
        assertEquals("9999", JwtUtil.getUserId(token));
    }

    @Test
    void testGetUserRole() {
        String token = JwtUtil.generateToken("1001", "admin");
        assertEquals("admin", JwtUtil.getUserRole(token));
    }

    @Test
    void testGetJwtVersion() {
        String token1 = JwtUtil.generateToken("1001", "user");
        String token2 = JwtUtil.generateToken("1001", "user");

        assertNotNull(JwtUtil.getJwtVersion(token1));
        assertNotNull(JwtUtil.getJwtVersion(token2));
        assertNotEquals(JwtUtil.getJwtVersion(token1), JwtUtil.getJwtVersion(token2));
    }

    @Test
    void testValidateTokenValid() {
        String token = JwtUtil.generateToken("1001", "user");
        assertTrue(JwtUtil.validateToken(token));
    }

    @Test
    void testValidateTokenInvalid() {
        assertFalse(JwtUtil.validateToken("invalid.token.here"));
        assertFalse(JwtUtil.validateToken(""));
        assertFalse(JwtUtil.validateToken(null));
    }

    @Test
    void testTokenNotExpired() {
        String token = JwtUtil.generateToken("1001", "user", 3600000);
        assertFalse(JwtUtil.isExpired(token));
    }

    @Test
    void testTokenExpired() {
        // 生成一个已经过期的 Token（有效期 1ms）
        String token = JwtUtil.generateToken("1001", "user", 1);
        try {
            Thread.sleep(10);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        assertTrue(JwtUtil.isExpired(token));
    }

    @Test
    void testExpiredTokenThrowsException() {
        String token = JwtUtil.generateToken("1001", "user", 1);
        try {
            Thread.sleep(10);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        assertThrows(ExpiredJwtException.class, () -> JwtUtil.parseToken(token));
    }

    @Test
    void testTokenContainsIssuedAt() {
        String token = JwtUtil.generateToken("1001", "user");
        Claims claims = JwtUtil.parseToken(token);
        assertNotNull(claims.getIssuedAt());
    }

    @Test
    void testTokenContainsExpiration() {
        String token = JwtUtil.generateToken("1001", "user");
        Claims claims = JwtUtil.parseToken(token);
        assertNotNull(claims.getExpiration());
        assertTrue(claims.getExpiration().after(claims.getIssuedAt()));
    }

    @Test
    void testCustomExpiration() {
        long customExp = 60000L; // 1 分钟
        String token = JwtUtil.generateToken("1001", "user", customExp);
        Claims claims = JwtUtil.parseToken(token);
        long diff = claims.getExpiration().getTime() - claims.getIssuedAt().getTime();
        assertEquals(customExp, diff);
    }

    @Test
    void testTokenWithAdminRole() {
        String token = JwtUtil.generateToken("2001", "admin");
        assertEquals("2001", JwtUtil.getUserId(token));
        assertEquals("admin", JwtUtil.getUserRole(token));
    }

    @Test
    void testDifferentUsersGenerateDifferentTokens() {
        String token1 = JwtUtil.generateToken("1001", "user");
        String token2 = JwtUtil.generateToken("2002", "admin");
        assertNotEquals(token1, token2);
    }
}

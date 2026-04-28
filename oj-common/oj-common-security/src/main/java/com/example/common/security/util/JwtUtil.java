package com.example.common.security.util;

import com.example.common.core.constant.Constants;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 工具类：生成 Token、解析 Token、验证签名与过期
 * <p>
 * 密钥通过 @Value("${jwt.secret}") 从配置（Nacos/application.yml）注入，
 * 未注入时使用内置默认密钥用于测试。
 */
@Component
public final class JwtUtil {

    /** Token 默认有效期 24 小时（毫秒） */
    private static final long DEFAULT_EXPIRATION = 24 * 60 * 60 * 1000L;

    /** 内置默认密钥（仅用于测试 / 未注入 fallback，64 字符） */
    private static final String DEFAULT_SECRET = "h-oj-jwt-secret-key-2024-summer-campus-recruitment-platform-64B";

    /** HMAC 签名密钥（volatile 保证 @Value setter 线程安全发布） */
    private static volatile SecretKey secretKey = Keys.hmacShaKeyFor(
            DEFAULT_SECRET.getBytes(StandardCharsets.UTF_8));

    private JwtUtil() {
    }

    /**
     * 从配置注入 JWT 密钥（覆盖默认值）
     */
    @Value("${jwt.secret:h-oj-jwt-secret-key-2024-summer-campus-recruitment-platform-64B}")
    public void setJwtSecret(String secret) {
        secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 生成 JWT Token
     *
     * @param userId 用户 ID
     * @param role   用户角色
     * @return JWT Token 字符串
     */
    public static String generateToken(String userId, String role) {
        return generateToken(userId, role, DEFAULT_EXPIRATION);
    }

    /**
     * 生成 JWT Token（自定义过期时间）
     *
     * @param userId     用户 ID
     * @param role       用户角色
     * @param expiration 有效期（毫秒）
     * @return JWT Token 字符串
     */
    public static String generateToken(String userId, String role, long expiration) {
        Map<String, Object> claims = new HashMap<>();
        claims.put(Constants.HEADER_USER_ID.toLowerCase().replace("-", "_"), userId);
        claims.put(Constants.HEADER_USER_ROLE.toLowerCase().replace("-", "_"), role);

        Date now = new Date();
        Date expireAt = new Date(now.getTime() + expiration);

        return Jwts.builder()
                .claims(claims)
                .issuedAt(now)
                .expiration(expireAt)
                .signWith(secretKey)
                .compact();
    }

    /**
     * 解析 Token 返回 Claims
     *
     * @param token JWT Token
     * @return Claims
     * @throws ExpiredJwtException            Token 已过期
     * @throws io.jsonwebtoken.security.SecurityException 签名无效
     */
    public static Claims parseToken(String token) {
        Jws<Claims> jws = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token);
        return jws.getPayload();
    }

    /**
     * 从 Token 中获取用户 ID
     */
    public static String getUserId(String token) {
        Claims claims = parseToken(token);
        return (String) claims.get(Constants.HEADER_USER_ID.toLowerCase().replace("-", "_"));
    }

    /**
     * 从 Token 中获取用户角色
     */
    public static String getUserRole(String token) {
        Claims claims = parseToken(token);
        return (String) claims.get(Constants.HEADER_USER_ROLE.toLowerCase().replace("-", "_"));
    }

    /**
     * 验证 Token 是否有效（不抛异常即有效）
     *
     * @param token JWT Token
     * @return true 有效，false 无效
     */
    public static boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 检查 Token 是否已过期
     *
     * @param token JWT Token
     * @return true 已过期
     */
    public static boolean isExpired(String token) {
        try {
            Claims claims = parseToken(token);
            return claims.getExpiration().before(new Date());
        } catch (ExpiredJwtException e) {
            return true;
        }
    }
}

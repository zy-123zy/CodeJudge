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
import java.util.UUID;

/**
 * JWT 工具类：生成 Token、解析 Token、验证签名与过期
 * <p>
 * 密钥通过 @Value("${jwt.secret}") 从配置（Nacos/application.yml）注入。
 * <b>必须显式配置 jwt.secret</b>，未配置或为空时启动直接失败（fail-fast），
 * 杜绝使用公开默认密钥导致 Token 可被伪造的安全风险。
 * 单元测试可通过反射调用 {@link #setJwtSecret} 注入测试密钥。
 */
@Component
public final class JwtUtil {

    /** Token 默认有效期 24 小时（毫秒） */
    private static final long DEFAULT_EXPIRATION = 24 * 60 * 60 * 1000L;

    /** JWT session 版本声明名，用于登出/单端登录时失效旧 Token */
    private static final String CLAIM_JWT_VERSION = "jwt_version";

    /** HMAC 签名密钥（volatile 保证 @Value setter 线程安全发布；未注入前为 null） */
    private static volatile SecretKey secretKey = null;

    private JwtUtil() {
    }

    /**
     * 从配置注入 JWT 密钥。未配置或空字符串时抛异常，阻止应用以弱/默认密钥启动。
     */
    @Value("${jwt.secret:}")
    public void setJwtSecret(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "jwt.secret 未配置：必须通过 Nacos/环境变量显式提供 JWT 密钥，禁止使用默认密钥");
        }
        secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 获取已初始化的密钥，未注入则抛异常（fail-fast）。
     */
    private static SecretKey requireSecretKey() {
        SecretKey key = secretKey;
        if (key == null) {
            throw new IllegalStateException(
                    "JWT 密钥尚未初始化：请配置 jwt.secret（单元测试可通过反射 setJwtSecret 注入）");
        }
        return key;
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
        // JWT session 版本：用于登出时失效旧 Token（网关校验时对比 Redis 版本）
        claims.put(CLAIM_JWT_VERSION, UUID.randomUUID().toString());

        Date now = new Date();
        Date expireAt = new Date(now.getTime() + expiration);

        return Jwts.builder()
                .claims(claims)
                .issuedAt(now)
                .expiration(expireAt)
                .signWith(requireSecretKey())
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
                .verifyWith(requireSecretKey())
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
     * 从 Token 中获取 JWT session 版本
     */
    public static String getJwtVersion(String token) {
        Claims claims = parseToken(token);
        return (String) claims.get(CLAIM_JWT_VERSION);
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
     * <p>
     * jjwt 在解析时已校验过期，过期会抛 {@link ExpiredJwtException}；
     * 签名无效等其它异常同样视为不可用，统一返回 true。
     *
     * @param token JWT Token
     * @return true 已过期或不可用
     */
    public static boolean isExpired(String token) {
        try {
            parseToken(token);
            return false;
        } catch (ExpiredJwtException e) {
            return true;
        } catch (Exception e) {
            // 签名无效、格式错误等：Token 不可用，视为已失效
            return true;
        }
    }
}

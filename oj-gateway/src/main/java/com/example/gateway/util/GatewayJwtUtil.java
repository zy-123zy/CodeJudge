package com.example.gateway.util;

import com.example.common.core.constant.Constants;
import io.jsonwebtoken.Claims;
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
 * Gateway 侧 JWT 工具类（WebFlux 友好，不依赖 Servlet 版 oj-common-security）
 * 密钥、claim 命名规则与 oj-common-security JwtUtil 保持一致，保证对称加解密。
 * <p>
 * <b>必须显式配置 jwt.secret</b>，未配置或为空时启动直接失败（fail-fast），
 * 避免使用公开默认密钥导致 Token 可被伪造。
 */
@Component
public final class GatewayJwtUtil {

    /** HMAC 签名密钥（volatile 保证 @Value setter 线程安全发布；未注入前为 null） */
    private static volatile SecretKey secretKey = null;

    private GatewayJwtUtil() {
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
            throw new IllegalStateException("JWT 密钥尚未初始化：请配置 jwt.secret");
        }
        return key;
    }

    private static Claims parseToken(String token) {
        Jws<Claims> jws = Jwts.parser()
                .verifyWith(requireSecretKey())
                .build()
                .parseSignedClaims(token);
        return jws.getPayload();
    }

    public static String getUserId(String token) {
        Claims claims = parseToken(token);
        return (String) claims.get(Constants.HEADER_USER_ID.toLowerCase().replace("-", "_"));
    }

    public static String getUserRole(String token) {
        Claims claims = parseToken(token);
        return (String) claims.get(Constants.HEADER_USER_ROLE.toLowerCase().replace("-", "_"));
    }

    public static boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 从 Token 中获取 JWT session 版本号（用于网关端与 Redis 比对，实现登出）
     */
    public static String getJwtVersion(String token) {
        Claims claims = parseToken(token);
        return (String) claims.get("jwt_version");
    }

    /**
     * 生成 JWT Token（测试及内部工具使用）
     */
    public static String generateToken(String userId, String role) {
        return generateToken(userId, role, 720L * 60 * 1000);
    }

    /**
     * 生成 JWT Token（自定义过期时间）
     */
    public static String generateToken(String userId, String role, long expiration) {
        Map<String, Object> claims = new HashMap<>();
        claims.put(Constants.HEADER_USER_ID.toLowerCase().replace("-", "_"), userId);
        claims.put(Constants.HEADER_USER_ROLE.toLowerCase().replace("-", "_"), role);
        claims.put("jwt_version", UUID.randomUUID().toString());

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
     * 判断 Token 是否已过期
     */
    public static boolean isExpired(String token) {
        try {
            Claims claims = parseToken(token);
            return claims.getExpiration() == null || claims.getExpiration().before(new Date());
        } catch (Exception e) {
            return true;
        }
    }
}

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

/**
 * Gateway 侧 JWT 工具类（WebFlux 友好，不依赖 Servlet 版 oj-common-security）
 * 密钥、claim 命名规则与 oj-common-security JwtUtil 保持一致，保证对称加解密。
 */
@Component
public final class GatewayJwtUtil {

    private static final String DEFAULT_SECRET = "h-oj-jwt-secret-key-2024-summer-campus-recruitment-platform-64B";

    private static volatile SecretKey secretKey = Keys.hmacShaKeyFor(
            DEFAULT_SECRET.getBytes(StandardCharsets.UTF_8));

    private GatewayJwtUtil() {
    }

    @Value("${jwt.secret:h-oj-jwt-secret-key-2024-summer-campus-recruitment-platform-64B}")
    public void setJwtSecret(String secret) {
        secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    private static Claims parseToken(String token) {
        Jws<Claims> jws = Jwts.parser()
                .verifyWith(secretKey)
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
}

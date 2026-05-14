package com.example.common.security.config;

import com.example.common.security.filter.InternalTokenFilter;
import com.example.common.security.filter.JwtAuthFilter;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.SecurityContextHolderFilter;

/**
 * Spring Security 全局安全配置
 * <p>
 * 注册 JwtAuthFilter / InternalTokenFilter，配置公开路径白名单，禁用 CSRF 和表单登录，使用无状态会话。
 * <p>
 * 注意：必须通过 @AutoConfigureBefore 确保本配置在 Spring Boot 默认 SecurityAutoConfiguration 之前加载，
 * 否则默认的 SecurityFilterChain（带 @ConditionalOnMissingBean）会先创建，导致自定义的 InternalTokenFilter
 * 和 /api/internal/** 放行规则不生效，微服务间 Feign 调用会收到 403。
 */
@AutoConfiguration(before = SecurityAutoConfiguration.class)
@EnableWebSecurity
public class SecurityConfig {

    /** 无需认证的公开路径（登录/注册，POST） */
    private static final String[] AUTH_PUBLIC_PATHS = {
            "/api/user/login",
            "/api/user/register",
    };

    /** 无需认证的公开浏览路径（仅 GET） */
    private static final String[] GET_PUBLIC_PATHS = {
            // 题目浏览
            "/api/problem/list",
            "/api/problem/*",
            // WebSocket 握手放行（浏览器 ws 无法携带 Authorization 头，
            // 鉴权在握手后由业务 Handler 通过首条消息完成）
            "/ws/**",
            // 题单浏览
            "/api/problem-list",
            "/api/problem-list/*",
            // 排行榜
            "/api/leaderboard",
            "/api/leaderboard/week",
            "/api/leaderboard/month",
            "/api/leaderboard/problem-list/*",
            // 搜索
            "/api/search/**",
            // 标签树
            "/api/tag/tags",
            // Swagger
            "/swagger-ui/**",
            "/v3/api-docs/**",
            "/doc.html",
            "/webjars/**",
    };

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthFilter jwtAuthFilter) throws Exception {
        http
                // 禁用 CSRF（API 使用 JWT Token，不依赖 Cookie）
                .csrf(AbstractHttpConfigurer::disable)
                // 无状态会话（不创建 HttpSession）
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 禁用表单登录和 HTTP Basic
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                // 公开路径
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(AUTH_PUBLIC_PATHS).permitAll()
                        .requestMatchers(HttpMethod.GET, GET_PUBLIC_PATHS).permitAll()
                        // 内部接口需内部 Token 鉴权（微服务间 Feign 调用，密钥配在 nacos）
                        .requestMatchers("/api/internal/**").hasRole("INTERNAL")
                        .anyRequest().authenticated()
                )
                // 注册 JWT 过滤器（在 SecurityContext 就绪之后，鉴权之前执行）
                .addFilterAfter(jwtAuthFilter, SecurityContextHolderFilter.class)
                // 注册内部 Token 过滤器（在 JWT 过滤器之前，先校验 X-Internal-Token；
                // 后 add 的 filter 位置更靠前 → internalTokenFilter 跑在 jwtAuthFilter 前面）
                .addFilterAfter(internalTokenFilter(), SecurityContextHolderFilter.class);

        return http.build();
    }

    @Bean
    public JwtAuthFilter jwtAuthFilter() {
        return new JwtAuthFilter();
    }

    @Bean
    public InternalTokenFilter internalTokenFilter() {
        return new InternalTokenFilter(internalToken);
    }

    @Value("${oj.security.internal-token:hoj-internal-secret-token}")
    private String internalToken;

}

package com.example.common.security.config;

import com.example.common.security.filter.JwtAuthFilter;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Spring Security 全局安全配置
 * <p>
 * 注册 JwtAuthFilter，配置公开路径白名单，禁用 CSRF 和表单登录，使用无状态会话。
 */
@AutoConfiguration
@EnableWebSecurity
public class SecurityConfig {

    /** 无需认证的公开路径 */
    private static final String[] PUBLIC_PATHS = {
            // 认证
            "/api/user/login",
            "/api/user/register",
            // 题目浏览
            "/api/problem/list",
            "/api/problem/**",
            // 题单浏览
            "/api/problem-list",
            "/api/problem-list/**",
            // 排行榜
            "/api/leaderboard",
            "/api/leaderboard/**",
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
                        .requestMatchers(PUBLIC_PATHS).permitAll()
                        .anyRequest().authenticated()
                )
                // 注册 JWT 过滤器（在 UsernamePasswordAuthenticationFilter 之前执行）
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public JwtAuthFilter jwtAuthFilter() {
        return new JwtAuthFilter();
    }

}

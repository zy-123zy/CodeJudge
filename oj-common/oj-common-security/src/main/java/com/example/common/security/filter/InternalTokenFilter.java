package com.example.common.security.filter;

import com.example.common.core.constant.Constants;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

/**
 * 内部服务调用鉴权过滤器
 * <p>
 * 校验 X-Internal-Token 请求头，匹配配置密钥（oj.security.internal-token）则授予 ROLE_INTERNAL，
 * 用于微服务间 Feign 调用 /api/internal/** 接口。密钥通过 nacos 配置，禁止硬编码。
 */
public class InternalTokenFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(InternalTokenFilter.class);

    private final String internalToken;

    public InternalTokenFilter(String internalToken) {
        this.internalToken = internalToken;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = request.getHeader(Constants.HEADER_INTERNAL_TOKEN);
        log.warn("[InternalTokenFilter] Received token: '{}', Expected token: '{}'", token, internalToken);
        if (internalToken != null && !internalToken.isEmpty()
                && token != null && token.equals(internalToken)) {
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken("internal", null,
                            Collections.singletonList(new SimpleGrantedAuthority("ROLE_INTERNAL")));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            log.debug("内部调用鉴权通过");
        }
        filterChain.doFilter(request, response);
    }
}

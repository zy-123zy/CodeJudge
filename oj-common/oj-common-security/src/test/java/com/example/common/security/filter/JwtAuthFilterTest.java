package com.example.common.security.filter;

import com.example.common.security.util.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * JWT 认证过滤器单元测试
 */
class JwtAuthFilterTest {

    private JwtAuthFilter filter;
    private HttpServletRequest request;
    private HttpServletResponse response;
    private FilterChain filterChain;

    private org.springframework.data.redis.core.ValueOperations<String, Object> versions;

    @BeforeEach
    void setUp() throws Exception {
        var constructor = JwtUtil.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        constructor.newInstance().setJwtSecret(java.util.UUID.randomUUID().toString());
        filter = new JwtAuthFilter();
        var redis = mock(org.springframework.data.redis.core.RedisTemplate.class);
        versions = mock(org.springframework.data.redis.core.ValueOperations.class);
        when(redis.opsForValue()).thenReturn(versions);
        org.springframework.test.util.ReflectionTestUtils.setField(filter, "redisTemplate", redis);
        request = mock(HttpServletRequest.class);
        response = mock(HttpServletResponse.class);
        filterChain = mock(FilterChain.class);
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void redisFailureAllowsValidJwt() throws Exception {
        String token = JwtUtil.generateToken("1001", "user");
        when(request.getHeader("Authorization")).thenReturn("Bearer " + token);
        when(versions.get(anyString())).thenThrow(
                new org.springframework.data.redis.RedisConnectionFailureException("unavailable"));

        filter.doFilterInternal(request, response, filterChain);

        assertEquals("1001", SecurityContextHolder.getContext().getAuthentication().getPrincipal());
        verify(filterChain).doFilter(argThat(req ->
                "1001".equals(((HttpServletRequest) req).getHeader("X-User-Id"))), same(response));
    }

    @Test
    void invalidJwtNeverReachesRedisFallback() throws Exception {
        when(request.getHeader("Authorization")).thenReturn("Bearer invalid.token");
        when(versions.get(anyString())).thenThrow(
                new org.springframework.data.redis.RedisConnectionFailureException("unavailable"));

        filter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(versions);
    }

    @Test
    void missingSessionHasNoIdentity() throws Exception {
        String token = JwtUtil.generateToken("1001", "user");
        when(request.getHeader("Authorization")).thenReturn("Bearer " + token);
        filter.doFilterInternal(request, response, filterChain);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void revokedSessionHasNoIdentity() throws Exception {
        String token = JwtUtil.generateToken("1001", "user");
        when(request.getHeader("Authorization")).thenReturn("Bearer " + token);
        when(versions.get(anyString())).thenReturn("new-session");
        filter.doFilterInternal(request, response, filterChain);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void testFilterWithValidToken() throws ServletException, IOException {
        String token = JwtUtil.generateToken("1001", "user");
        when(versions.get(anyString())).thenReturn(JwtUtil.getJwtVersion(token));
        when(request.getHeader("Authorization")).thenReturn("Bearer " + token);

        filter.doFilterInternal(request, response, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertEquals("1001", auth.getPrincipal());
        assertTrue(auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_user")));
        verify(filterChain).doFilter(any(HttpServletRequest.class), same(response));
    }

    @Test
    void testFilterWithAdminToken() throws ServletException, IOException {
        String token = JwtUtil.generateToken("2001", "admin");
        when(versions.get(anyString())).thenReturn(JwtUtil.getJwtVersion(token));
        when(request.getHeader("Authorization")).thenReturn("Bearer " + token);

        filter.doFilterInternal(request, response, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertEquals("2001", auth.getPrincipal());
        assertTrue(auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_admin")));
    }

    @Test
    void testFilterWithoutAuthorizationHeader() throws ServletException, IOException {
        when(request.getHeader("Authorization")).thenReturn(null);

        filter.doFilterInternal(request, response, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNull(auth);
        verify(filterChain).doFilter(any(HttpServletRequest.class), same(response));
    }

    @Test
    void testFilterWithInvalidToken() throws ServletException, IOException {
        when(request.getHeader("Authorization")).thenReturn("Bearer invalid.token.here");

        filter.doFilterInternal(request, response, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNull(auth);
        verify(filterChain).doFilter(any(HttpServletRequest.class), same(response));
    }

    @Test
    void testFilterWithExpiredToken() throws ServletException, IOException, InterruptedException {
        String token = JwtUtil.generateToken("1001", "user", 1);
        Thread.sleep(10);
        when(request.getHeader("Authorization")).thenReturn("Bearer " + token);

        filter.doFilterInternal(request, response, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNull(auth);
        verify(filterChain).doFilter(any(HttpServletRequest.class), same(response));
    }

    @Test
    void testFilterWithMalformedAuthorizationHeader() throws ServletException, IOException {
        when(request.getHeader("Authorization")).thenReturn("Bearer");

        filter.doFilterInternal(request, response, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        // "Bearer" without token should result in trying to parse empty string
        assertNull(auth);
        verify(filterChain).doFilter(any(HttpServletRequest.class), same(response));
    }

    @Test
    void testFilterChainAlwaysProceeds() throws ServletException, IOException {
        // Valid token
        String token = JwtUtil.generateToken("1001", "user");
        when(versions.get(anyString())).thenReturn(JwtUtil.getJwtVersion(token));
        when(request.getHeader("Authorization")).thenReturn("Bearer " + token);
        filter.doFilterInternal(request, response, filterChain);
        verify(filterChain).doFilter(any(HttpServletRequest.class), same(response));

        // Invalid token
        reset(filterChain);
        when(request.getHeader("Authorization")).thenReturn("Bearer bad");
        filter.doFilterInternal(request, response, filterChain);
        verify(filterChain).doFilter(any(HttpServletRequest.class), same(response));

        // No header
        reset(filterChain);
        when(request.getHeader("Authorization")).thenReturn(null);
        filter.doFilterInternal(request, response, filterChain);
        verify(filterChain).doFilter(any(HttpServletRequest.class), same(response));
    }

    @Test
    void testFilterWithEmptyAuthorizationHeader() throws ServletException, IOException {
        when(request.getHeader("Authorization")).thenReturn("");

        filter.doFilterInternal(request, response, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNull(auth);
        verify(filterChain).doFilter(any(HttpServletRequest.class), same(response));
    }
}

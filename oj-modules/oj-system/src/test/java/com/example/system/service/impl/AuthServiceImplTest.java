package com.example.system.service.impl;

import com.example.common.core.constant.Constants;
import com.example.common.core.exception.BusinessException;
import com.example.common.security.util.JwtUtil;
import com.example.system.dto.LoginResp;
import com.example.system.dto.RegisterReq;
import com.example.system.entity.User;
import com.example.system.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    @InjectMocks
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        // Set JWT secret for testing
        ReflectionTestUtils.invokeStaticMethod(JwtUtil.class, "setJwtSecret", "test-jwt-secret-key-for-unit-testing-must-be-64bytes-long!!");
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void testRegisterSuccess() {
        RegisterReq req = new RegisterReq();
        req.setUsername("testuser");
        req.setPassword("password123");
        req.setNickname("Test User");

        when(userMapper.selectByUsername("testuser")).thenReturn(null);
        when(passwordEncoder.encode("password123")).thenReturn("$2a$10$encodedPasswordHash");
        when(userMapper.insert(any(User.class))).thenReturn(1);

        LoginResp.UserInfo result = authService.register(req);

        assertNotNull(result);
        assertEquals("testuser", result.getUsername());
        assertEquals("Test User", result.getNickname());
        assertEquals(Constants.ROLE_USER, result.getRole());

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertEquals("testuser", savedUser.getUsername());
        assertEquals("$2a$10$encodedPasswordHash", savedUser.getPassword());
        assertEquals(Constants.ROLE_USER, savedUser.getRole());
        assertEquals(Constants.USER_STATUS_NORMAL, savedUser.getStatus());
    }

    @Test
    void testRegisterDuplicateUsername() {
        RegisterReq req = new RegisterReq();
        req.setUsername("existinguser");
        req.setPassword("password123");
        req.setNickname("Existing");

        User existingUser = User.builder().username("existinguser").build();
        when(userMapper.selectByUsername("existinguser")).thenReturn(existingUser);

        BusinessException ex = assertThrows(BusinessException.class, () -> authService.register(req));
        assertEquals(400, ex.getCode());
        assertTrue(ex.getMessage().contains("用户名已存在"));
    }

    @Test
    void testLoginSuccess() {
        User user = User.builder()
                .id("USER_001")
                .username("testuser")
                .password("$2a$10$encodedPasswordHash")
                .nickname("Test User")
                .avatarUrl("https://oss.example.com/avatars/001.jpg")
                .role(Constants.ROLE_USER)
                .status(Constants.USER_STATUS_NORMAL)
                .passCount(10)
                .submitCount(30)
                .build();

        when(userMapper.selectByUsername("testuser")).thenReturn(user);
        when(passwordEncoder.matches("correctPassword", "$2a$10$encodedPasswordHash")).thenReturn(true);

        LoginResp resp = authService.login("testuser", "correctPassword");

        assertNotNull(resp);
        assertNotNull(resp.getToken());
        assertNotNull(resp.getUserInfo());
        assertEquals("testuser", resp.getUserInfo().getUsername());
        assertEquals("Test User", resp.getUserInfo().getNickname());
        assertEquals(Constants.ROLE_USER, resp.getUserInfo().getRole());

        // 验证 JWT Token 可解析
        String token = resp.getToken();
        assertTrue(JwtUtil.validateToken(token));
        assertEquals("USER_001", JwtUtil.getUserId(token));
        assertEquals(Constants.ROLE_USER, JwtUtil.getUserRole(token));

        // 验证 Redis session 缓存
        verify(valueOperations).set(eq("session:USER_001"), any(LoginResp.UserInfo.class), any(Duration.class));
    }

    @Test
    void testLoginWrongPassword() {
        User user = User.builder()
                .id("USER_001")
                .username("testuser")
                .password("$2a$10$encodedPasswordHash")
                .status(Constants.USER_STATUS_NORMAL)
                .build();

        when(userMapper.selectByUsername("testuser")).thenReturn(user);
        when(passwordEncoder.matches("wrongPassword", "$2a$10$encodedPasswordHash")).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.login("testuser", "wrongPassword"));
        assertEquals(400, ex.getCode());
        assertTrue(ex.getMessage().contains("用户名或密码错误"));
    }

    @Test
    void testLoginNonexistentUser() {
        when(userMapper.selectByUsername("nonexistent")).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.login("nonexistent", "anyPassword"));
        assertEquals(400, ex.getCode());
        assertTrue(ex.getMessage().contains("用户名或密码错误"));
    }

    @Test
    void testLoginDisabledUser() {
        User user = User.builder()
                .id("USER_002")
                .username("disableduser")
                .password("$2a$10$encodedPasswordHash")
                .status(Constants.USER_STATUS_DISABLED)
                .build();

        when(userMapper.selectByUsername("disableduser")).thenReturn(user);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.login("disableduser", "password123"));
        assertEquals(403, ex.getCode());
        assertTrue(ex.getMessage().contains("禁用"));
    }

    @Test
    void testLogoutSuccess() {
        authService.logout("USER_001");
        verify(redisTemplate).delete("session:USER_001");
    }
}

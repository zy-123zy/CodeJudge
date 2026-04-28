package com.example.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.common.core.constant.Constants;
import com.example.common.core.exception.BusinessException;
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

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminServiceImplTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @InjectMocks
    private AdminServiceImpl adminService;

    private User user1;
    private User user2;

    @BeforeEach
    void setUp() {
        user1 = User.builder()
                .id("USER_001")
                .username("alice")
                .nickname("Alice")
                .role(Constants.ROLE_USER)
                .status(Constants.USER_STATUS_NORMAL)
                .passCount(10)
                .submitCount(30)
                .build();

        user2 = User.builder()
                .id("USER_002")
                .username("bob")
                .nickname("Bob")
                .role(Constants.ROLE_ADMIN)
                .status(Constants.USER_STATUS_NORMAL)
                .passCount(50)
                .submitCount(120)
                .build();
    }

    @Test
    void testListUsersAll() {
        Page<User> mockPage = new Page<>(1, 20);
        mockPage.setRecords(Arrays.asList(user1, user2));
        mockPage.setTotal(2);

        when(userMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class)))
                .thenReturn(mockPage);

        Page<User> result = adminService.listUsers(null, null, null, 1, 20);

        assertNotNull(result);
        assertEquals(2, result.getRecords().size());
        assertEquals("alice", result.getRecords().get(0).getUsername());
        assertEquals("bob", result.getRecords().get(1).getUsername());
    }

    @Test
    void testListUsersFilterByRole() {
        Page<User> mockPage = new Page<>(1, 20);
        mockPage.setRecords(Arrays.asList(user2));
        mockPage.setTotal(1);

        when(userMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class)))
                .thenReturn(mockPage);

        Page<User> result = adminService.listUsers(null, Constants.ROLE_ADMIN, null, 1, 20);

        assertNotNull(result);
        assertEquals(1, result.getRecords().size());
        assertEquals(Constants.ROLE_ADMIN, result.getRecords().get(0).getRole());
    }

    @Test
    void testListUsersFilterByStatus() {
        Page<User> mockPage = new Page<>(1, 20);
        User disabledUser = User.builder()
                .id("USER_003")
                .username("disabled")
                .status(Constants.USER_STATUS_DISABLED)
                .build();
        mockPage.setRecords(Arrays.asList(disabledUser));
        mockPage.setTotal(1);

        when(userMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class)))
                .thenReturn(mockPage);

        Page<User> result = adminService.listUsers(null, null, Constants.USER_STATUS_DISABLED, 1, 20);

        assertNotNull(result);
        assertEquals(1, result.getRecords().size());
        assertEquals(Constants.USER_STATUS_DISABLED, result.getRecords().get(0).getStatus());
    }

    @Test
    void testListUsersClearsPassword() {
        // 验证 listUsers 返回的每个 User 的 password 被清除
        User userWithPassword = User.builder()
                .id("USER_004")
                .username("charlie")
                .password("$2a$10$encryptedBcryptHashHere")
                .role(Constants.ROLE_USER)
                .build();

        Page<User> mockPage = new Page<>(1, 20);
        mockPage.setRecords(Arrays.asList(userWithPassword));
        mockPage.setTotal(1);

        when(userMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class)))
                .thenReturn(mockPage);

        Page<User> result = adminService.listUsers(null, null, null, 1, 20);

        assertNotNull(result);
        assertEquals(1, result.getRecords().size());
        assertNull(result.getRecords().get(0).getPassword(),
                "listUsers 必须清除 password 字段防止 BCrypt 哈希泄露");
    }

    @Test
    void testGetUserDetailSuccess() {
        when(userMapper.selectById("USER_001")).thenReturn(user1);

        User result = adminService.getUserDetail("USER_001");

        assertNotNull(result);
        assertEquals("USER_001", result.getId());
        assertEquals("alice", result.getUsername());
        // 管理员查看时密码应为 null
        assertNull(result.getPassword());
    }

    @Test
    void testGetUserDetailNotFound() {
        when(userMapper.selectById("USER_999")).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> adminService.getUserDetail("USER_999"));
        assertEquals(404, ex.getCode());
        assertTrue(ex.getMessage().contains("不存在"));
    }

    @Test
    void testUpdateUserStatusDisable() {
        when(userMapper.selectById("USER_001")).thenReturn(user1);
        when(userMapper.update(isNull(), any())).thenReturn(1);
        when(redisTemplate.delete(anyString())).thenReturn(true);

        adminService.updateUserStatus("USER_001", Constants.USER_STATUS_DISABLED);

        verify(redisTemplate).delete("session:USER_001");
        verify(userMapper).update(isNull(), any());
    }

    @Test
    void testUpdateUserStatusEnable() {
        when(userMapper.selectById("USER_001")).thenReturn(user1);
        when(userMapper.update(isNull(), any())).thenReturn(1);

        adminService.updateUserStatus("USER_001", Constants.USER_STATUS_NORMAL);

        // 启用时不应删除 Redis session
        verify(redisTemplate, never()).delete(anyString());
        verify(userMapper).update(isNull(), any());
    }

    @Test
    void testUpdateUserStatusInvalidStatus() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> adminService.updateUserStatus("USER_001", 99));
        assertEquals(400, ex.getCode());
        assertTrue(ex.getMessage().contains("无效的用户状态"));
    }

    @Test
    void testUpdateUserStatusUserNotFound() {
        when(userMapper.selectById("USER_999")).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> adminService.updateUserStatus("USER_999", Constants.USER_STATUS_DISABLED));
        assertEquals(404, ex.getCode());
        assertTrue(ex.getMessage().contains("不存在"));
    }
}

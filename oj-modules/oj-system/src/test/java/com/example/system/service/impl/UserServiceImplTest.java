package com.example.system.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.judge.service.SubmissionQueryService;
import com.example.api.dto.SubmissionDTO;
import com.example.common.file.util.OssUtil;
import com.example.system.dto.LoginResp.UserInfo;
import com.example.system.dto.UserUpdateReq;
import com.example.system.entity.User;
import com.example.system.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private OssUtil ossUtil;

    @Mock
    private SubmissionQueryService judgeClient;

    @InjectMocks
    private UserServiceImpl userService;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id("USER_001")
                .username("testuser")
                .nickname("Test User")
                .avatarUrl("https://oss.example.com/a.jpg")
                .role("user")
                .passCount(10)
                .submitCount(30)
                .build();
    }

    @Test
    void testGetByIdSuccess() {
        when(userMapper.selectById("USER_001")).thenReturn(testUser);

        UserInfo result = userService.getById("USER_001");

        assertNotNull(result);
        assertEquals("USER_001", result.getId());
        assertEquals("testuser", result.getUsername());
        assertEquals("Test User", result.getNickname());
        assertEquals("user", result.getRole());
        assertEquals(10, result.getPassCount());
    }

    @Test
    void testGetByIdNotFound() {
        when(userMapper.selectById("USER_999")).thenReturn(null);

        UserInfo result = userService.getById("USER_999");
        assertNull(result);
    }

    @Test
    void testUpdateInfoNicknameAndBio() {
        UserUpdateReq req = new UserUpdateReq();
        req.setNickname("New Nickname");
        req.setBio("Hello, world");

        when(userMapper.update(isNull(), any())).thenReturn(1);

        userService.updateInfo("USER_001", req);

        verify(userMapper).update(isNull(), any());
    }

    @Test
    void testUpdateAvatar() {
        byte[] fileBytes = "fake-image-data".getBytes();
        String ossUrl = "https://oss.example.com/avatars/USER_001/avatar.png";

        when(ossUtil.upload(eq("avatars/USER_001/avatar.png"), any(ByteArrayInputStream.class)))
                .thenReturn(ossUrl);
        when(userMapper.update(isNull(), any())).thenReturn(1);

        String result = userService.updateAvatar("USER_001", "avatar.png", fileBytes);

        assertEquals(ossUrl, result);
        verify(ossUtil).upload(eq("avatars/USER_001/avatar.png"), any(ByteArrayInputStream.class));
        verify(userMapper).update(isNull(), any());
    }

    @Test
    void testGetUserSubmissionsSuccess_lastPage() {
        // 返回条数 < pageSize = 尾页，可精确计算 total
        SubmissionDTO sub1 = SubmissionDTO.builder().id("SUB_001").userId("USER_001").status("AC").build();
        SubmissionDTO sub2 = SubmissionDTO.builder().id("SUB_002").userId("USER_001").status("WA").build();

        when(judgeClient.listUserSubmissions("USER_001", null, 1, 20))
                .thenReturn(Arrays.asList(sub1, sub2));
        when(judgeClient.countUserSubmissions("USER_001", null))
                .thenReturn(2L);

        Page<SubmissionDTO> page = userService.getUserSubmissions("USER_001", null, 1, 20);

        assertNotNull(page);
        assertEquals(2, page.getRecords().size());
        assertEquals("SUB_001", page.getRecords().get(0).getId());
        assertEquals("AC", page.getRecords().get(0).getStatus());
        // total 来自真实 count 接口
        assertEquals(2, page.getTotal());
    }

    @Test
    void testGetUserSubmissions_fullPage() {
        // 非尾页：total 来自真实 count 接口
        List<SubmissionDTO> fullPage = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            fullPage.add(SubmissionDTO.builder().id("SUB_" + i).userId("USER_001").build());
        }

        when(judgeClient.listUserSubmissions("USER_001", null, 1, 20))
                .thenReturn(fullPage);
        when(judgeClient.countUserSubmissions("USER_001", null))
                .thenReturn(21L);

        Page<SubmissionDTO> page = userService.getUserSubmissions("USER_001", null, 1, 20);

        assertNotNull(page);
        assertEquals(20, page.getRecords().size());
        assertEquals(21, page.getTotal());
    }

    @Test
    void testGetUserSubmissions_empty() {
        when(judgeClient.listUserSubmissions("USER_001", null, 1, 20))
                .thenReturn(Collections.emptyList());
        when(judgeClient.countUserSubmissions("USER_001", null))
                .thenReturn(0L);

        Page<SubmissionDTO> page = userService.getUserSubmissions("USER_001", null, 1, 20);

        assertNotNull(page);
        assertTrue(page.getRecords().isEmpty());
        assertEquals(0, page.getTotal());
    }

    @Test
    void testGetUserSubmissions_downgradeOnError() {
        when(judgeClient.listUserSubmissions("USER_001", null, 1, 20))
                .thenThrow(new RuntimeException("oj-judge 服务不可用"));

        Page<SubmissionDTO> page = userService.getUserSubmissions("USER_001", null, 1, 20);

        assertNotNull(page);
        assertTrue(page.getRecords().isEmpty());
        assertEquals(0, page.getTotal());
    }

    @Test
    void testGetUserSubmissions_lastPageWithOffset() {
        // 第3页尾页场景：total = (3-1)*10 + 5 = 25
        List<SubmissionDTO> partialPage = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            partialPage.add(SubmissionDTO.builder().id("SUB_" + i).userId("USER_001").build());
        }

        when(judgeClient.listUserSubmissions("USER_001", null, 3, 10))
                .thenReturn(partialPage);
        when(judgeClient.countUserSubmissions("USER_001", null))
                .thenReturn(25L);

        Page<SubmissionDTO> page = userService.getUserSubmissions("USER_001", null, 3, 10);

        assertNotNull(page);
        assertEquals(5, page.getRecords().size());
        // total 来自真实 count 接口
        assertEquals(25, page.getTotal());
    }

    @Test
    void testGetUserSubmissions_statusFilteredTotal() {
        List<SubmissionDTO> accepted = List.of(
                SubmissionDTO.builder().id("SUB_001").userId("USER_001").status("accepted").build());

        when(judgeClient.listUserSubmissions("USER_001", "accepted", 1, 20))
                .thenReturn(accepted);
        when(judgeClient.countUserSubmissions("USER_001", "accepted"))
                .thenReturn(1L);

        Page<SubmissionDTO> page = userService.getUserSubmissions("USER_001", "accepted", 1, 20);

        assertEquals(1, page.getRecords().size());
        assertEquals(1, page.getTotal());
        verify(judgeClient).countUserSubmissions("USER_001", "accepted");
    }
}

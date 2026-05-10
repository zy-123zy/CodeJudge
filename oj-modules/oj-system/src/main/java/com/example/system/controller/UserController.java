package com.example.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.api.dto.SubmissionDTO;
import com.example.common.core.constant.Constants;
import com.example.common.core.result.R;
import com.example.common.security.util.JwtUtil;
import com.example.system.dto.LoginResp.UserInfo;
import com.example.system.dto.UserStatsResp;
import com.example.system.dto.UserUpdateReq;
import com.example.system.service.StatsService;
import com.example.system.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * 用户信息 Controller：个人信息 / 头像上传 / 做题记录 / 刷题统计
 */
@Tag(name = "用户信息", description = "个人信息查询修改、头像上传、做题记录与刷题统计")
@RestController
@RequestMapping("/api/user")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    @Autowired
    private UserService userService;

    @Autowired
    private StatsService statsService;

    /**
     * 获取当前登录用户信息
     */
    @Operation(summary = "获取个人信息")
    @GetMapping("/info")
    public R<UserInfo> getUserInfo(HttpServletRequest request) {
        String userId = extractUserId(request);
        if (userId == null) {
            return R.fail(401, "未授权");
        }
        UserInfo userInfo = userService.getById(userId);
        if (userInfo == null) {
            return R.fail(404, "用户不存在");
        }
        return R.ok(userInfo);
    }

    /**
     * 修改用户信息（昵称/学校/简介）
     */
    @Operation(summary = "修改个人信息")
    @PutMapping("/info")
    public R<Void> updateUserInfo(@Valid @RequestBody UserUpdateReq req, HttpServletRequest request) {
        String userId = extractUserId(request);
        if (userId == null) {
            return R.fail(401, "未授权");
        }
        userService.updateInfo(userId, req);
        return R.ok();
    }

    /**
     * 头像上传（multipart/form-data）
     */
    @Operation(summary = "上传头像")
    @PostMapping("/avatar")
    public R<String> uploadAvatar(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
        String userId = extractUserId(request);
        if (userId == null) {
            return R.fail(401, "未授权");
        }
        if (file.isEmpty()) {
            return R.fail(400, "文件不能为空");
        }

        try {
            String filename = file.getOriginalFilename() != null
                    ? file.getOriginalFilename()
                    : "avatar_" + System.currentTimeMillis() + ".png";
            String avatarUrl = userService.updateAvatar(userId, filename, file.getBytes());
            return R.ok(avatarUrl);
        } catch (IOException e) {
            log.error("头像上传失败, userId={}", userId, e);
            return R.fail(500, "头像上传失败");
        }
    }

    /**
     * 做题记录分页查询（支持按 status 筛选）
     */
    @Operation(summary = "获取做题记录")
    @GetMapping("/submissions")
    public R<Page<SubmissionDTO>> getSubmissions(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "20") Integer pageSize,
            HttpServletRequest request) {
        String userId = extractUserId(request);
        if (userId == null) {
            return R.fail(401, "未授权");
        }
        Page<SubmissionDTO> page = userService.getUserSubmissions(userId, status, pageNum, pageSize);
        return R.ok(page);
    }

    /**
     * 获取刷题统计
     */
    @Operation(summary = "获取刷题统计")
    @GetMapping("/stats")
    public R<UserStatsResp> getUserStats(HttpServletRequest request) {
        String userId = extractUserId(request);
        if (userId == null) {
            return R.fail(401, "未授权");
        }
        UserStatsResp stats = statsService.getUserStats(userId);
        return R.ok(stats);
    }

    /**
     * 从请求头提取当前用户 ID（优先 X-User-Id 网关转发头，降级 JWT 解析）
     */
    private String extractUserId(HttpServletRequest request) {
        String userId = request.getHeader(Constants.HEADER_USER_ID);
        if (userId != null) {
            return userId;
        }
        String authHeader = request.getHeader(Constants.HEADER_AUTHORIZATION);
        if (authHeader != null && authHeader.startsWith(Constants.TOKEN_PREFIX)) {
            String token = authHeader.substring(Constants.TOKEN_PREFIX.length());
            try {
                return JwtUtil.getUserId(token);
            } catch (Exception e) {
                log.warn("JWT 解析失败: {}", e.getMessage());
            }
        }
        return null;
    }
}

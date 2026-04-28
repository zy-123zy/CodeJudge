package com.example.system.controller;

import com.example.common.core.constant.Constants;
import com.example.common.core.result.R;
import com.example.common.security.util.JwtUtil;
import com.example.system.dto.LoginReq;
import com.example.system.dto.LoginResp;
import com.example.system.dto.RegisterReq;
import com.example.system.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证 Controller：注册 / 登录 / 登出
 */
@Tag(name = "认证", description = "用户注册、登录、登出")
@RestController
@RequestMapping("/user")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    @Autowired
    private AuthService authService;

    /**
     * 用户注册
     */
    @Operation(summary = "用户注册")
    @PostMapping("/register")
    public R<LoginResp.UserInfo> register(@Valid @RequestBody RegisterReq req) {
        LoginResp.UserInfo userInfo = authService.register(req);
        return R.ok(userInfo);
    }

    /**
     * 用户登录
     */
    @Operation(summary = "用户登录")
    @PostMapping("/login")
    public R<LoginResp> login(@Valid @RequestBody LoginReq req) {
        LoginResp resp = authService.login(req.getUsername(), req.getPassword());
        return R.ok(resp);
    }

    /**
     * 用户登出
     */
    @Operation(summary = "用户登出")
    @PostMapping("/logout")
    public R<Void> logout(HttpServletRequest request) {
        // 从请求头 X-User-Id（由 Gateway 转发）获取当前用户 ID
        String userId = request.getHeader(Constants.HEADER_USER_ID);
        if (userId == null) {
            // Fallback: 从 Authorization 头解析 JWT
            String authHeader = request.getHeader(Constants.HEADER_AUTHORIZATION);
            if (authHeader != null && authHeader.startsWith(Constants.TOKEN_PREFIX)) {
                String token = authHeader.substring(Constants.TOKEN_PREFIX.length());
                try {
                    userId = JwtUtil.getUserId(token);
                } catch (Exception e) {
                    log.warn("登出时解析 JWT 失败: {}", e.getMessage());
                    return R.fail(401, "未授权");
                }
            }
        }

        if (userId == null) {
            return R.fail(401, "未授权");
        }

        authService.logout(userId);
        return R.ok();
    }
}

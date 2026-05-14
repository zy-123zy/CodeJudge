package com.example.system.controller;

import com.example.common.core.constant.Constants;
import com.example.common.core.result.R;
import com.example.system.dto.LoginReq;
import com.example.system.dto.LoginResp;
import com.example.system.dto.RegisterReq;
import com.example.system.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证 Controller：注册 / 登录 / 登出
 * <p>
 * JWT session 版本机制：登录/注册时把 jwt_version 写入 Redis 实现单端登录，
 * 登出/封禁时更新版本号，网关拦截时比对使旧 Token 立即失效。
 */
@Tag(name = "认证", description = "用户注册、登录、登出")
@RestController
@RequestMapping("/api/user")
public class AuthController {

    @Autowired
    private AuthService authService;

    /**
     * 用户注册（注册即登录，返回 JWT Token 和用户信息）
     */
    @Operation(summary = "用户注册")
    @PostMapping("/register")
    public R<LoginResp> register(@Valid @RequestBody RegisterReq req) {
        LoginResp resp = authService.register(req);
        return R.ok(resp);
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
     * 用户登出：更新 Redis JWT session 版本，使旧 Token 立即失效
     */
    @Operation(summary = "用户登出")
    @PostMapping("/logout")
    public R<Void> logout(@RequestHeader(value = Constants.HEADER_USER_ID, required = false) String userId) {
        if (userId == null || userId.isEmpty()) {
            return R.fail(401, "请先登录");
        }
        authService.logout(userId);
        return R.ok();
    }
}

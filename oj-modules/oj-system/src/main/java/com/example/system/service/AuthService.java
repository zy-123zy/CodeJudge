package com.example.system.service;

import com.example.system.dto.LoginResp;
import com.example.system.dto.RegisterReq;

/**
 * 认证服务接口
 */
public interface AuthService {

    /**
     * 用户注册（注册即登录，返回 JWT Token 和用户信息）
     *
     * @param req 注册请求（用户名/密码/昵称）
     * @return 登录响应（Token + 用户信息）
     */
    LoginResp register(RegisterReq req);

    /**
     * 用户登录
     *
     * @param username 用户名
     * @param password 密码
     * @return 登录响应（Token + 用户信息）
     */
    LoginResp login(String username, String password);

    /**
     * 用户登出：更新 Redis JWT session 版本，使旧 Token 立即失效
     *
     * @param userId 用户 ID
     */
    void logout(String userId);
}

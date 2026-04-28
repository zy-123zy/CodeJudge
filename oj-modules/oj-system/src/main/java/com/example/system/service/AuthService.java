package com.example.system.service;

import com.example.system.dto.LoginResp;
import com.example.system.dto.RegisterReq;

/**
 * 认证服务接口
 */
public interface AuthService {

    /**
     * 用户注册
     *
     * @param req 注册请求（用户名/密码/昵称）
     * @return 注册成功的用户简要信息
     */
    LoginResp.UserInfo register(RegisterReq req);

    /**
     * 用户登录
     *
     * @param username 用户名
     * @param password 密码
     * @return 登录响应（Token + 用户信息）
     */
    LoginResp login(String username, String password);

    /**
     * 用户登出
     *
     * @param userId 用户 ID
     */
    void logout(String userId);
}

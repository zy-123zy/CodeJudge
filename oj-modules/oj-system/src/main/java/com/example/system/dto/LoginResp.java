package com.example.system.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录响应（含 Token 和用户基本信息）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResp {

    /** JWT Token */
    private String token;

    /** 用户基本信息 */
    private UserInfo userInfo;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserInfo {
        private String id;
        private String username;
        private String nickname;
        private String avatarUrl;
        private String school;
        private String bio;
        private String role;
        private Integer passCount;
    }
}

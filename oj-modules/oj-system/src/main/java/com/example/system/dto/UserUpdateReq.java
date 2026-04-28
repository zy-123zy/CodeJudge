package com.example.system.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 用户信息更新请求
 */
@Data
public class UserUpdateReq {

    @Size(max = 32, message = "昵称最长 32 位")
    private String nickname;

    @Size(max = 64, message = "学校名称最长 64 位")
    private String school;

    @Size(max = 255, message = "个人简介最长 255 位")
    private String bio;
}

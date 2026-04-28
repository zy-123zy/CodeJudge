package com.example.system.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.api.dto.SubmissionDTO;
import com.example.system.dto.LoginResp.UserInfo;
import com.example.system.dto.UserUpdateReq;

/**
 * 用户信息服务接口
 */
public interface UserService {

    /**
     * 根据 ID 获取用户信息
     *
     * @param userId 用户 ID
     * @return 用户信息
     */
    UserInfo getById(String userId);

    /**
     * 修改用户昵称/学校/简介
     *
     * @param userId 用户 ID
     * @param req    更新内容
     */
    void updateInfo(String userId, UserUpdateReq req);

    /**
     * 头像 OSS 上传（通过 OssUtil.upload 上传并更新 avatarUrl）
     *
     * @param userId   用户 ID
     * @param filename 文件名（如 "avatar_001.png"）
     * @param fileBytes 文件字节数组
     * @return OSS 文件 URL
     */
    String updateAvatar(String userId, String filename, byte[] fileBytes);

    /**
     * 做题记录分页查询（调用 oj-judge 服务）
     *
     * @param userId   用户 ID
     * @param status   提交状态筛选（null 查全部）
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 提交记录列表
     */
    Page<SubmissionDTO> getUserSubmissions(String userId, String status, int pageNum, int pageSize);
}

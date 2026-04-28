package com.example.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.api.client.JudgeClient;
import com.example.api.dto.SubmissionDTO;
import com.example.common.file.util.OssUtil;
import com.example.system.dto.LoginResp.UserInfo;
import com.example.system.dto.UserUpdateReq;
import com.example.system.entity.User;
import com.example.system.mapper.UserMapper;
import com.example.system.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.util.Collections;
import java.util.List;

/**
 * 用户信息服务实现
 */
@Service
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    @Autowired
    private UserMapper userMapper;

    @Autowired(required = false)
    private OssUtil ossUtil;

    @Autowired
    private JudgeClient judgeClient;

    @Override
    public UserInfo getById(String userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return null;
        }
        return buildUserInfo(user);
    }

    @Override
    @Transactional
    public void updateInfo(String userId, UserUpdateReq req) {
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(User::getId, userId);

        if (req.getNickname() != null) {
            wrapper.set(User::getNickname, req.getNickname());
        }
        if (req.getSchool() != null) {
            wrapper.set(User::getSchool, req.getSchool());
        }
        if (req.getBio() != null) {
            wrapper.set(User::getBio, req.getBio());
        }

        int rows = userMapper.update(null, wrapper);
        log.info("用户信息更新, userId={}, rows={}", userId, rows);
    }

    @Override
    @Transactional
    public String updateAvatar(String userId, String filename, byte[] fileBytes) {
        if (ossUtil == null) {
            throw new RuntimeException("OSS 服务未配置，无法上传头像");
        }
        // 构建 OSS 对象路径
        String objectName = "avatars/" + userId + "/" + filename;

        // 上传到 OSS
        String avatarUrl = ossUtil.upload(objectName, new ByteArrayInputStream(fileBytes));
        log.info("头像上传成功, userId={}, url={}", userId, avatarUrl);

        // 更新数据库
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(User::getId, userId)
                .set(User::getAvatarUrl, avatarUrl);
        userMapper.update(null, wrapper);

        return avatarUrl;
    }

    @Override
    public Page<SubmissionDTO> getUserSubmissions(String userId, String status, int pageNum, int pageSize) {
        // 调用 oj-judge 服务 Feign 接口获取提交记录
        try {
            List<SubmissionDTO> submissions = judgeClient.listUserSubmissions(userId, status, pageNum, pageSize);
            Page<SubmissionDTO> page = new Page<>(pageNum, pageSize);
            page.setRecords(submissions != null ? submissions : Collections.emptyList());

            // 计算真实总数：当前页条数 < pageSize 时为尾页，可精确计算
            if (submissions != null && submissions.size() < pageSize) {
                page.setTotal((long)(pageNum - 1) * pageSize + submissions.size());
            } else if (submissions != null && !submissions.isEmpty()) {
                // 非尾页但无远端 count 接口，设为至少 pageNum * pageSize 条
                page.setTotal((long) pageNum * pageSize + 1);
            } else {
                page.setTotal(0);
            }
            return page;
        } catch (Exception e) {
            log.warn("调用 oj-judge 查询提交记录失败, userId={}, error={}", userId, e.getMessage());
            Page<SubmissionDTO> emptyPage = new Page<>(pageNum, pageSize);
            emptyPage.setRecords(Collections.emptyList());
            emptyPage.setTotal(0);
            return emptyPage;
        }
    }

    /**
     * 构建用户简要信息
     */
    private UserInfo buildUserInfo(User user) {
        return UserInfo.builder()
                .id(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .avatarUrl(user.getAvatarUrl())
                .role(user.getRole())
                .passCount(user.getPassCount())
                .build();
    }
}

package com.example.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.common.core.constant.Constants;
import com.example.common.core.constant.RedisKey;
import com.example.common.core.exception.BusinessException;
import com.example.system.entity.User;
import com.example.system.mapper.UserMapper;
import com.example.system.service.AdminService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

/**
 * 管理员用户管理服务实现
 */
@Service
public class AdminServiceImpl implements AdminService {

    private static final Logger log = LoggerFactory.getLogger(AdminServiceImpl.class);

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Override
    public Page<User> listUsers(String username, String role, Integer status, int pageNum, int pageSize) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();

        // 用户名模糊搜索
        if (StringUtils.hasText(username)) {
            wrapper.like(User::getUsername, username);
        }
        // 角色筛选
        if (StringUtils.hasText(role)) {
            wrapper.eq(User::getRole, role);
        }
        // 状态筛选
        if (status != null) {
            wrapper.eq(User::getStatus, status);
        }

        // 按创建时间倒序
        wrapper.orderByDesc(User::getCreateTime);

        Page<User> page = new Page<>(pageNum, pageSize);
        Page<User> result = userMapper.selectPage(page, wrapper);

        // 清除密码敏感字段，防止 BCrypt 哈希泄露
        result.getRecords().forEach(user -> user.setPassword(null));

        return result;
    }

    @Override
    public User getUserDetail(String userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        // 管理员查看不返回密码
        user.setPassword(null);
        return user;
    }

    @Override
    @Transactional
    public void updateUserStatus(String userId, Integer status) {
        if (status != Constants.USER_STATUS_NORMAL && status != Constants.USER_STATUS_DISABLED) {
            throw new BusinessException(400, "无效的用户状态: " + status);
        }

        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }

        // 更新状态
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(User::getId, userId)
                .set(User::getStatus, status);
        userMapper.update(null, wrapper);

        // 禁用时在事务提交后使 Token 立即失效（更新版本号使旧 Token 不匹配）
        if (status == Constants.USER_STATUS_DISABLED) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    String sessionKey = RedisKey.jwtSessionVersionKey(userId);
                    redisTemplate.opsForValue().set(sessionKey, java.util.UUID.randomUUID().toString());
                    log.info("用户已禁用并作废会话Token（事务提交后）, userId={}", userId);
                }
            });
        } else {
            log.info("用户已启用, userId={}", userId);
        }
    }
}

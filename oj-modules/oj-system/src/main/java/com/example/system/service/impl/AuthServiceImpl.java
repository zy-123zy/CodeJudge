package com.example.system.service.impl;

import com.example.common.core.constant.Constants;
import com.example.common.core.constant.RedisKey;
import com.example.common.core.exception.BusinessException;
import com.example.common.security.util.JwtUtil;
import com.example.system.dto.LoginReq;
import com.example.system.dto.LoginResp;
import com.example.system.dto.RegisterReq;
import com.example.system.entity.User;
import com.example.system.mapper.UserMapper;
import com.example.system.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;

/**
 * 认证服务实现
 */
@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    /** Session 在 Redis 中的 TTL：24 小时 */
    private static final Duration SESSION_TTL = Duration.ofHours(24);

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Override
    @Transactional
    public LoginResp.UserInfo register(RegisterReq req) {
        // 校验用户名唯一
        User existing = userMapper.selectByUsername(req.getUsername());
        if (existing != null) {
            throw new BusinessException(400, "用户名已存在");
        }

        // 构建用户实体
        User user = User.builder()
                .username(req.getUsername())
                .password(passwordEncoder.encode(req.getPassword()))
                .nickname(req.getNickname())
                .avatarUrl("")
                .school("")
                .bio("")
                .role(Constants.ROLE_USER)
                .status(Constants.USER_STATUS_NORMAL)
                .passCount(0)
                .submitCount(0)
                .build();

        userMapper.insert(user);
        log.info("用户注册成功, userId={}, username={}", user.getId(), user.getUsername());

        return buildUserInfo(user);
    }

    @Override
    public LoginResp login(String username, String password) {
        // 查询用户
        User user = userMapper.selectByUsername(username);
        if (user == null) {
            throw new BusinessException(400, "用户名或密码错误");
        }

        // 检查用户状态
        if (user.getStatus() != Constants.USER_STATUS_NORMAL) {
            throw new BusinessException(403, "账号已被禁用");
        }

        // 验证密码
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new BusinessException(400, "用户名或密码错误");
        }

        // 生成 JWT Token
        String token = JwtUtil.generateToken(user.getId(), user.getRole());

        // 缓存 session 到 Redis
        LoginResp.UserInfo userInfo = buildUserInfo(user);
        String sessionKey = RedisKey.sessionKey(user.getId());
        redisTemplate.opsForValue().set(sessionKey, userInfo, SESSION_TTL);

        log.info("用户登录成功, userId={}, username={}", user.getId(), user.getUsername());

        return LoginResp.builder()
                .token(token)
                .userInfo(userInfo)
                .build();
    }

    @Override
    public void logout(String userId) {
        String sessionKey = RedisKey.sessionKey(userId);
        redisTemplate.delete(sessionKey);
        log.info("用户登出成功, userId={}", userId);
    }

    /**
     * 构建用户简要信息
     */
    private LoginResp.UserInfo buildUserInfo(User user) {
        return LoginResp.UserInfo.builder()
                .id(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .avatarUrl(user.getAvatarUrl())
                .role(user.getRole())
                .passCount(user.getPassCount())
                .build();
    }
}

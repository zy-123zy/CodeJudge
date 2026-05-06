package com.example.system.service.impl;

import com.example.common.core.constant.Constants;
import com.example.common.core.constant.RedisKey;
import com.example.common.core.exception.BusinessException;
import com.example.common.security.util.JwtUtil;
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
import java.util.UUID;

/**
 * 认证服务实现
 * <p>
 * 鉴权采用纯无状态 JWT：登录/注册签发 Token，Token 到期前一直有效，
 * 不在服务端维护可主动登出的 session（故无需 Redis session 存储）。
 */
@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    /** JWT 默认有效期，与 JwtUtil.DEFAULT_EXPIRATION 保持一致（24h + 5min 缓冲） */
    private static final Duration SESSION_VERSION_TTL = Duration.ofHours(24).plusMinutes(5);

    @Override
    @Transactional
    public LoginResp register(RegisterReq req) {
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

        // 注册即登录：生成 JWT Token（纯无状态，不写 session）
        String token = JwtUtil.generateToken(user.getId(), user.getRole());
        LoginResp.UserInfo userInfo = buildUserInfo(user);

        return LoginResp.builder()
                .token(token)
                .userInfo(userInfo)
                .build();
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

        // 生成 JWT Token（纯无状态，不写 session）
        String token = JwtUtil.generateToken(user.getId(), user.getRole());
        LoginResp.UserInfo userInfo = buildUserInfo(user);

        log.info("用户登录成功, userId={}, username={}", user.getId(), user.getUsername());

        return LoginResp.builder()
                .token(token)
                .userInfo(userInfo)
                .build();
    }

    @Override
    public void logout(String userId) {
        // 生成新的 JWT session 版本（与登录时 JWT 内的版本不同，使旧 Token 立即失效）
        String newVersion = UUID.randomUUID().toString();
        redisTemplate.opsForValue().set(
                RedisKey.jwtSessionVersionKey(userId),
                newVersion,
                SESSION_VERSION_TTL);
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

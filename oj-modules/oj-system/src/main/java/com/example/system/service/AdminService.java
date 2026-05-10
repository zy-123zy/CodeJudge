package com.example.system.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.system.entity.User;

/**
 * 管理员用户管理服务接口
 */
public interface AdminService {

    /**
     * 分页查询用户列表（支持用户名/角色/状态组合筛选）
     *
     * @param username 用户名模糊搜索
     * @param role     角色筛选
     * @param status   状态筛选
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 分页结果
     */
    Page<User> listUsers(String username, String role, Integer status, int pageNum, int pageSize);

    /**
     * 管理员查看完整用户信息
     *
     * @param userId 用户 ID
     * @return 用户实体
     */
    User getUserDetail(String userId);

    /**
     * 更新用户状态（禁用/启用）
     * <p>
     * 禁用时清除 Redis session，启用时恢复
     *
     * @param userId 用户 ID
     * @param status 目标状态（1-正常 0-禁用）
     */
    void updateUserStatus(String userId, Integer status);
}

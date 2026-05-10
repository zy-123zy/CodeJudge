package com.example.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.common.core.result.R;
import com.example.common.security.annotation.RequireRole;
import com.example.system.entity.User;
import com.example.system.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 管理员 Controller：用户管理
 * <p>
 * 所有方法都需要 admin 角色权限
 */
@Tag(name = "管理员", description = "管理员用户管理")
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @Autowired
    private AdminService adminService;

    /**
     * 分页查询用户列表
     */
    @Operation(summary = "用户列表查询")
    @GetMapping("/users")
    @RequireRole("admin")
    public R<Page<User>> listUsers(
            @RequestParam(value = "username", required = false) String username,
            @RequestParam(value = "role", required = false) String role,
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "20") Integer pageSize) {
        Page<User> page = adminService.listUsers(username, role, status, pageNum, pageSize);
        return R.ok(page);
    }

    /**
     * 查看用户详情（管理员视角，不含密码）
     */
    @Operation(summary = "查看用户详情")
    @GetMapping("/users/{id}")
    @RequireRole("admin")
    public R<User> getUserDetail(@PathVariable("id") String userId) {
        User user = adminService.getUserDetail(userId);
        return R.ok(user);
    }

    /**
     * 更新用户状态（禁用/启用）
     */
    @Operation(summary = "禁用/启用用户")
    @PutMapping("/users/{id}/status")
    @RequireRole("admin")
    public R<Void> updateUserStatus(@PathVariable("id") String userId,
                                     @RequestParam("status") Integer status) {
        adminService.updateUserStatus(userId, status);
        return R.ok();
    }
}

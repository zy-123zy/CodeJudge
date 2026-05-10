package com.example.system.dto;

import lombok.Data;

/**
 * 管理员用户列表查询请求
 */
@Data
public class AdminUserListReq {

    /** 用户名模糊搜索 */
    private String username;

    /** 角色筛选 */
    private String role;

    /** 状态筛选 */
    private Integer status;

    /** 页码 */
    private Integer pageNum = 1;

    /** 每页条数 */
    private Integer pageSize = 20;
}

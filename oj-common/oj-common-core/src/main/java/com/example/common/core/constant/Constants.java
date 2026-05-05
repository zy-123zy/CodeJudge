package com.example.common.core.constant;

/**
 * 通用常量
 */
public final class Constants {

    private Constants() {
        // 工具类禁止实例化
    }

    /** 系统用户 ID 前缀 */
    public static final String SYSTEM_USER_ID_PREFIX = "USER_";

    /** 请求头 Token Key */
    public static final String HEADER_AUTHORIZATION = "Authorization";

    /** Token 前缀 */
    public static final String TOKEN_PREFIX = "Bearer ";

    /** 用户 ID 请求头（网关转发） */
    public static final String HEADER_USER_ID = "X-User-Id";

    /** 用户角色请求头（网关转发） */
    public static final String HEADER_USER_ROLE = "X-User-Role";

    /** 内部服务调用鉴权 Token 请求头（微服务间 Feign 调用） */
    public static final String HEADER_INTERNAL_TOKEN = "X-Internal-Token";

    /** 默认分页大小 */
    public static final int DEFAULT_PAGE_SIZE = 20;

    /** 最大分页大小 */
    public static final int MAX_PAGE_SIZE = 100;

    /** 角色：普通用户 */
    public static final String ROLE_USER = "user";

    /** 角色：管理员 */
    public static final String ROLE_ADMIN = "admin";

    /** 用户状态：正常 */
    public static final int USER_STATUS_NORMAL = 1;

    /** 用户状态：禁用 */
    public static final int USER_STATUS_DISABLED = 0;

    /** 逻辑删除：正常 */
    public static final int NOT_DELETED = 0;

    /** 逻辑删除：已删除 */
    public static final int IS_DELETED = 1;
}

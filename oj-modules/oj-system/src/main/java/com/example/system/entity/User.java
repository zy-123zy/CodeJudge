package com.example.system.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 用户实体（映射 user 表）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("user")
public class User {

    /** 用户 ID（雪花算法） */
    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    /** 用户名（唯一） */
    private String username;

    /** 密码（BCrypt 加密） */
    private String password;

    /** 昵称 */
    private String nickname;

    /** 头像 OSS URL */
    private String avatarUrl;

    /** 学校 */
    private String school;

    /** 个人简介 */
    private String bio;

    /** 角色：user / admin */
    private String role;

    /** 状态：1-正常 0-禁用 */
    private Integer status;

    /** 通过题目数 */
    private Integer passCount;

    /** 总提交数 */
    private Integer submitCount;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}

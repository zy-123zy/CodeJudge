package com.example.system.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.example.common.core.constant.Constants;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 题单实体（映射 problem_list 表）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("problem_list")
public class ProblemList {

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    /** 题单名称 */
    private String name;

    /** 封面图 OSS URL */
    private String coverUrl;

    /** 题单描述 */
    private String description;

    /** 类型：topic / interview / sprint / daily */
    private String type;

    /** 完成人数 */
    @Builder.Default
    private Integer completeCount = 0;

    /** 逻辑删除：0-正常 1-已删除 */
    @Builder.Default
    private Integer isDeleted = Constants.NOT_DELETED;

    /** 创建者 */
    private String createBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    // ---- 非数据库字段 ----

    /** 题目数量（非 DB 字段） */
    @TableField(exist = false)
    private Integer problemCount;
}

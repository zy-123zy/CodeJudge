package com.example.judge.entity;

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
 * 提交记录实体（oj-judge 模块本地，映射 submission 表）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("submission")
public class Submission {

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    /** 题目 ID */
    private String problemId;

    /** 用户 ID */
    private String userId;

    /** 编程语言：java / cpp / python3 */
    private String language;

    /** 提交代码 */
    private String code;

    /** 判题状态：pending / running / accepted / wa / tle / mle / re / ce */
    private String status;

    /** 执行耗时（ms） */
    private Integer timeUsed;

    /** 内存使用（KB） */
    private Integer memoryUsed;

    /** 通过用例数 */
    private Integer passedCases;

    /** 总用例数 */
    private Integer totalCases;

    /** 错误信息 */
    private String errorInfo;

    /** 判题机 ID */
    private String judgerId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}

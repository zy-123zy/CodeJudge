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
import java.util.List;

/**
 * 题目实体（映射 problem 表）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("problem")
public class Problem {

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    /** 题目标题 */
    private String title;

    /** 题目描述（Markdown） */
    private String description;

    /** 输入描述 */
    private String inputDesc;

    /** 输出描述 */
    private String outputDesc;

    /** 提示 */
    private String hint;

    /** 时间限制（ms） */
    private Integer timeLimit;

    /** 内存限制（KB） */
    private Integer memoryLimit;

    /** 难度：easy / medium / hard */
    private String difficulty;

    /** 通过数 */
    @Builder.Default
    private Integer passCount = 0;

    /** 提交数 */
    @Builder.Default
    private Integer submitCount = 0;

    /** 是否公开：1-公开 0-私有 */
    @Builder.Default
    private Integer isPublic = 0;

    /** 逻辑删除：0-正常 1-已删除 */
    @Builder.Default
    private Integer isDeleted = Constants.NOT_DELETED;

    /** 创建者 */
    private String createBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    // ---- 非数据库字段（仅用于返回） ----

    /** 关联标签列表（非 DB 字段） */
    @TableField(exist = false)
    private List<Tag> tags;

    /** 标签 ID 列表（非 DB 字段，创建/编辑时提交） */
    @TableField(exist = false)
    private List<String> tagIds;

    /** 用户最近提交摘要（非 DB 字段） */
    @TableField(exist = false)
    private List<SubmissionSummary> recentSubmissions;

    /**
     * 提交摘要（嵌套 VO）
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SubmissionSummary {
        private String submissionId;
        private String status;
        private Integer timeUsed;
        private LocalDateTime createTime;
    }
}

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
 * 题单收藏实体（映射 problem_list_favorite 表，联合唯一索引 user_id + list_id）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("problem_list_favorite")
public class ProblemListFavorite {

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    /** 用户 ID */
    private String userId;

    /** 题单 ID */
    private String listId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}

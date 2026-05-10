package com.example.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 题目-标签关联实体（映射 problem_tag 表，联合唯一索引 problem_id + tag_id）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("problem_tag")
public class ProblemTag {

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    /** 题目 ID */
    private String problemId;

    /** 标签 ID */
    private String tagId;
}

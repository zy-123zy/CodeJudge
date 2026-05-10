package com.example.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 题单-题目关联实体（映射 problem_list_item 表，联合唯一索引 list_id + problem_id）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("problem_list_item")
public class ProblemListItem {

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    /** 题单 ID */
    private String listId;

    /** 题目 ID */
    private String problemId;

    /** 排序顺序 */
    private Integer sortOrder;
}

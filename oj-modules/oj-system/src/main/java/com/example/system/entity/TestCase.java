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
 * 测试用例实体（映射 test_case 表）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("test_case")
public class TestCase {

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    /** 关联题目 ID */
    private String problemId;

    /** 输入数据 */
    private String input;

    /** 预期输出 */
    private String expectedOutput;

    /** 排序序号 */
    private Integer sortOrder;

    /** 来源：manual / batch */
    @Builder.Default
    private String source = "manual";

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}

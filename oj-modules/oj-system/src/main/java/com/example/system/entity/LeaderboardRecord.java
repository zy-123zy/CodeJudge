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
 * 排行榜记录实体（映射 leaderboard_record 表）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("leaderboard_record")
public class LeaderboardRecord {

    /** 记录 ID（雪花算法） */
    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    /** 用户 ID */
    private String userId;

    /** 排行榜类型：all / week / month / problem_list */
    private String type;

    /** 关联 ID（如题单 ID，全局榜为 0） */
    private String refId;

    /** 积分 */
    private Integer score;

    /** 排名 */
    private Integer rankNum;

    /** 记录时间 */
    private LocalDateTime recordTime;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}

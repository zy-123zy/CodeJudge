package com.example.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.system.entity.LeaderboardRecord;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 排行榜记录 Mapper（基于 MyBatis-Plus BaseMapper）
 */
public interface LeaderboardRecordMapper extends BaseMapper<LeaderboardRecord> {

    /**
     * 按排行榜类型和关联 ID 查询排行榜记录（按排名升序）
     *
     * @param type  排行榜类型
     * @param refId 关联 ID
     * @return 排行榜记录列表
     */
    @Select("SELECT * FROM leaderboard_record WHERE type = #{type} AND ref_id = #{refId} ORDER BY rank_num ASC")
    List<LeaderboardRecord> selectByTypeAndRefId(@Param("type") String type, @Param("refId") String refId);
}

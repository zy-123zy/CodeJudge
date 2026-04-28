package com.example.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.system.entity.ProblemListFavorite;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 题单收藏 Mapper
 */
public interface ProblemListFavoriteMapper extends BaseMapper<ProblemListFavorite> {

    /**
     * 按用户 ID + 题单 ID 查询（用于判断是否已收藏）
     */
    @Select("SELECT * FROM problem_list_favorite WHERE user_id = #{userId} AND list_id = #{listId} LIMIT 1")
    ProblemListFavorite selectByUserIdAndListId(@Param("userId") String userId, @Param("listId") String listId);

    /**
     * 分页查询用户收藏的题单列表
     */
    @Select("SELECT pl.*, "
            + "(SELECT COUNT(*) FROM problem_list_item pli WHERE pli.list_id = pl.id) AS problem_count "
            + "FROM problem_list_favorite f "
            + "JOIN problem_list pl ON f.list_id = pl.id "
            + "WHERE f.user_id = #{userId} AND pl.is_deleted = 0 "
            + "ORDER BY f.create_time DESC")
    IPage<com.example.system.entity.ProblemList> selectFavoritesByUserId(Page<com.example.system.entity.ProblemList> page,
                                                                          @Param("userId") String userId);

    /**
     * 按用户 ID 统计收藏数
     */
    @Select("SELECT COUNT(*) FROM problem_list_favorite WHERE user_id = #{userId}")
    int countByUserId(@Param("userId") String userId);
}

package com.example.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.system.entity.ProblemListItem;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 题单-题目关联 Mapper
 */
public interface ProblemListItemMapper extends BaseMapper<ProblemListItem> {

    /**
     * 按题单 ID 查询题目列表（按 sortOrder 排序）
     */
    @Select("SELECT pli.* FROM problem_list_item pli "
            + "JOIN problem p ON pli.problem_id = p.id "
            + "WHERE pli.list_id = #{listId} AND p.is_deleted = 0 "
            + "ORDER BY pli.sort_order ASC")
    List<ProblemListItem> selectByListIdOrderBySort(@Param("listId") String listId);

    /**
     * 按题单 ID 删除所有关联记录（用于更新题目列表排序）
     */
    @Delete("DELETE FROM problem_list_item WHERE list_id = #{listId}")
    int deleteByListId(@Param("listId") String listId);

    /**
     * 按题单 ID 统计题目数量
     */
    @Select("SELECT COUNT(*) FROM problem_list_item pli "
            + "JOIN problem p ON pli.problem_id = p.id "
            + "WHERE pli.list_id = #{listId} AND p.is_deleted = 0")
    int countByListId(@Param("listId") String listId);

    /**
     * 查询题目所属的题单 ID 列表
     */
    @Select("SELECT list_id FROM problem_list_item WHERE problem_id = #{problemId}")
    List<String> selectListIdsByProblemId(@Param("problemId") String problemId);
}

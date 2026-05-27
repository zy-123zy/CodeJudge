package com.example.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.system.entity.ProblemTag;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 题目-标签关联 Mapper
 */
public interface ProblemTagMapper extends BaseMapper<ProblemTag> {

    /**
     * 按题目 ID 查询关联的标签列表
     */
    @Select("SELECT * FROM problem_tag WHERE problem_id = #{problemId}")
    List<ProblemTag> selectByProblemId(@Param("problemId") String problemId);

    /**
     * 按题目 ID 列表批量查询关联的标签
     */
    @Select("<script>"
            + "SELECT * FROM problem_tag WHERE problem_id IN "
            + "<foreach collection='problemIds' item='problemId' open='(' separator=',' close=')'>#{problemId}</foreach>"
            + "</script>")
    List<ProblemTag> selectByProblemIds(@Param("problemIds") List<String> problemIds);

    /**
     * 按标签 ID 查询关联的题目数
     */
    @Select("SELECT COUNT(*) FROM problem_tag WHERE tag_id = #{tagId}")
    int countByTagId(@Param("tagId") String tagId);

    /**
     * 删除指定题目的所有标签关联
     */
    @Delete("DELETE FROM problem_tag WHERE problem_id = #{problemId}")
    int deleteByProblemId(@Param("problemId") String problemId);

    /**
     * 删除指定题目-标签关联
     */
    @Delete("DELETE FROM problem_tag WHERE problem_id = #{problemId} AND tag_id = #{tagId}")
    int deleteByProblemIdAndTagId(@Param("problemId") String problemId, @Param("tagId") String tagId);

    /**
     * 删除指定标签的所有关联（用于标签删除时级联清理）
     */
    @Delete("DELETE FROM problem_tag WHERE tag_id = #{tagId}")
    int deleteByTagId(@Param("tagId") String tagId);
}

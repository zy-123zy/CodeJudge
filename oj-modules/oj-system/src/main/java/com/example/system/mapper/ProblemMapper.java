package com.example.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.system.entity.Problem;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 题目 Mapper
 */
public interface ProblemMapper extends BaseMapper<Problem> {

    /**
     * 分页 + 多条件筛选查询（公开且未删除的题目）
     *
     * @param page       分页对象
     * @param title      标题模糊搜索（可选）
     * @param difficulty 难度筛选（可选）
     * @param tagIds     标签 ID 列表（可选，需同时匹配多个标签）
     * @param orderBy    排序字段：passCount / submitCount / createTime
     * @param orderDir   排序方向：ASC / DESC
     * @return 分页结果
     */
    @Select("<script>"
            + "SELECT DISTINCT p.* FROM problem p "
            + "<if test='tagIds != null and tagIds.size() > 0'>"
            + "INNER JOIN problem_tag pt ON p.id = pt.problem_id "
            + "</if>"
            + "WHERE p.is_deleted = 0 AND p.is_public = 1 "
            + "<if test='title != null and title != \"\"'>"
            + "AND p.title LIKE CONCAT('%', #{title}, '%') "
            + "</if>"
            + "<if test='difficulty != null and difficulty != \"\"'>"
            + "AND p.difficulty = #{difficulty} "
            + "</if>"
            + "<if test='tagIds != null and tagIds.size() > 0'>"
            + "AND pt.tag_id IN "
            + "<foreach collection='tagIds' item='tid' open='(' separator=',' close=')'>#{tid}</foreach> "
            + "GROUP BY p.id HAVING COUNT(DISTINCT pt.tag_id) = #{tagCount} "
            + "</if>"
            + "<choose>"
            + "<when test='orderBy == \"passCount\"'>ORDER BY p.pass_count ${orderDir}</when>"
            + "<when test='orderBy == \"submitCount\"'>ORDER BY p.submit_count ${orderDir}</when>"
            + "<otherwise>ORDER BY p.create_time ${orderDir}</otherwise>"
            + "</choose>"
            + "</script>")
    IPage<Problem> selectPageWithFilter(Page<Problem> page,
                                        @Param("title") String title,
                                        @Param("difficulty") String difficulty,
                                        @Param("tagIds") List<String> tagIds,
                                        @Param("tagCount") Integer tagCount,
                                        @Param("orderBy") String orderBy,
                                        @Param("orderDir") String orderDir);

    /**
     * 查询题目关联的标签 ID 列表
     */
    @Select("SELECT tag_id FROM problem_tag WHERE problem_id = #{problemId}")
    List<String> selectTagIdsByProblemId(@Param("problemId") String problemId);

    /**
     * 显式软删除题目（is_deleted=1）
     */
    @Update("UPDATE problem SET is_deleted = 1 WHERE id = #{id} AND is_deleted = 0")
    int softDeleteById(@Param("id") String id);

    /**
     * 原子自增 submit_count +1
     */
    @Update("UPDATE problem SET submit_count = submit_count + 1 WHERE id = #{problemId}")
    int updateSubmitCount(@Param("problemId") String problemId);

    /**
     * 原子自增 pass_count +1
     */
    @Update("UPDATE problem SET pass_count = pass_count + 1 WHERE id = #{problemId}")
    int updatePassCount(@Param("problemId") String problemId);

    /**
     * 条件原子自增 pass_count +1（仅当用户此前无其他 AC 记录时，消除 TOCTOU 竞态）
     */
    @Update("UPDATE problem SET pass_count = pass_count + 1 "
            + "WHERE id = #{problemId} "
            + "AND NOT EXISTS (SELECT 1 FROM submission "
            + "WHERE user_id = #{userId} AND problem_id = #{problemId} "
            + "AND status = 'accepted' AND id != #{submissionId})")
    int updatePassCountIfFirstAc(@Param("problemId") String problemId,
                                  @Param("userId") String userId,
                                  @Param("submissionId") String submissionId);
}

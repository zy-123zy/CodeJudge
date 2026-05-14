package com.example.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.system.entity.Submission;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

/**
 * 提交记录 Mapper
 */
public interface SubmissionMapper extends BaseMapper<Submission> {

    /**
     * 按用户 ID + 题目 ID 查询提交列表（按时间倒序）
     */
    @Select("SELECT * FROM submission WHERE user_id = #{userId} AND problem_id = #{problemId} ORDER BY create_time DESC")
    List<Submission> selectByUserIdAndProblemId(@Param("userId") String userId, @Param("problemId") String problemId);

    /**
     * 查询用户对指定题目的最近 N 次提交
     */
    @Select("SELECT * FROM submission WHERE user_id = #{userId} AND problem_id = #{problemId} ORDER BY create_time DESC LIMIT #{limit}")
    List<Submission> selectRecentByUserIdAndProblemId(@Param("userId") String userId,
                                                       @Param("problemId") String problemId,
                                                       @Param("limit") int limit);

    /**
     * 查询用户是否已有 AC 记录（用于判断首次通过）
     */
    @Select("SELECT COUNT(*) FROM submission WHERE user_id = #{userId} AND problem_id = #{problemId} AND status = 'accepted'")
    int countAcceptedByUserIdAndProblemId(@Param("userId") String userId, @Param("problemId") String problemId);

    /**
     * 批量查询用户已 AC 的题目 ID 列表（避免 N+1）
     */
    @Select("<script>SELECT DISTINCT problem_id FROM submission WHERE user_id = #{userId} AND status = 'accepted' AND problem_id IN <foreach collection='problemIds' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<String> selectAcceptedProblemIds(@Param("userId") String userId, @Param("problemIds") List<String> problemIds);

    /**
     * 统计某题目的通过用户数
     */
    @Select("SELECT COUNT(DISTINCT user_id) FROM submission WHERE problem_id = #{problemId} AND status = 'accepted'")
    int countAcceptedByProblemId(@Param("problemId") String problemId);

    /**
     * 按题目难度统计用户已通过（去重题目）的数量，用于个人刷题统计
     */
    @Select("SELECT p.difficulty AS difficulty, COUNT(DISTINCT s.problem_id) AS cnt " +
            "FROM submission s INNER JOIN problem p ON s.problem_id = p.id " +
            "WHERE s.user_id = #{userId} AND LOWER(s.status) = 'accepted' " +
            "GROUP BY p.difficulty")
    List<Map<String, Object>> countAcceptedProblemsByDifficulty(@Param("userId") String userId);

    /**
     * 统计用户通过（去重题目）的题目数量
     */
    @Select("SELECT COUNT(DISTINCT problem_id) FROM submission "
            + "WHERE user_id = #{userId} AND LOWER(status) = 'accepted'")
    int countDistinctAcceptedProblemsByUserId(@Param("userId") String userId);

    /**
     * 统计用户提交总数
     */
    @Select("SELECT COUNT(*) FROM submission WHERE user_id = #{userId}")
    long countByUserId(@Param("userId") String userId);

    /**
     * 更新提交的判题结果
     */
    @Update("UPDATE submission SET status = #{status}, time_used = #{timeUsed}, memory_used = #{memoryUsed}, "
            + "passed_cases = #{passedCases}, total_cases = #{totalCases}, error_info = #{errorInfo}, "
            + "update_time = NOW() WHERE id = #{id}")
    int updateResult(@Param("id") String id,
                     @Param("status") String status,
                     @Param("timeUsed") Integer timeUsed,
                     @Param("memoryUsed") Integer memoryUsed,
                     @Param("passedCases") Integer passedCases,
                     @Param("totalCases") Integer totalCases,
                     @Param("errorInfo") String errorInfo);
}

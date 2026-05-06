package com.example.judge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.judge.entity.Submission;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 提交记录 Mapper（oj-judge 模块本地）
 */
public interface SubmissionMapper extends BaseMapper<Submission> {

    /**
     * 按用户 ID + 题目 ID 查询提交列表（按时间倒序）
     */
    @Select("SELECT * FROM submission WHERE user_id = #{userId} AND problem_id = #{problemId} ORDER BY create_time DESC")
    List<Submission> selectByUserIdAndProblemId(@Param("userId") String userId, @Param("problemId") String problemId);

    /**
     * 查询用户是否已有 AC 记录（用于判断首次通过，排除自身）
     */
    @Select("SELECT COUNT(*) FROM submission WHERE user_id = #{userId} AND problem_id = #{problemId} "
            + "AND status = 'accepted' AND id != #{submissionId}")
    int countAcceptedExcludingSelf(@Param("userId") String userId,
                                   @Param("problemId") String problemId,
                                   @Param("submissionId") String submissionId);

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

    /**
     * 统计用户的提交总数（供跨服务分页 total 使用）
     */
    @Select("SELECT COUNT(*) FROM submission WHERE user_id = #{userId}")
    long countByUserId(@Param("userId") String userId);
}

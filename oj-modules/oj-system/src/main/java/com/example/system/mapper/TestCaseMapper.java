package com.example.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.system.entity.TestCase;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 测试用例 Mapper
 */
public interface TestCaseMapper extends BaseMapper<TestCase> {

    /**
     * 按题目 ID 查询测试用例列表（按排序号升序）
     */
    @Select("SELECT * FROM test_case WHERE problem_id = #{problemId} ORDER BY sort_order ASC")
    List<TestCase> selectByProblemId(@Param("problemId") String problemId);

    /**
     * 统计指定题目的测试用例数量（用于自动 sortOrder）
     */
    @Select("SELECT COUNT(*) FROM test_case WHERE problem_id = #{problemId}")
    int countByProblemId(@Param("problemId") String problemId);

    /**
     * 删除指定题目的所有测试用例
     */
    @Delete("DELETE FROM test_case WHERE problem_id = #{problemId}")
    int deleteByProblemId(@Param("problemId") String problemId);
}

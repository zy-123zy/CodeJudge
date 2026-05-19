package com.example.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.system.entity.Problem;

import java.util.List;

/**
 * 题目服务接口
 */
public interface ProblemService {

    /**
     * 管理员创建题目
     */
    Problem createProblem(Problem problem);

    /**
     * 管理员编辑题目
     */
    Problem updateProblem(String id, Problem update);

    /**
     * 管理员软删除题目（is_deleted=1）
     */
    void deleteProblem(String id);

    /**
     * 分页+多条件筛选题目列表（公开+未删除）
     *
     * @param page       页码（从 1 开始）
     * @param size       每页条数
     * @param title      标题模糊搜索（可选）
     * @param difficulty 难度筛选（可选）
     * @param tagIds     标签 ID 列表（可选，AND逻辑）
     * @param orderBy    排序字段：passCount / submitCount / createTime
     * @param orderDir   排序方向：ASC / DESC
     */
    IPage<Problem> listProblems(int page, int size, String title, String difficulty,
                                List<String> tagIds, String orderBy, String orderDir);

    /**
     * 查询题目详情（含标签列表）
     */
    Problem getProblemById(String id);

    /**
     * 获取题目详情（含用户历史提交摘要和标签）
     */
    Problem getProblemDetail(String id, String userId);

    /**
     * 提交数原子自增（每次提交时调用）
     */
    void incrementSubmitCount(String problemId, String userId);

    /**
     * 通过数原子自增（首次 AC 时调用，使用条件更新消除 TOCTOU 竞态）
     *
     * @param problemId   题目 ID
     * @param userId      用户 ID
     * @param submissionId 当前提交 ID（用于排除自身以判定是否首次 AC）
     * @return 是否首次 AC（已原子更新 pass_count）
     */
    boolean incrementPassCount(String problemId, String userId, String submissionId);
}

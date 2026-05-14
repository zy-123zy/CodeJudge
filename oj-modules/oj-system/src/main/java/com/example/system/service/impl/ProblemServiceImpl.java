package com.example.system.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.common.core.constant.Constants;
import com.example.common.core.exception.BusinessException;
import com.example.system.entity.Problem;
import com.example.system.entity.ProblemTag;
import com.example.system.entity.Submission;
import com.example.system.entity.Tag;
import com.example.system.mapper.ProblemMapper;
import com.example.system.mapper.ProblemTagMapper;
import com.example.system.mapper.SubmissionMapper;
import com.example.system.mapper.TagMapper;
import com.example.system.mapper.TestCaseMapper;
import com.example.system.mapper.UserMapper;
import com.example.system.mq.EsSyncProducer;
import com.example.system.service.ProblemService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 题目服务实现
 */
@Service
public class ProblemServiceImpl implements ProblemService {

    private static final Logger log = LoggerFactory.getLogger(ProblemServiceImpl.class);

    private static final List<String> ALLOWED_ORDER_FIELDS = List.of("passCount", "submitCount", "createTime");
    private static final List<String> ALLOWED_ORDER_DIRS = List.of("ASC", "DESC");

    @Autowired
    private ProblemMapper problemMapper;

    @Autowired
    private TagMapper tagMapper;

    @Autowired
    private ProblemTagMapper problemTagMapper;

    @Autowired
    private SubmissionMapper submissionMapper;

    @Autowired
    private TestCaseMapper testCaseMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private EsSyncProducer esSyncProducer;

    @Override
    @Transactional
    public Problem createProblem(Problem problem) {
        problem.setIsDeleted(Constants.NOT_DELETED);
        problemMapper.insert(problem);
        replaceProblemTags(problem.getId(), problem.getTagIds());
        log.info("题目创建成功, id={}, title={}", problem.getId(), problem.getTitle());
        // 异步发送 ES 同步消息
        esSyncProducer.sendProblemCreate(problem.getId());
        return problem;
    }

    @Override
    @Transactional
    public Problem updateProblem(String id, Problem update) {
        Problem existing = problemMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "题目不存在");
        }

        if (update.getTitle() != null) existing.setTitle(update.getTitle());
        if (update.getDescription() != null) existing.setDescription(update.getDescription());
        if (update.getInputDesc() != null) existing.setInputDesc(update.getInputDesc());
        if (update.getOutputDesc() != null) existing.setOutputDesc(update.getOutputDesc());
        if (update.getHint() != null) existing.setHint(update.getHint());
        if (update.getTimeLimit() != null) existing.setTimeLimit(update.getTimeLimit());
        if (update.getMemoryLimit() != null) existing.setMemoryLimit(update.getMemoryLimit());
        if (update.getDifficulty() != null) existing.setDifficulty(update.getDifficulty());
        if (update.getIsPublic() != null) existing.setIsPublic(update.getIsPublic());

        problemMapper.updateById(existing);
        if (update.getTagIds() != null) {
            replaceProblemTags(id, update.getTagIds());
        }
        log.info("题目更新成功, id={}", id);
        // 异步发送 ES 同步消息
        esSyncProducer.sendProblemUpdate(id);
        return existing;
    }

    @Override
    @Transactional
    public void deleteProblem(String id) {
        Problem existing = problemMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "题目不存在");
        }
        // 级联清理标签关联
        problemTagMapper.deleteByProblemId(id);
        // 级联清理测试用例
        testCaseMapper.deleteByProblemId(id);
        // 显式软删除题目本身（submission 历史记录保留）
        if (problemMapper.softDeleteById(id) == 0) {
            throw new BusinessException(404, "题目不存在");
        }
        log.info("题目软删除成功, id={}", id);
        // 异步发送 ES 同步消息（软删除 → ES 删除）
        esSyncProducer.sendProblemDelete(id);
    }

    /**
     * 全量替换题目标签关联
     */
    private void replaceProblemTags(String problemId, List<String> tagIds) {
        problemTagMapper.deleteByProblemId(problemId);
        if (tagIds == null || tagIds.isEmpty()) {
            return;
        }
        List<String> distinctTagIds = tagIds.stream().distinct().toList();
        List<Tag> tags = tagMapper.selectBatchIds(distinctTagIds);
        if (tags.size() != distinctTagIds.size()) {
            throw new BusinessException(400, "部分标签不存在");
        }
        for (String tagId : distinctTagIds) {
            problemTagMapper.insert(ProblemTag.builder()
                    .problemId(problemId)
                    .tagId(tagId)
                    .build());
        }
    }

    @Override
    public IPage<Problem> listProblems(int page, int size, String title, String difficulty,
                                       List<String> tagIds, String orderBy, String orderDir) {
        // 参数校验
        if (page < 1) page = 1;
        if (size < 1 || size > Constants.MAX_PAGE_SIZE) size = Constants.DEFAULT_PAGE_SIZE;
        if (orderBy == null || !ALLOWED_ORDER_FIELDS.contains(orderBy)) orderBy = "createTime";
        if (orderDir == null || !ALLOWED_ORDER_DIRS.contains(orderDir.toUpperCase())) orderDir = "DESC";
        else orderDir = orderDir.toUpperCase();

        Integer tagCount = (tagIds != null && !tagIds.isEmpty()) ? tagIds.size() : null;
        if (tagIds != null && tagIds.isEmpty()) tagIds = null;

        return problemMapper.selectPageWithFilter(
                new Page<>(page, size), title, difficulty, tagIds, tagCount, orderBy, orderDir);
    }

    @Override
    public Problem getProblemById(String id) {
        Problem problem = problemMapper.selectById(id);
        if (problem == null || problem.getIsDeleted() == Constants.IS_DELETED) {
            throw new BusinessException(404, problem == null ? "题目不存在" : "题目已删除");
        }
        // 加载标签列表
        List<String> tagIds = problemMapper.selectTagIdsByProblemId(id);
        if (tagIds != null && !tagIds.isEmpty()) {
            List<Tag> tags = tagMapper.selectBatchIds(tagIds);
            problem.setTags(tags);
        } else {
            problem.setTags(Collections.emptyList());
        }
        return problem;
    }

    @Override
    public Problem getProblemDetail(String id, String userId) {
        Problem problem = getProblemById(id);

        // 查询用户最近 5 次提交
        if (userId != null) {
            List<Submission> recentSubmissions = submissionMapper.selectRecentByUserIdAndProblemId(
                    userId, id, 5);

            // 构建提交摘要
            List<Problem.SubmissionSummary> summaries = recentSubmissions.stream()
                    .map(s -> Problem.SubmissionSummary.builder()
                            .submissionId(s.getId())
                            .status(s.getStatus())
                            .timeUsed(s.getTimeUsed())
                            .createTime(s.getCreateTime())
                            .build())
                    .collect(Collectors.toList());
            problem.setRecentSubmissions(summaries);
        }

        return problem;
    }

    @Override
    @Transactional
    public void incrementSubmitCount(String problemId, String userId) {
        problemMapper.updateSubmitCount(problemId);
        userMapper.incrementSubmitCount(userId);
        log.debug("题目提交数+1, problemId={}, userId={}", problemId, userId);
    }

    @Override
    @Transactional
    public boolean incrementPassCount(String problemId, String userId, String submissionId) {
        // 条件原子自增：仅当用户此前无其他 AC 记录时才 +1，消除 TOCTOU 竞态
        int affected = problemMapper.updatePassCountIfFirstAc(problemId, userId, submissionId);
        if (affected > 0) {
            // 首次 AC，同步原子自增用户通过数
            userMapper.incrementPassCount(userId);
            log.info("题目首次通过, problemId={}, userId={}", problemId, userId);
            return true;
        } else {
            log.debug("题目非首次通过, problemId={}, userId={}", problemId, userId);
            return false;
        }
    }
}

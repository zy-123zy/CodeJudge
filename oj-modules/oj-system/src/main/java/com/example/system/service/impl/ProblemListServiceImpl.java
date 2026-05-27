package com.example.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.common.core.constant.Constants;
import com.example.common.core.constant.RedisKey;
import com.example.common.core.exception.BusinessException;
import com.example.system.entity.Problem;
import com.example.system.entity.ProblemList;
import com.example.system.entity.ProblemListFavorite;
import com.example.system.entity.ProblemListItem;
import com.example.system.entity.ProblemTag;
import com.example.system.entity.Tag;
import com.example.system.mapper.ProblemListFavoriteMapper;
import com.example.system.mapper.ProblemListItemMapper;
import com.example.system.mapper.ProblemListMapper;
import com.example.system.mapper.ProblemMapper;
import com.example.system.mapper.ProblemTagMapper;
import com.example.system.mapper.SubmissionMapper;
import com.example.system.mapper.TagMapper;
import com.example.system.mq.EsSyncProducer;
import com.example.system.service.ProblemListService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 题单服务实现
 */
@Service
public class ProblemListServiceImpl implements ProblemListService {

    private static final Logger log = LoggerFactory.getLogger(ProblemListServiceImpl.class);

    private static final int HOT_LIST_LIMIT = 10;
    private static final long HOT_CACHE_TTL_MINUTES = 5;
    private static final long DETAIL_CACHE_TTL_MINUTES = 3;
    private static final String HOT_LIST_ALL = "all";

    @Autowired
    private ProblemListMapper problemListMapper;

    @Autowired
    private ProblemListItemMapper problemListItemMapper;

    @Autowired
    private ProblemTagMapper problemTagMapper;

    @Autowired
    private TagMapper tagMapper;

    @Autowired
    private ProblemListFavoriteMapper problemListFavoriteMapper;

    @Autowired
    private ProblemMapper problemMapper;

    @Autowired
    private SubmissionMapper submissionMapper;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private EsSyncProducer esSyncProducer;

    // ======================== CRUD ========================

    @Override
    @Transactional
    public ProblemList createProblemList(ProblemList problemList) {
        problemList.setIsDeleted(Constants.NOT_DELETED);
        problemList.setCompleteCount(0);
        problemListMapper.insert(problemList);
        log.info("题单创建成功, id={}, name={}", problemList.getId(), problemList.getName());

        // 事务提交后再清除缓存 + 发送 ES 同步，避免事务回滚导致缓存/ES 脏数据
        String listId = problemList.getId();
        String listType = problemList.getType();
        runAfterCommit(() -> {
            evictHotCache(listType);
            esSyncProducer.sendProblemListCreate(listId);
        });
        return problemList;
    }

    @Override
    @Transactional
    public ProblemList updateProblemList(String id, ProblemList update) {
        ProblemList existing = problemListMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "题单不存在");
        }

        // 保存原始类型，用于判断类型变更时清除旧类型缓存
        String originalType = existing.getType();

        if (update.getName() != null) existing.setName(update.getName());
        if (update.getCoverUrl() != null) existing.setCoverUrl(update.getCoverUrl());
        if (update.getDescription() != null) existing.setDescription(update.getDescription());
        if (update.getType() != null) existing.setType(update.getType());

        problemListMapper.updateById(existing);
        log.info("题单更新成功, id={}", id);

        // 事务提交后再清除缓存 + 发送 ES 同步
        String finalType = existing.getType();
        boolean typeChanged = update.getType() != null && !update.getType().equals(originalType);
        runAfterCommit(() -> {
            evictHotCache(finalType);
            if (typeChanged) {
                evictHotCache(originalType);
            }
            esSyncProducer.sendProblemListUpdate(id);
        });
        return existing;
    }

    @Override
    @Transactional
    public void deleteProblemList(String id) {
        ProblemList existing = problemListMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "题单不存在");
        }
        // 清理题单-题目关联
        problemListItemMapper.deleteByListId(id);
        // 软删除题单本身（MyBatis-Plus 逻辑删除：is_deleted = 1）
        if (problemListMapper.deleteById(id) == 0) {
            throw new BusinessException(404, "题单不存在");
        }
        log.info("题单软删除成功, id={}", id);

        // 事务提交后再清除缓存 + 发送 ES 同步（软删除 → ES 删除）
        String listType = existing.getType();
        runAfterCommit(() -> {
            evictHotCache(listType);
            esSyncProducer.sendProblemListDelete(id);
        });
    }

    // ======================== 浏览 ========================

    @Override
    public IPage<ProblemList> browseProblemLists(int page, int size, String type) {
        if (page < 1) page = 1;
        if (size < 1 || size > Constants.MAX_PAGE_SIZE) size = Constants.DEFAULT_PAGE_SIZE;

        return problemListMapper.selectPageByType(new Page<>(page, size), type);
    }

    @Override
    public List<ProblemList> getHotProblemLists(String type) {
        String cacheType = (type == null || type.isEmpty()) ? HOT_LIST_ALL : type;
        String cacheKey = RedisKey.problemListHotKey(cacheType);
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            log.debug("热门题单命中缓存, type={}", type);
            @SuppressWarnings("unchecked")
            List<ProblemList> result = (List<ProblemList>) cached;
            return result;
        }

        // 缓存未命中，查 MySQL
        List<ProblemList> hotLists = problemListMapper.selectHotByType(type, HOT_LIST_LIMIT);
        // 回填缓存（expire 5 min）
        redisTemplate.opsForValue().set(cacheKey, hotLists, HOT_CACHE_TTL_MINUTES, TimeUnit.MINUTES);
        log.debug("热门题单缓存回填, type={}, count={}", type, hotLists.size());
        return hotLists;
    }

    // ======================== 题目列表调整 ========================

    @Override
    @Transactional
    public void updateProblemListItems(String listId, List<ProblemListItem> items) {
        ProblemList existing = problemListMapper.selectById(listId);
        if (existing == null || existing.getIsDeleted() == Constants.IS_DELETED) {
            throw new BusinessException(404, "题单不存在");
        }

        // 先删旧关联
        problemListItemMapper.deleteByListId(listId);

        // 批量 Insert 新关联（带 sortOrder）
        if (items != null && !items.isEmpty()) {
            for (int i = 0; i < items.size(); i++) {
                ProblemListItem item = items.get(i);
                item.setListId(listId);
                if (item.getSortOrder() == null) {
                    item.setSortOrder(i);
                }
                problemListItemMapper.insert(item);
            }
        }
        log.info("题单题目列表更新成功, listId={}, itemCount={}", listId, items != null ? items.size() : 0);
    }

    // ======================== 详情 + 进度 ========================

    @Override
    public ProblemList getProblemListDetail(String listId, String userId) {
        ProblemList problemList = problemListMapper.selectById(listId);
        if (problemList == null || problemList.getIsDeleted() == Constants.IS_DELETED) {
            throw new BusinessException(404, problemList == null ? "题单不存在" : "题单已删除");
        }

        // 查询题目列表（按 sortOrder 排序）
        List<ProblemListItem> items = problemListItemMapper.selectByListIdOrderBySort(listId);
        problemList.setProblemCount(items != null ? items.size() : 0);

        // 查询用户对各题目的完成状态
        Set<String> solvedProblemIds = Collections.emptySet();
        if (userId != null && items != null && !items.isEmpty()) {
            List<String> problemIds = items.stream()
                    .map(ProblemListItem::getProblemId)
                    .collect(Collectors.toList());

            // 批量查询用户已 AC 的题目（避免 N+1）
            List<String> acceptedIds = submissionMapper.selectAcceptedProblemIds(userId, problemIds);
            solvedProblemIds = new java.util.HashSet<>(acceptedIds);
        }

        // 构建返回结构：每道题目附带 hasSolved 标记
        List<Map<String, Object>> problemDetails = new ArrayList<>();
        if (items != null) {
            for (ProblemListItem item : items) {
                Problem problem = problemMapper.selectById(item.getProblemId());
                if (problem == null || problem.getIsDeleted() == Constants.IS_DELETED) {
                    continue; // 跳过已删除的题目
                }

                boolean hasSolved = solvedProblemIds.contains(item.getProblemId());

                Map<String, Object> problemDetail = new java.util.LinkedHashMap<>();
                problemDetail.put("problemId", problem.getId());
                problemDetail.put("title", problem.getTitle());
                problemDetail.put("difficulty", problem.getDifficulty());
                problemDetail.put("sortOrder", item.getSortOrder());
                problemDetail.put("hasSolved", hasSolved);
                problemDetails.add(problemDetail);
            }
        }

        // 将题目详情列表附加到题单对象（非持久字段）
        problemList.setProblemCount(problemDetails.size());

        // 注：进度条数据通过 VO/Map 封装在返回体中，不直接在 Entity 上添加非 DB 字段
        // Controller 层可使用 Map 包装返回 { problemList, problems, progress }

        return problemList;
    }

    /**
     * 获取题单进度（供 Controller 使用）：passedCount / totalCount
     */
    public Map<String, Object> getProgress(String listId, String userId) {
        List<ProblemListItem> items = problemListItemMapper.selectByListIdOrderBySort(listId);
        int totalCount = items != null ? items.size() : 0;
        int passedCount = 0;

        if (userId != null && items != null && !items.isEmpty()) {
            List<String> problemIds = items.stream()
                    .map(ProblemListItem::getProblemId)
                    .collect(Collectors.toList());
            // 批量查询用户已 AC 的题目（避免 N+1）
            Set<String> acceptedIds = new java.util.HashSet<>(submissionMapper.selectAcceptedProblemIds(userId, problemIds));
            for (ProblemListItem item : items) {
                if (acceptedIds.contains(item.getProblemId())) {
                    passedCount++;
                }
            }
        }

        Map<String, Object> progress = new java.util.LinkedHashMap<>();
        progress.put("passedCount", passedCount);
        progress.put("totalCount", totalCount);
        return progress;
    }

    /**
     * 获取题单内题目列表（含 hasSolved 标记），供 Controller 使用
     */
    public List<Map<String, Object>> getProblemListProblems(String listId, String userId) {
        List<ProblemListItem> items = problemListItemMapper.selectByListIdOrderBySort(listId);
        Set<String> solvedProblemIds = Collections.emptySet();

        if (userId != null && items != null && !items.isEmpty()) {
            List<String> problemIds = items.stream()
                    .map(ProblemListItem::getProblemId)
                    .collect(Collectors.toList());
            // 批量查询用户已 AC 的题目（避免 N+1）
            List<String> acceptedIds = submissionMapper.selectAcceptedProblemIds(userId, problemIds);
            solvedProblemIds = new java.util.HashSet<>(acceptedIds);
        }

        List<Map<String, Object>> problemDetails = new ArrayList<>();
        if (items != null) {
            for (ProblemListItem item : items) {
                Problem problem = problemMapper.selectById(item.getProblemId());
                if (problem == null || problem.getIsDeleted() == Constants.IS_DELETED) {
                    continue;
                }
                boolean hasSolved = solvedProblemIds.contains(item.getProblemId());
                Map<String, Object> detail = new java.util.LinkedHashMap<>();
                detail.put("problemId", problem.getId());
                detail.put("title", problem.getTitle());
                detail.put("difficulty", problem.getDifficulty());
                detail.put("sortOrder", item.getSortOrder());
                detail.put("hasSolved", hasSolved);
                problemDetails.add(detail);
            }
        }
        return problemDetails;
    }

    @Override
    public Map<String, Object> getProblemListDetailAggregated(String listId, String userId) {
        // 1. 加载题单基本信息
        ProblemList problemList = problemListMapper.selectById(listId);
        if (problemList == null || problemList.getIsDeleted() == Constants.IS_DELETED) {
            throw new BusinessException(404, problemList == null ? "题单不存在" : "题单已删除");
        }

        // 2. 一次性加载排序好的题目列表项
        List<ProblemListItem> items = problemListItemMapper.selectByListIdOrderBySort(listId);
        int totalCount = items != null ? items.size() : 0;
        problemList.setProblemCount(totalCount);

        // 3. 批量加载所有题目（避免 N+1）
        List<Map<String, Object>> problemDetails = new ArrayList<>();
        int passedCount = 0;
        Set<String> solvedProblemIds = Collections.emptySet();

        if (items != null && !items.isEmpty()) {
            List<String> problemIds = items.stream()
                    .map(ProblemListItem::getProblemId)
                    .collect(Collectors.toList());

            // 批量查题目
            List<Problem> problems = problemMapper.selectBatchIds(problemIds);
            Map<String, Problem> problemMap = problems.stream()
                    .filter(p -> p.getIsDeleted() != Constants.IS_DELETED)
                    .collect(Collectors.toMap(Problem::getId, p -> p));

            // 批量加载标签，避免逐题 N+1 查询
            Map<String, List<Map<String, Object>>> tagsByProblemId = loadTagsByProblemIds(problemIds);

            // 批量查已 AC 状态
            if (userId != null) {
                List<String> acceptedIds = submissionMapper.selectAcceptedProblemIds(userId, problemIds);
                solvedProblemIds = new java.util.HashSet<>(acceptedIds);
            }

            // 4. 一次遍历构建 problems 列表 + 计算进度
            for (ProblemListItem item : items) {
                Problem problem = problemMap.get(item.getProblemId());
                if (problem == null) continue; // 已删除的题目跳过

                boolean hasSolved = solvedProblemIds.contains(item.getProblemId());
                if (hasSolved) passedCount++;

                Map<String, Object> detail = new LinkedHashMap<>();
                detail.put("problemId", problem.getId());
                detail.put("title", problem.getTitle());
                detail.put("description", problem.getDescription());
                detail.put("inputDesc", problem.getInputDesc());
                detail.put("outputDesc", problem.getOutputDesc());
                detail.put("hint", problem.getHint());
                detail.put("difficulty", problem.getDifficulty());
                detail.put("passCount", problem.getPassCount());
                detail.put("submitCount", problem.getSubmitCount());
                detail.put("passRate", calcPassRate(problem));
                detail.put("timeLimit", problem.getTimeLimit());
                detail.put("memoryLimit", problem.getMemoryLimit());
                detail.put("tags", tagsByProblemId.getOrDefault(problem.getId(), Collections.emptyList()));
                detail.put("sortOrder", item.getSortOrder());
                detail.put("hasSolved", hasSolved);
                problemDetails.add(detail);
            }
        }

        // 5. 构建进度
        Map<String, Object> progress = new LinkedHashMap<>();
        progress.put("passedCount", passedCount);
        progress.put("totalCount", totalCount);

        // 6. 组装返回
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("problemList", problemList);
        result.put("problems", problemDetails);
        result.put("progress", progress);
        return result;
    }

    /**
     * 批量加载题目标签（返回 id + name 列表，按题目 ID 分组）
     */
    private Map<String, List<Map<String, Object>>> loadTagsByProblemIds(List<String> problemIds) {
        if (problemIds == null || problemIds.isEmpty()) {
            return Collections.emptyMap();
        }

        List<ProblemTag> problemTags = problemTagMapper.selectByProblemIds(problemIds);
        if (problemTags == null || problemTags.isEmpty()) {
            return Collections.emptyMap();
        }

        Set<String> tagIds = problemTags.stream()
                .map(ProblemTag::getTagId)
                .collect(Collectors.toSet());
        Map<String, Tag> tagMap = tagMapper.selectBatchIds(tagIds).stream()
                .collect(Collectors.toMap(Tag::getId, tag -> tag));

        return problemTags.stream().collect(Collectors.groupingBy(
                ProblemTag::getProblemId,
                Collectors.mapping(pt -> {
                    Tag tag = tagMap.get(pt.getTagId());
                    Map<String, Object> tagInfo = new LinkedHashMap<>();
                    tagInfo.put("id", pt.getTagId());
                    tagInfo.put("name", tag != null ? tag.getName() : pt.getTagId());
                    return tagInfo;
                }, Collectors.toList())));
    }

    private double calcPassRate(Problem problem) {
        if (problem.getSubmitCount() == null || problem.getSubmitCount() <= 0) {
            return 0.0;
        }
        double rate = (double) problem.getPassCount() / problem.getSubmitCount() * 100;
        return Math.round(rate * 10.0) / 10.0;
    }

    // ======================== 收藏 ========================

    @Override
    @Transactional
    public void favoriteProblemList(String userId, String listId) {
        // 检查题单是否存在
        ProblemList problemList = problemListMapper.selectById(listId);
        if (problemList == null || problemList.getIsDeleted() == Constants.IS_DELETED) {
            throw new BusinessException(404, "题单不存在或已删除");
        }

        // 唯一索引检查：防重复收藏
        ProblemListFavorite existing = problemListFavoriteMapper.selectByUserIdAndListId(userId, listId);
        if (existing != null) {
            throw new BusinessException(409, "已收藏，不可重复收藏");
        }

        ProblemListFavorite favorite = ProblemListFavorite.builder()
                .userId(userId)
                .listId(listId)
                .build();
        problemListFavoriteMapper.insert(favorite);
        log.info("题单收藏成功, userId={}, listId={}", userId, listId);
    }

    @Override
    @Transactional
    public void unfavoriteProblemList(String userId, String listId) {
        ProblemListFavorite existing = problemListFavoriteMapper.selectByUserIdAndListId(userId, listId);
        if (existing == null) {
            throw new BusinessException(404, "未收藏该题单");
        }

        problemListFavoriteMapper.deleteById(existing.getId());
        log.info("取消收藏成功, userId={}, listId={}", userId, listId);
    }

    @Override
    public IPage<ProblemList> getUserFavorites(int page, int size, String userId) {
        if (page < 1) page = 1;
        if (size < 1 || size > Constants.MAX_PAGE_SIZE) size = Constants.DEFAULT_PAGE_SIZE;

        return problemListFavoriteMapper.selectFavoritesByUserId(new Page<>(page, size), userId);
    }

    @Override
    public void incrementCompleteIfAllSolved(String userId, List<String> problemListIds) {
        if (userId == null || problemListIds == null || problemListIds.isEmpty()) {
            return;
        }

        for (String listId : problemListIds) {
            if (listId == null) {
                continue;
            }
            List<ProblemListItem> items = problemListItemMapper.selectByListIdOrderBySort(listId);
            if (items == null || items.isEmpty()) {
                continue;
            }

            List<String> problemIds = items.stream()
                    .map(ProblemListItem::getProblemId)
                    .collect(Collectors.toList());
            List<String> acceptedIds = submissionMapper.selectAcceptedProblemIds(userId, problemIds);
            if (acceptedIds.size() < problemIds.size()) {
                continue;
            }

            // Redis SETNX 保证每个用户对每个题单只计一次完成
            String completionKey = RedisKey.problemListCompletedKey(userId, listId);
            Boolean firstTime = redisTemplate.opsForValue().setIfAbsent(completionKey, "1");
            if (!Boolean.TRUE.equals(firstTime)) {
                continue;
            }

            int updated = problemListMapper.incrementCompleteCount(listId);
            if (updated > 0) {
                ProblemList problemList = problemListMapper.selectById(listId);
                evictHotCache(problemList != null ? problemList.getType() : null);
                esSyncProducer.sendProblemListUpdate(listId);
                log.info("题单完成人数 +1, userId={}, listId={}", userId, listId);
            }
        }
    }

    // ======================== 内部方法 ========================

    private void runAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    private void evictHotCache(String type) {
        if (type != null && !type.isEmpty()) {
            redisTemplate.delete(RedisKey.problemListHotKey(type));
        }
        redisTemplate.delete(RedisKey.problemListHotKey(HOT_LIST_ALL));
    }
}

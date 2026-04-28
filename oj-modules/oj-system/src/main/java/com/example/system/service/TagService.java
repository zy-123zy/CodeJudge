package com.example.system.service;

import com.example.system.entity.Tag;

import java.util.List;
import java.util.Map;

/**
 * 标签服务接口
 */
public interface TagService {

    /**
     * 管理员新增标签
     *
     * @param name     标签名称
     * @param category 标签分类（algorithm / difficulty / source）
     * @return 新标签
     */
    Tag createTag(String name, String category);

    /**
     * 管理员删除标签（级联清理 problem_tag 关联记录）
     */
    void deleteTag(String id);

    /**
     * 获取所有标签（按 category 分组返回树结构）
     */
    Map<String, List<Tag>> listAllTags();

    /**
     * 给题目添加标签关联
     */
    void addProblemTag(String problemId, String tagId);

    /**
     * 移除题目标签关联
     */
    void removeProblemTag(String problemId, String tagId);
}

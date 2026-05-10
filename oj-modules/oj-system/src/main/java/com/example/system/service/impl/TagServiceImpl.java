package com.example.system.service.impl;

import com.example.common.core.exception.BusinessException;
import com.example.system.entity.ProblemTag;
import com.example.system.entity.Tag;
import com.example.system.mapper.ProblemTagMapper;
import com.example.system.mapper.TagMapper;
import com.example.system.service.TagService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 标签服务实现
 */
@Service
public class TagServiceImpl implements TagService {

    private static final Logger log = LoggerFactory.getLogger(TagServiceImpl.class);

    @Autowired
    private TagMapper tagMapper;

    @Autowired
    private ProblemTagMapper problemTagMapper;

    @Override
    @Transactional
    public Tag createTag(String name, String category) {
        if (name == null || name.trim().isEmpty()) {
            throw new BusinessException(400, "标签名称不能为空");
        }
        if (category == null || category.trim().isEmpty()) {
            throw new BusinessException(400, "标签分类不能为空");
        }

        Tag tag = Tag.builder()
                .name(name.trim())
                .category(category.trim())
                .build();
        tagMapper.insert(tag);
        log.info("标签创建成功, id={}, name={}, category={}", tag.getId(), tag.getName(), tag.getCategory());
        return tag;
    }

    @Override
    @Transactional
    public void deleteTag(String id) {
        Tag existing = tagMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(404, "标签不存在");
        }
        // 级联清理题目-标签关联
        problemTagMapper.deleteByTagId(id);
        tagMapper.deleteById(id);
        log.info("标签删除成功, id={}, name={}", id, existing.getName());
    }

    @Override
    public Map<String, List<Tag>> listAllTags() {
        List<Tag> allTags = tagMapper.selectAllOrderByCategory();
        return allTags.stream().collect(Collectors.groupingBy(
                Tag::getCategory,
                LinkedHashMap::new,
                Collectors.toList()));
    }

    @Override
    @Transactional
    public void addProblemTag(String problemId, String tagId) {
        ProblemTag pt = ProblemTag.builder()
                .problemId(problemId)
                .tagId(tagId)
                .build();
        problemTagMapper.insert(pt);
    }

    @Override
    @Transactional
    public void removeProblemTag(String problemId, String tagId) {
        problemTagMapper.deleteByProblemIdAndTagId(problemId, tagId);
    }
}

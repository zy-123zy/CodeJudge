package com.example.system.controller;

import com.example.common.core.result.R;
import com.example.common.security.annotation.RequireRole;
import com.example.system.entity.Tag;
import com.example.system.service.TagService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 标签管理 Controller
 */
@io.swagger.v3.oas.annotations.tags.Tag(name = "标签管理", description = "标签体系维护")
@RestController
@RequestMapping("/api/tag")
public class TagController {

    @Autowired
    private TagService tagService;

    /**
     * 获取所有标签（按 category 分组）
     */
    @Operation(summary = "获取标签树")
    @GetMapping("/tags")
    public R<Map<String, List<Tag>>> listTags() {
        Map<String, List<Tag>> tree = tagService.listAllTags();
        return R.ok(tree);
    }

    /**
     * 管理员创建标签
     */
    @Operation(summary = "管理员创建标签")
    @RequireRole("admin")
    @PostMapping
    public R<Tag> createTag(@RequestBody Map<String, String> body) {
        String name = body.get("name");
        String category = body.get("category");
        Tag tag = tagService.createTag(name, category);
        return R.ok(tag);
    }

    /**
     * 管理员删除标签
     */
    @Operation(summary = "管理员删除标签")
    @RequireRole("admin")
    @DeleteMapping("/{id}")
    public R<Void> deleteTag(@PathVariable String id) {
        tagService.deleteTag(id);
        return R.ok();
    }
}

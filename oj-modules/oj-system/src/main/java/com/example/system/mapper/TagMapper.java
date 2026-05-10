package com.example.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.system.entity.Tag;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 标签 Mapper
 */
public interface TagMapper extends BaseMapper<Tag> {

    /**
     * 查询所有标签（按分类+名称排序）
     */
    @Select("SELECT * FROM tag ORDER BY category, name")
    List<Tag> selectAllOrderByCategory();

    /**
     * 按名称查询标签（同名标签不区分分类）
     */
    @Select("SELECT * FROM tag WHERE name = #{name} LIMIT 1")
    Tag selectByName(@Param("name") String name);
}

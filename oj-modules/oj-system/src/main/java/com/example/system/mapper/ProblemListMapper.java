package com.example.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.system.entity.ProblemList;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 题单 Mapper
 */
public interface ProblemListMapper extends BaseMapper<ProblemList> {

    /**
     * 按类型筛选 + 热度排序 + 分页（未删除的题单）
     *
     * @param page 分页对象
     * @param type 类型筛选（可选）
     * @return 分页结果
     */
    @Select("<script>"
            + "SELECT pl.*, "
            + "(SELECT COUNT(*) FROM problem_list_item pli WHERE pli.list_id = pl.id) AS problem_count "
            + "FROM problem_list pl "
            + "WHERE pl.is_deleted = 0 "
            + "<if test='type != null and type != \"\"'>"
            + "AND pl.type = #{type} "
            + "</if>"
            + "ORDER BY pl.complete_count DESC, pl.create_time DESC"
            + "</script>")
    IPage<ProblemList> selectPageByType(Page<ProblemList> page, @Param("type") String type);

    /**
     * 按类型查询热门题单（按完成数倒序 Top N）
     */
    @Select("<script>"
            + "SELECT pl.*, "
            + "(SELECT COUNT(*) FROM problem_list_item pli WHERE pli.list_id = pl.id) AS problem_count "
            + "FROM problem_list pl "
            + "WHERE pl.is_deleted = 0 "
            + "<if test='type != null and type != \"\"'>AND pl.type = #{type} </if>"
            + "ORDER BY pl.complete_count DESC, pl.create_time DESC "
            + "LIMIT #{limit}"
            + "</script>")
    java.util.List<ProblemList> selectHotByType(@Param("type") String type, @Param("limit") int limit);

    /**
     * 完成人数 +1（用户首次完成整个题单时调用）
     */
    @Update("UPDATE problem_list SET complete_count = complete_count + 1 "
            + "WHERE id = #{listId} AND is_deleted = 0")
    int incrementCompleteCount(@Param("listId") String listId);
}

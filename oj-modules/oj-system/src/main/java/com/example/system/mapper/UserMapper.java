package com.example.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.system.entity.User;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 用户 Mapper（基于 MyBatis-Plus BaseMapper）
 */
public interface UserMapper extends BaseMapper<User> {

    /**
     * 按用户名查询用户
     *
     * @param username 用户名
     * @return 用户实体，未找到返回 null
     */
    @Select("SELECT * FROM user WHERE username = #{username}")
    User selectByUsername(@Param("username") String username);

    /**
     * 分页查询用户列表（按状态筛选，status 为 null 时查全部）
     *
     * @param page   分页对象
     * @param status 用户状态（null 表示查全部）
     * @return 分页结果
     */
    @Select("<script>SELECT * FROM user"
            + "<where><if test='status != null'>status = #{status}</if></where>"
            + " ORDER BY create_time DESC</script>")
    IPage<User> selectPageByStatus(Page<User> page, @Param("status") Integer status);

    /**
     * 原子自增 submit_count +1
     */
    @Update("UPDATE user SET submit_count = submit_count + 1 WHERE id = #{userId}")
    int incrementSubmitCount(@Param("userId") String userId);

    /**
     * 原子自增 pass_count +1
     */
    @Update("UPDATE user SET pass_count = pass_count + 1 WHERE id = #{userId}")
    int incrementPassCount(@Param("userId") String userId);

    /**
     * 批量按 ID 查询用户（用于排行榜补全用户信息）
     */
    @Select("<script>SELECT * FROM user WHERE id IN <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<User> selectByIds(@Param("ids") List<String> ids);
}

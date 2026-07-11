package com.cupk.module.usercenter.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cupk.module.usercenter.entity.UserFavorite;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 用户收藏 Mapper
 *
 * @author edu-star
 * @since 1.1
 */
@Mapper
public interface UserFavoriteMapper extends BaseMapper<UserFavorite> {

    @Select("SELECT * FROM user_favorite WHERE user_id = #{userId} AND target_type = #{targetType} ORDER BY create_time DESC")
    List<UserFavorite> findByUserIdAndType(@Param("userId") Integer userId,
                                           @Param("targetType") String targetType);

    @Select("SELECT * FROM user_favorite WHERE user_id = #{userId} ORDER BY create_time DESC")
    List<UserFavorite> findByUserId(@Param("userId") Integer userId);

    @Select("SELECT COUNT(*) FROM user_favorite WHERE user_id = #{userId} AND target_type = #{targetType} AND target_id = #{targetId}")
    int existsByUserAndTarget(@Param("userId") Integer userId,
                              @Param("targetType") String targetType,
                              @Param("targetId") Long targetId);

    @Delete("DELETE FROM user_favorite WHERE user_id = #{userId} AND target_type = #{targetType} AND target_id = #{targetId}")
    int deleteByUserAndTarget(@Param("userId") Integer userId,
                              @Param("targetType") String targetType,
                              @Param("targetId") Long targetId);

    @Select("SELECT COUNT(*) FROM user_favorite WHERE user_id = #{userId}")
    int countByUserId(@Param("userId") Integer userId);
}

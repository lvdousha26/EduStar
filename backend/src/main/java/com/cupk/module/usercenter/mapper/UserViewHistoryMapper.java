package com.cupk.module.usercenter.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cupk.module.usercenter.entity.UserViewHistory;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 用户浏览记录 Mapper
 *
 * @author edu-star
 * @since 1.1
 */
@Mapper
public interface UserViewHistoryMapper extends BaseMapper<UserViewHistory> {

    @Select("SELECT * FROM user_view_history WHERE user_id = #{userId} ORDER BY view_time DESC LIMIT #{limit}")
    List<UserViewHistory> findByUserId(@Param("userId") Integer userId, @Param("limit") int limit);

    @Select("SELECT * FROM user_view_history WHERE user_id = #{userId} AND target_type = #{targetType} ORDER BY view_time DESC LIMIT #{limit}")
    List<UserViewHistory> findByUserIdAndType(@Param("userId") Integer userId,
                                               @Param("targetType") String targetType,
                                               @Param("limit") int limit);

    @Delete("DELETE FROM user_view_history WHERE user_id = #{userId} AND id NOT IN (SELECT t.id FROM (SELECT id FROM user_view_history WHERE user_id = #{userId} ORDER BY view_time DESC LIMIT #{keepCount}) t)")
    int deleteOldRecords(@Param("userId") Integer userId, @Param("keepCount") int keepCount);

    @Select("SELECT COUNT(*) FROM user_view_history WHERE user_id = #{userId} AND target_type = #{targetType} AND target_id = #{targetId} AND view_time > DATE_SUB(NOW(), INTERVAL 30 MINUTE)")
    int countRecentView(@Param("userId") Integer userId,
                        @Param("targetType") String targetType,
                        @Param("targetId") Long targetId);
}

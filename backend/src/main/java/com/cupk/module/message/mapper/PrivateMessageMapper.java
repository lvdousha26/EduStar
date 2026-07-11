package com.cupk.module.message.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cupk.module.message.entity.PrivateMessage;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 私信消息 Mapper
 *
 * @author edu-star
 * @since 1.0
 */
public interface PrivateMessageMapper extends BaseMapper<PrivateMessage> {

    /**
     * 查询与指定联系人的最后一条消息
     */
    @Select("SELECT * FROM private_message WHERE is_deleted = 0 " +
            "AND ((sender_id = #{userId} AND receiver_id = #{contactId}) " +
            "OR (sender_id = #{contactId} AND receiver_id = #{userId})) " +
            "ORDER BY create_time DESC LIMIT 1")
    PrivateMessage selectLastMessage(@Param("userId") Integer userId, @Param("contactId") Integer contactId);

    /**
     * 查询用户的所有联系人ID（去重）
     */
    @Select("SELECT DISTINCT CASE WHEN sender_id = #{userId} THEN receiver_id ELSE sender_id END AS contact_id " +
            "FROM private_message WHERE is_deleted = 0 " +
            "AND (sender_id = #{userId} OR receiver_id = #{userId})")
    List<Integer> selectContactIds(@Param("userId") Integer userId);

    /**
     * 查询与某联系人的未读消息数
     */
    @Select("SELECT COUNT(*) FROM private_message WHERE is_deleted = 0 " +
            "AND sender_id = #{contactId} AND receiver_id = #{userId} AND is_read = 0")
    int countUnreadByContact(@Param("userId") Integer userId, @Param("contactId") Integer contactId);

    /**
     * 查询用户的总未读消息数
     */
    @Select("SELECT COUNT(*) FROM private_message WHERE is_deleted = 0 " +
            "AND receiver_id = #{userId} AND is_read = 0")
    int countTotalUnread(@Param("userId") Integer userId);

    /**
     * 批量标记某联系人的未读消息为已读
     */
    @Update("UPDATE private_message SET is_read = 1 WHERE sender_id = #{contactId} " +
            "AND receiver_id = #{userId} AND is_read = 0")
    int updateReadByContact(@Param("userId") Integer userId, @Param("contactId") Integer contactId);
}

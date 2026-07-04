package com.cupk.module.message.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 联系人响应体
 *
 * @author edu-star
 * @since 1.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContactResponse {

    /** 联系人用户ID */
    private Integer userId;

    /** 用户名 */
    private String userName;

    /** 真实姓名 */
    private String realName;

    /** 头像URL */
    private String avatarUrl;

    /** 最后一条消息内容 */
    private String lastMessage;

    /** 最后一条消息时间 */
    private LocalDateTime lastMessageTime;

    /** 该联系人的未读消息数 */
    private Integer unreadCount;
}

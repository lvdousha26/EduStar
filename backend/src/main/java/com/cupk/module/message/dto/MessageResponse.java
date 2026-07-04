package com.cupk.module.message.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 消息响应体
 *
 * @author edu-star
 * @since 1.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageResponse {

    /** 消息ID */
    private Long id;

    /** 发送者ID */
    private Integer senderId;

    /** 发送者姓名 */
    private String senderName;

    /** 发送者头像URL */
    private String senderAvatar;

    /** 接收者ID */
    private Integer receiverId;

    /** 消息内容 */
    private String content;

    /** 是否已读 */
    private Integer isRead;

    /** 发送时间 */
    private LocalDateTime createTime;
}

package com.cupk.module.message.dto;

import lombok.Data;

/**
 * 发送私信请求体
 *
 * @author edu-star
 * @since 1.0
 */
@Data
public class SendMessageRequest {

    /** 接收者用户ID */
    private Integer receiverId;

    /** 消息内容 */
    private String content;
}

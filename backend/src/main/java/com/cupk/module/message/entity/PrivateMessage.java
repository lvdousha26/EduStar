package com.cupk.module.message.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 私信消息实体
 *
 * @author edu-star
 * @since 1.0
 */
@Data
@TableName("private_message")
public class PrivateMessage {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 发送者ID */
    private Integer senderId;

    /** 接收者ID */
    private Integer receiverId;

    /** 消息内容（纯文字） */
    private String content;

    /** 是否已读：0=未读, 1=已读 */
    private Integer isRead;

    /** 发送时间 */
    private LocalDateTime createTime;

    /** 逻辑删除：0=未删除, 1=已删除 */
    @TableLogic
    private Integer isDeleted = 0;
}

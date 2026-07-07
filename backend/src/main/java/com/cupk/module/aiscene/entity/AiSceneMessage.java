package com.cupk.module.aiscene.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ai_scene_message")
public class AiSceneMessage {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long sessionId;

    /** user / assistant / tool */
    private String role;

    private String content;

    private String toolCallId;

    private String toolName;

    private String toolCallsJson;

    private Integer isDeleted;

    private LocalDateTime createTime;
}

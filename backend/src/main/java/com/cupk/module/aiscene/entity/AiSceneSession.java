package com.cupk.module.aiscene.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ai_scene_session")
public class AiSceneSession {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Integer userId;

    private String title;

    /** 0=编辑中 1=已发布 */
    private Integer status;

    private Integer draftVersion;

    private Long publishedSceneFileId;

    private Integer isDeleted;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}

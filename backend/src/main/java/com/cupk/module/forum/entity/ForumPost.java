package com.cupk.module.forum.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("forum_post")
public class ForumPost {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private String content;
    private Integer authorId;
    private String category;
    private Boolean isPinned;
    @TableLogic
    private Boolean isDeleted;
    private Integer likeCount;
    private Integer commentCount;
    private Integer viewCount;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    // 非数据库字段，JOIN 查询时填充
    private String authorName;
    private String authorAvatarUrl;
}

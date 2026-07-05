package com.cupk.module.forum.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("forum_comment")
public class ForumComment {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long postId;
    private Long parentId;
    private Integer replyToUserId;
    private Integer authorId;
    private String content;
    @TableLogic
    private Boolean isDeleted;
    private Integer likeCount;
    private LocalDateTime createTime;

    // 非数据库字段，JOIN 查询时填充
    private String authorName;
    private String authorAvatarUrl;
    private String replyToUserName;
}

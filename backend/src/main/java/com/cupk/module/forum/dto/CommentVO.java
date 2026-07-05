package com.cupk.module.forum.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CommentVO {
    private Long id;
    private Long postId;
    private Long parentId;
    private Integer replyToUserId;
    private String replyToUserName;
    private Integer authorId;
    private String authorName;
    private String authorAvatarUrl;
    private String content;
    private Boolean isDeleted;
    private Integer likeCount;
    private Boolean liked;
    private Integer depth;
    private LocalDateTime createTime;
}

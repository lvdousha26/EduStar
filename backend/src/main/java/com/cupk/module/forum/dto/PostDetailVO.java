package com.cupk.module.forum.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class PostDetailVO {
    private Long id;
    private String title;
    private String content;
    private Integer authorId;
    private String authorName;
    private String authorAvatarUrl;
    private String category;
    private Boolean isPinned;
    private Integer likeCount;
    private Integer commentCount;
    private Integer viewCount;
    private Boolean liked;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private List<CommentVO> comments;
}

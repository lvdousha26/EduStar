package com.cupk.module.forum.dto;

import lombok.Data;

@Data
public class PostListQuery {
    private String keyword;
    private String category;
    private String sort = "latest";
    private Integer pageNo = 1;
    private Integer pageSize = 10;
}

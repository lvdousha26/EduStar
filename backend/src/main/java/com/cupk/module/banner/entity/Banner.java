package com.cupk.module.banner.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Banner {

    private Integer id;
    private String imageUrl;
    private String title;
    private String subtitle;
    private String buttonText;
    private String buttonLink;
    private String bgColor;
    private Integer sortOrder;
    private Boolean isActive;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

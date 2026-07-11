package com.cupk.module.usercenter.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 收藏展示项
 *
 * @author edu-star
 * @since 1.1
 */
@Data
@Builder
public class FavoriteItemVO {

    private Long favoriteId;
    private String targetType;
    private Long targetId;
    private String title;
    private String subtitle;
    private String coverImage;
    private LocalDateTime createTime;
}

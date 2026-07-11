package com.cupk.module.usercenter.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 浏览记录展示项
 *
 * @author edu-star
 * @since 1.1
 */
@Data
@Builder
public class ViewHistoryItemVO {

    private Long recordId;
    private String targetType;
    private Long targetId;
    private String title;
    private String subtitle;
    private LocalDateTime viewTime;
}

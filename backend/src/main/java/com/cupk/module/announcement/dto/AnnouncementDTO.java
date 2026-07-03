package com.cupk.module.announcement.dto;

import lombok.Data;

/**
 * 公告创建/编辑请求体
 *
 * @author edu-star
 * @since 1.0
 */
@Data
public class AnnouncementDTO {

    /** 公告标题 */
    private String title;

    /** 公告正文 */
    private String content;

    /** 发布范围：ALL=全校, CLASS=班级 */
    private String scope;

    /** 班级ID（scope=CLASS 时必填） */
    private Integer classId;

    /** 状态：1=已发布, 0=草稿 */
    private Integer status;
}

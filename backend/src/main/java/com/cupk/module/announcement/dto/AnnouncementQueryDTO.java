package com.cupk.module.announcement.dto;

import lombok.Data;

/**
 * 公告列表查询参数
 *
 * @author edu-star
 * @since 1.0
 */
@Data
public class AnnouncementQueryDTO {

    /** 页码（从1开始） */
    private Integer pageNo;

    /** 每页条数 */
    private Integer pageSize;

    /** 标题模糊搜索 */
    private String title;

    /** 范围筛选 */
    private String scope;

    /** 状态筛选 */
    private Integer status;
}

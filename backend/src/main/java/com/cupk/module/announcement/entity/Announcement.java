package com.cupk.module.announcement.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 公告实体
 *
 * @author edu-star
 * @since 1.0
 */
@Data
@TableName("announcement")
public class Announcement {

    @TableId(type = IdType.AUTO)
    private Integer id;

    /** 公告标题 */
    private String title;

    /** 公告正文 */
    private String content;

    /** 发布人ID */
    private Integer publisherId;

    /** 发布范围：ALL=全校, CLASS=班级 */
    private String scope;

    /** 班级ID（scope=CLASS 时必填） */
    private Integer classId;

    /** 状态：1=已发布, 0=草稿 */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除：0=未删除, 1=已删除 */
    @TableLogic
    private Integer isDeleted = 0;
}

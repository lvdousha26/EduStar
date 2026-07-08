package com.cupk.module.usercenter.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户浏览记录实体
 *
 * @author edu-star
 * @since 1.1
 */
@Data
@TableName("user_view_history")
public class UserViewHistory {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Integer userId;

    private String targetType;

    private Long targetId;

    private LocalDateTime viewTime;
}

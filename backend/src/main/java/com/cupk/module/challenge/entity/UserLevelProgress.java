package com.cupk.module.challenge.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_level_progress")
public class UserLevelProgress {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer userId;
    private Integer levelId;
    private Integer stars;
    private Integer isCompleted;
    private Integer attemptCount;
    private LocalDateTime completionTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

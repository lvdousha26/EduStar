package com.cupk.module.challenge.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("course_level")
public class Level {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer chapterId;
    private String levelName;
    private Integer sortOrder;
    private Integer prerequisiteLevelId;
    private Integer requiredStars;
    private Integer coinReward;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

package com.cupk.module.challenge.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("user_asset")
public class UserAsset {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer userId;
    private Integer totalCoins;
    private Integer continuousDays;
    private Integer maxContinuousDays;
    private Integer totalLevelsPassed;
    private Integer totalStars;
    private LocalDate lastCheckinDate;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

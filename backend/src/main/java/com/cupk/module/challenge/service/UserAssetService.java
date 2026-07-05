package com.cupk.module.challenge.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.module.challenge.entity.UserAsset;
import com.cupk.module.challenge.mapper.UserAssetMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class UserAssetService {

    private final UserAssetMapper userAssetMapper;

    public UserAsset getOrCreate(Integer userId) {
        LambdaQueryWrapper<UserAsset> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserAsset::getUserId, userId);
        UserAsset asset = userAssetMapper.selectOne(wrapper);
        if (asset == null) {
            asset = new UserAsset();
            asset.setUserId(userId);
            asset.setTotalCoins(0);
            asset.setContinuousDays(0);
            asset.setMaxContinuousDays(0);
            asset.setTotalLevelsPassed(0);
            asset.setTotalStars(0);
            userAssetMapper.insert(asset);
        }
        return asset;
    }

    /**
     * 通关后更新资产：金币、关卡数、星级、连续打卡
     */
    public UserAsset onLevelPassed(Integer userId, int coinsEarned, int stars) {
        UserAsset asset = getOrCreate(userId);
        asset.setTotalCoins(asset.getTotalCoins() + coinsEarned);
        asset.setTotalLevelsPassed(asset.getTotalLevelsPassed() + 1);
        asset.setTotalStars(asset.getTotalStars() + stars);

        // 连续打卡逻辑
        LocalDate today = LocalDate.now();
        if (asset.getLastCheckinDate() != null) {
            LocalDate lastDate = asset.getLastCheckinDate();
            long daysBetween = today.toEpochDay() - lastDate.toEpochDay();
            if (daysBetween == 1) {
                // 连续
                asset.setContinuousDays(asset.getContinuousDays() + 1);
            } else if (daysBetween > 1) {
                // 断了，重置
                asset.setContinuousDays(1);
            }
            // daysBetween == 0 表示今天已经打过卡，不增加连续天数
        } else {
            asset.setContinuousDays(1);
        }
        asset.setLastCheckinDate(today);
        if (asset.getContinuousDays() > asset.getMaxContinuousDays()) {
            asset.setMaxContinuousDays(asset.getContinuousDays());
        }

        userAssetMapper.updateById(asset);
        return asset;
    }

    public UserAsset findByUserId(Integer userId) {
        return getOrCreate(userId);
    }
}

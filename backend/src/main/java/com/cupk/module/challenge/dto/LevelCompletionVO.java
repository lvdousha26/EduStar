package com.cupk.module.challenge.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LevelCompletionVO {
    private Integer stars;
    private Integer coinsEarned;
    private Boolean nextLevelUnlocked;
    private Integer nextLevelId;
    private String nextLevelName;
    /** 资产快照 */
    private AssetSnapshot asset;
    private String message;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class AssetSnapshot {
        private Integer totalCoins;
        private Integer continuousDays;
        private Integer maxContinuousDays;
        private Integer totalLevelsPassed;
        private Integer totalStars;
    }
}

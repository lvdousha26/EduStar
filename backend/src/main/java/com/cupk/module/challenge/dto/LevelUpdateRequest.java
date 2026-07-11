package com.cupk.module.challenge.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LevelUpdateRequest {
    @NotBlank
    private String levelName;
    private Integer sortOrder;
    private Integer prerequisiteLevelId;
    private Integer requiredStars;
    private Integer coinReward;
}

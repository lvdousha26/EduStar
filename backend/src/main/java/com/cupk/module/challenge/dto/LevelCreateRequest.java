package com.cupk.module.challenge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class LevelCreateRequest {
    @NotNull
    private Integer chapterId;
    @NotBlank
    private String levelName;
    private Integer sortOrder;
    private Integer prerequisiteLevelId;
    private Integer requiredStars;
    private Integer coinReward;
}

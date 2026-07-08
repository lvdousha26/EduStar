package com.cupk.module.ai.dto;

import lombok.Data;

@Data
public class ChallengeHintRequest {
    private Integer levelId;
    private Integer questionId;
    private String description;
}

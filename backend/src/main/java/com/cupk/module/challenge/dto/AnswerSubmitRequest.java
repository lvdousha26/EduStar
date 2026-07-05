package com.cupk.module.challenge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AnswerSubmitRequest {
    @NotNull
    private Integer questionId;
    @NotBlank
    private String answer;
}

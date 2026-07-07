package com.cupk.module.challenge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class QuestionCreateRequest {
    @NotNull
    private Integer levelId;
    @NotBlank
    private String questionType;
    @NotBlank
    private String stem;
    private String optionA;
    private String optionB;
    private String optionC;
    private String optionD;
    @NotBlank
    private String correctAnswer;
    private String explanation;
    private Integer sortOrder;
}

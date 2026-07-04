package com.cupk.module.challenge.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class QuestionUpdateRequest {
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

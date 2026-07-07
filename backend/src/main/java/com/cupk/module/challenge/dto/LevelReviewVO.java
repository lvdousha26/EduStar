package com.cupk.module.challenge.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LevelReviewVO {
    private Integer levelId;
    private String levelName;
    private Integer stars;
    private Integer attemptCount;
    private LocalDateTime completionTime;
    private List<ReviewQuestion> questions;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ReviewQuestion {
        private Integer id;
        private String questionType;
        private String stem;
        private String optionA;
        private String optionB;
        private String optionC;
        private String optionD;
        private String correctAnswer;
        private String explanation;
        private Integer sortOrder;
    }
}

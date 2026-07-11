package com.cupk.module.oj.dto;

import lombok.Data;
import java.util.List;

@Data
public class ProblemUpdateRequest {
    private String title;
    private String description;
    private String inputDescription;
    private String outputDescription;
    private String hint;
    private String source;
    private String difficulty;
    private String tags;
    private Integer timeLimitMs;
    private Integer memoryLimitKb;
    private String judgeMode;
    private String spjSource;
    private Integer isPublic;
    private List<ProblemCreateRequest.TestCaseDTO> testCases;
}

package com.cupk.module.oj.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.List;

@Data
public class ProblemCreateRequest {
    @NotBlank(message = "题目标题不能为空")
    private String title;

    @NotBlank(message = "题目描述不能为空")
    private String description;

    private String inputDescription;
    private String outputDescription;
    private String hint;
    private String source;

    @NotBlank(message = "难度不能为空")
    private String difficulty;

    private String tags;

    @NotNull(message = "时间限制不能为空")
    private Integer timeLimitMs;

    @NotNull(message = "内存限制不能为空")
    private Integer memoryLimitKb;

    private String judgeMode;
    private String spjSource;
    private Integer isPublic;

    @NotNull(message = "测试用例不能为空")
    private List<TestCaseDTO> testCases;

    @Data
    public static class TestCaseDTO {
        private String inputData;
        private String expectedOutput;
        private Integer isSample;
        private Integer sortOrder;
    }
}

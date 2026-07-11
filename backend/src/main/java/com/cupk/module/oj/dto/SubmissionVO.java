package com.cupk.module.oj.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class SubmissionVO {
    private Long id;
    private Integer problemId;
    private String problemTitle;
    private Integer studentId;
    private String studentName;
    private String language;
    private String status;
    private Integer timeUsedMs;
    private Integer memoryUsedKb;
    private Integer score;
    private String compileError;
    private String judgeResult;
    private LocalDateTime submitTime;
    private LocalDateTime judgeTime;
}

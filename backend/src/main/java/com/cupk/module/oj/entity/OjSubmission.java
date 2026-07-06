package com.cupk.module.oj.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class OjSubmission {
    private Long id;
    private Integer problemId;
    private Integer studentId;
    private String sourceCode;
    private String language;
    private String status;
    private Integer timeUsedMs;
    private Integer memoryUsedKb;
    private Integer score;
    private String compileError;
    private String judgeResult;
    private LocalDateTime submitTime;
    private LocalDateTime judgeTime;

    // 非数据库字段
    private String studentName;
    private String problemTitle;
}

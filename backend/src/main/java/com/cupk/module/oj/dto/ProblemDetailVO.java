package com.cupk.module.oj.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ProblemDetailVO {
    private Integer id;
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
    private Integer submitCount;
    private Integer acceptCount;
    private String teacherName;
    private String status; // 学生端：是否已AC
    private LocalDateTime createTime;
}

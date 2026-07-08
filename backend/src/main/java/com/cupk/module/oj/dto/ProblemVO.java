package com.cupk.module.oj.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ProblemVO {
    private Integer id;
    private String title;
    private String difficulty;
    private String tags;
    private Integer timeLimitMs;
    private Integer memoryLimitKb;
    private Integer submitCount;
    private Integer acceptCount;
    private String teacherName;
    private LocalDateTime createTime;
    private String status; // 学生端：是否已AC
}

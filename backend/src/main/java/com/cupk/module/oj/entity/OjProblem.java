package com.cupk.module.oj.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class OjProblem {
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
    private String spjSource;
    private Integer isPublic;
    private Integer teacherId;
    private Integer submitCount;
    private Integer acceptCount;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    // 非数据库字段
    private String teacherName;
}

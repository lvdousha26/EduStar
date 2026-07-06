package com.cupk.module.homework.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class HomeworkVO {

    private Integer id;
    private String title;
    private String content;
    private Integer classId;
    private String className;
    private Integer teacherId;
    private String teacherName;
    private LocalDateTime deadline;
    private Integer submissionCount;
    private Boolean submitted;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

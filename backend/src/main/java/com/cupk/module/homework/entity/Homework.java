package com.cupk.module.homework.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Homework {

    private Integer id;
    private String title;
    private String content;
    private Integer classId;
    private Integer teacherId;
    private LocalDateTime deadline;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    // 非数据库字段，仅用于列表展示
    private String teacherName;
    private String className;
    private Integer submissionCount;
}

package com.cupk.module.homework.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class HomeworkSubmission {

    private Long id;
    private Integer homeworkId;
    private Integer studentId;
    private String content;
    private String fileUrl;
    private Integer score;
    private String comment;
    private LocalDateTime submitTime;
    private LocalDateTime gradeTime;

    // 非数据库字段，仅用于列表展示
    private String studentName;
    private String homeworkTitle;
}

package com.cupk.module.homework.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SubmissionVO {

    private Long id;
    private Integer homeworkId;
    private String homeworkTitle;
    private Integer studentId;
    private String studentName;
    private String content;
    private Integer score;
    private String comment;
    private LocalDateTime submitTime;
    private LocalDateTime gradeTime;
}

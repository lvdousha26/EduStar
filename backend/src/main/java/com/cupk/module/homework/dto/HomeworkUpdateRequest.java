package com.cupk.module.homework.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class HomeworkUpdateRequest {

    private String title;
    private String content;
    private LocalDateTime deadline;
}

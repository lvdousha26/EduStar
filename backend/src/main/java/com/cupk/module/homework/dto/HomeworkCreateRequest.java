package com.cupk.module.homework.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class HomeworkCreateRequest {

    @NotBlank(message = "作业标题不能为空")
    private String title;

    @NotBlank(message = "作业内容不能为空")
    private String content;

    // 班级模块尚未实现，暂时允许为空
    private Integer classId;

    @NotNull(message = "截止时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime deadline;
}

package com.cupk.module.course.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CourseCreateRequest {

    @NotBlank(message = "课程名称不能为空")
    private String name;

    @NotNull(message = "授课教师不能为空")
    private Integer teacherId;

    private Integer classId;
    private String description;
    private Integer credits;
    private Integer hours;
    private String tags;
    private String coverImage;
    private Integer status;
}

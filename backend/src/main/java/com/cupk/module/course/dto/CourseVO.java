package com.cupk.module.course.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CourseVO {

    private Integer id;
    private String name;
    private Integer teacherId;
    private String teacherName;
    private Integer classId;
    private String className;
    private String description;
    private Integer credits;
    private Integer hours;
    private String tags;
    private String coverImage;
    private Integer status;
    private Integer studentCount;
    private BigDecimal rating;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

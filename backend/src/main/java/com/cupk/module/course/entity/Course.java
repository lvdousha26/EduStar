package com.cupk.module.course.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Course {

    private Integer id;
    private String name;
    private Integer teacherId;
    private Integer classId;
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

    // 非数据库字段，仅用于列表展示
    private String teacherName;
    private String realName;
}

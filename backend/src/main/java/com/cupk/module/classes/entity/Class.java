package com.cupk.module.classes.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Class {
    private Integer id;
    private Integer courseId;
    private Integer teacherId;
    private String className;
    private String inviteCode;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    // 非数据库字段，用于列表展示
    private String courseName;
    private String teacherName;
    private Integer studentCount;
}

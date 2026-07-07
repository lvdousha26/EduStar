package com.cupk.module.classes.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class UserClass {
    private Integer id;
    private Integer userId;
    private Integer classId;
    private LocalDateTime joinTime;

    // 非数据库字段
    private String studentName;
    private String studentEmail;
    private String studentMajor;
    private String className;
    private String courseName;
}

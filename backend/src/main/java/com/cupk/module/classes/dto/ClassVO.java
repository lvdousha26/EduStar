package com.cupk.module.classes.dto;

import lombok.Data;

/**
 * 班级信息 VO（stub）
 * <p>
 * 班级模块尚未实现，当前仅提供字段定义供前端对接。
 * 班级模块开发完成后，此 DTO 将被替换为完整实现。
 *
 * @author edu-star
 * @since 1.0
 */
@Data
public class ClassVO {
    private Integer id;
    private String name;
    private String className;
    private String teacherName;
    private Integer studentCount;
    private String inviteCode;
}

package com.cupk.module.scene.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 算法场景 JS 文件实体
 */
@Data
@TableName("scene_file")
public class SceneFile {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 显示文件名（如 bubble-sort.scene.js） */
    private String fileName;

    /** 存储文件名（UUID） */
    private String storedName;

    /** 文件大小（字节） */
    private Long fileSize;

    /** JS 文件访问 URL */
    private String fileUrl;

    /** 场景分组（从 meta.group 解析） */
    private String sceneGroup;

    /** 场景唯一标识（从 meta.id 解析） */
    private String sceneId;

    /** 场景名称（从 meta.name 解析） */
    private String sceneName;

    /** 提示文字（从 meta.hint 解析） */
    private String hint;

    /** 输入类型（从 meta.input.type 解析） */
    private String inputType;

    /** 输入配置 JSON（从 meta.input 解析的完整 input 对象） */
    private String inputConfig;

    /** 状态：1=启用 0=禁用 */
    private Integer status;

    /** 逻辑删除：0=未删除 1=已删除 */
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}

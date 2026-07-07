package com.cupk.module.challenge.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("course_chapter")
public class Chapter {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer courseId;
    private String chapterName;
    private Integer sortOrder;
    private String content;
    private String videoUrl;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

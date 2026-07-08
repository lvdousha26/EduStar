package com.cupk.module.challenge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ChapterCreateRequest {
    @NotNull
    private Integer courseId;
    @NotBlank
    private String chapterName;
    private Integer sortOrder;
    private String content;
    private String videoUrl;
}

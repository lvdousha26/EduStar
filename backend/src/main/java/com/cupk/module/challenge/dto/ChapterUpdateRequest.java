package com.cupk.module.challenge.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChapterUpdateRequest {
    @NotBlank
    private String chapterName;
    private Integer sortOrder;
    private String content;
    private String videoUrl;
}

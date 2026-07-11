package com.cupk.module.aiscene.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AiSceneDraftInfo {

    private Integer version;

    private String fileName;

    private boolean hasContent;

    private Long fileSize;
}

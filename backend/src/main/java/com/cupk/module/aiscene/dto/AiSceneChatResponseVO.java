package com.cupk.module.aiscene.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class AiSceneChatResponseVO {

    private String content;
    private boolean draftUpdated;
    private List<AiSceneToolStepVO> steps;
}

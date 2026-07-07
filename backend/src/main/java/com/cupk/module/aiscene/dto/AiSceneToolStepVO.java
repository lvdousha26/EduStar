package com.cupk.module.aiscene.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiSceneToolStepVO {

    private String stepId;
    private String tool;
    private String label;
    private String status;
    private String summary;
}

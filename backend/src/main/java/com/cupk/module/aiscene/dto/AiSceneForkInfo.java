package com.cupk.module.aiscene.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiSceneForkInfo {

    private Long baseSceneFileId;

    private String baseSceneId;

    private String baseSceneName;

    private String forkedMetaId;
}

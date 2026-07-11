package com.cupk.module.aiscene.dto;

import com.cupk.module.aiscene.entity.AiSceneMessage;
import com.cupk.module.aiscene.entity.AiSceneSession;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class AiSceneSessionDetailVO {

    private AiSceneSession session;

    private List<AiSceneMessage> messages;

    private AiSceneDraftInfo draft;
}

package com.cupk.module.aiscene.dto;

import lombok.Data;

@Data
public class AiSceneCreateSessionRequest {

    /** 可选会话标题，省略则自动生成 */
    private String title;
}

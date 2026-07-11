package com.cupk.module.aiscene.dto;

import lombok.Data;

@Data
public class AiSceneCreateSessionRequest {

    /** 可选会话标题，省略则自动生成 */
    private String title;

    /** 可选底板场景（scene_file 主键），传入则复制其内容作为草稿起点 */
    private Long baseSceneFileId;
}

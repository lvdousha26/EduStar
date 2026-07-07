package com.cupk.module.aiscene.controller;

import com.cupk.common.infrastructure.Result;
import com.cupk.module.aiscene.dto.AiSceneChatRequest;
import com.cupk.module.aiscene.dto.AiSceneChatResponseVO;
import com.cupk.module.aiscene.dto.AiSceneCreateSessionRequest;
import com.cupk.module.aiscene.dto.AiScenePublishRequest;
import com.cupk.module.aiscene.dto.AiSceneSessionDetailVO;
import com.cupk.module.aiscene.entity.AiSceneSession;
import com.cupk.module.aiscene.service.AiSceneChatService;
import com.cupk.module.aiscene.service.AiSceneDraftService;
import com.cupk.module.aiscene.service.AiSceneSessionService;
import com.cupk.module.scene.entity.SceneFile;
import com.cupk.security.CurrentUserInfoHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ai-scene")
@RequiredArgsConstructor
public class AiSceneController {

    private final AiSceneSessionService sessionService;
    private final AiSceneChatService chatService;
    private final AiSceneDraftService draftService;

    @PostMapping("/sessions")
    public Result<AiSceneSession> createSession(@RequestBody(required = false) AiSceneCreateSessionRequest request) {
        Integer userId = CurrentUserInfoHolder.get().getUserId();
        String title = request == null ? null : request.getTitle();
        Long baseSceneFileId = request == null ? null : request.getBaseSceneFileId();
        return Result.success(sessionService.createSession(userId, title, baseSceneFileId));
    }

    @GetMapping("/sessions")
    public Result<List<AiSceneSession>> listSessions() {
        Integer userId = CurrentUserInfoHolder.get().getUserId();
        return Result.success(sessionService.listSessions(userId));
    }

    @GetMapping("/sessions/{id}")
    public Result<AiSceneSessionDetailVO> getSession(@PathVariable Long id) {
        Integer userId = CurrentUserInfoHolder.get().getUserId();
        return Result.success(sessionService.getSessionDetail(id, userId));
    }

    @DeleteMapping("/sessions/{id}")
    public Result<Void> deleteSession(@PathVariable Long id) {
        Integer userId = CurrentUserInfoHolder.get().getUserId();
        sessionService.deleteSession(id, userId);
        return Result.success();
    }

    /** 同步对话：等 AI 全部处理完后一次性返回回复与工具步骤。 */
    @PostMapping("/sessions/{id}/chat")
    public Result<AiSceneChatResponseVO> chat(@PathVariable Long id,
                                              @RequestBody AiSceneChatRequest request) {
        Integer userId = CurrentUserInfoHolder.get().getUserId();
        return Result.success(chatService.chat(userId, id, request.getMessage()));
    }

    @GetMapping(value = "/sessions/{id}/draft/content", produces = "application/javascript;charset=UTF-8")
    public String getDraftContent(@PathVariable Long id) {
        Integer userId = CurrentUserInfoHolder.get().getUserId();
        sessionService.requireSession(id, userId);
        return draftService.readDraft(id);
    }

    @PostMapping("/sessions/{id}/publish")
    public Result<SceneFile> publish(@PathVariable Long id,
                                     @RequestBody AiScenePublishRequest request) {
        Integer userId = CurrentUserInfoHolder.get().getUserId();
        return Result.success(sessionService.publish(id, userId, request.getSceneName()));
    }
}

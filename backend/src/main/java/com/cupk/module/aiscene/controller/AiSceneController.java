package com.cupk.module.aiscene.controller;

import com.cupk.common.infrastructure.Result;
import com.cupk.module.aiscene.dto.AiSceneChatRequest;
import com.cupk.module.aiscene.dto.AiSceneCreateSessionRequest;
import com.cupk.module.aiscene.dto.AiSceneSessionDetailVO;
import com.cupk.module.aiscene.entity.AiSceneSession;
import com.cupk.module.aiscene.service.AiSceneChatService;
import com.cupk.module.aiscene.service.AiSceneDraftService;
import com.cupk.module.aiscene.service.AiSceneSessionService;
import com.cupk.module.scene.entity.SceneFile;
import com.cupk.security.CurrentUserInfoHolder;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/**
 * AI 场景创作接口
 * <p>
 * 独立于通用 AI 聊天模块。草稿存于 uploads/scene-drafts/，发布后写入 uploads/scenes/。
 */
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

    /**
     * SSE 多轮对话。事件：message（文本）、draft_updated（草稿已更新）、done、error
     */
    @PostMapping(value = "/sessions/{id}/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chat(@PathVariable Long id,
                           @RequestBody AiSceneChatRequest request,
                           HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-cache, no-transform");
        response.setHeader("X-Accel-Buffering", "no");
        response.setHeader("Connection", "keep-alive");
        Integer userId = CurrentUserInfoHolder.get().getUserId();
        return chatService.chat(userId, id, request.getMessage());
    }

    /**
     * 获取当前草稿 JS 源码，供实验室预览加载（Content-Type: application/javascript）
     */
    @GetMapping(value = "/sessions/{id}/draft/content", produces = "application/javascript;charset=UTF-8")
    public String getDraftContent(@PathVariable Long id) {
        Integer userId = CurrentUserInfoHolder.get().getUserId();
        sessionService.requireSession(id, userId);
        return draftService.readDraft(id);
    }

    /**
     * 用户确认保存：将草稿发布到 uploads/scenes 并写入 scene_file 表
     */
    @PostMapping("/sessions/{id}/publish")
    public Result<SceneFile> publish(@PathVariable Long id) {
        Integer userId = CurrentUserInfoHolder.get().getUserId();
        return Result.success(sessionService.publish(id, userId));
    }
}

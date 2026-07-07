package com.cupk.module.ai.controller;

import com.cupk.common.infrastructure.Result;
import com.cupk.module.ai.entity.AiChatSession;
import com.cupk.module.ai.service.AiSessionService;
import com.cupk.security.CurrentUserInfoHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ai/session")
@RequiredArgsConstructor
public class AiSessionController {

    private final AiSessionService sessionService;

    @PostMapping("/create")
    public Result<AiChatSession> create() {
        Integer userId = CurrentUserInfoHolder.get().getUserId();
        return Result.success(sessionService.createSession(userId));
    }

    @GetMapping("/list")
    public Result<List<AiChatSession>> list() {
        Integer userId = CurrentUserInfoHolder.get().getUserId();
        return Result.success(sessionService.getSessions(userId));
    }

    @GetMapping("/{id}")
    public Result<?> detail(@PathVariable Integer id) {
        Integer userId = CurrentUserInfoHolder.get().getUserId();
        AiChatSession session = sessionService.getSessionDetail(id, userId);
        return Result.success(java.util.Map.of(
                "session", session,
                "messages", sessionService.getMessages(id)
        ));
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Integer id) {
        Integer userId = CurrentUserInfoHolder.get().getUserId();
        sessionService.deleteSession(id, userId);
        return Result.success();
    }

    @DeleteMapping("/{id}/messages")
    public Result<?> clearMessages(@PathVariable Integer id) {
        Integer userId = CurrentUserInfoHolder.get().getUserId();
        sessionService.clearMessages(id, userId);
        return Result.success();
    }

    @DeleteMapping("/message/{messageId}")
    public Result<?> deleteMessage(@PathVariable Integer messageId) {
        Integer userId = CurrentUserInfoHolder.get().getUserId();
        sessionService.deleteMessage(messageId, userId);
        return Result.success();
    }
}

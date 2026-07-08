package com.cupk.module.ai.controller;

import com.cupk.module.ai.dto.ChatRequest;
import com.cupk.module.ai.dto.ChallengeHintRequest;
import com.cupk.module.ai.dto.ExplainRequest;
import com.cupk.module.ai.service.AiChatService;
import com.cupk.security.CurrentUserInfo;
import com.cupk.security.CurrentUserInfoHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/ai/chat")
@RequiredArgsConstructor
public class AiChatController {

    private final AiChatService aiChatService;

    @PostMapping("/send")
    public SseEmitter send(@RequestBody ChatRequest request) {
        CurrentUserInfo user = CurrentUserInfoHolder.get();
        return aiChatService.chat(user.getUserId(), request.getSessionId(),
                request.getMessage(), user.getRoleName());
    }

    @PostMapping(value = "/explain", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter explain(@RequestBody ExplainRequest request) {
        Integer userId = CurrentUserInfoHolder.get().getUserId();
        return aiChatService.explainSelectedText(userId, request.getText());
    }

    @PostMapping(value = "/challenge-hint", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter challengeHint(@RequestBody ChallengeHintRequest request) {
        Integer userId = CurrentUserInfoHolder.get().getUserId();
        return aiChatService.challengeHint(userId, request.getLevelId(),
                request.getQuestionId(), request.getDescription());
    }
}

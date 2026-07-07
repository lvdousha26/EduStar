package com.cupk.module.aiscene.service;

import com.cupk.module.aiscene.entity.AiSceneMessage;
import com.cupk.module.aiscene.mapper.AiSceneMessageMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiSceneChatService {

    private static final int MAX_HISTORY_MESSAGES = 30;
    private static final int MAX_TOOL_ROUNDS = 12;

    private static final String SYSTEM_PROMPT = """
            你是 EduStar 平台的算法场景创作助手，帮助学生编写可在实验室中运行的 .scene.js 动画场景文件。

            工作方式：
            1. 使用工具读取 SCENE-SDK.md、官方示例和 sdk-src-code 源码，确保 API 用法正确。
            2. 编写或修改场景时，必须通过 write_draft 工具写入完整草稿（不是只在对话里贴代码）。
            3. 每次 write_draft 必须输出完整可运行文件，包含 export const meta、createScene(engine, sdk)，推荐包含 cleanup。
            4. 优先使用 createScene(engine, sdk) 并从 sdk 解构 API，不要 import 外部包。
            5. 修改前先 read_draft 了解当前内容；不确定 API 时先 read_sdk_source 或 read_example。
            6. 用中文与用户交流，说明做了什么、如何预览、还需要什么信息。

            场景契约要点：
            - meta.input.type 只能是 numbers、heap-values、step、array2d、linkedlist、grid、matrix 之一
            - registerSceneApi 需提供 isBusy、stop、run
            - 动画用 engine.startCoroutine 与 yield 等待
            """;

    private final AiSceneSessionService sessionService;
    private final AiSceneMessageMapper messageMapper;
    private final AiSceneLlmClient llmClient;
    private final AiSceneToolExecutor toolExecutor;
    private final TransactionTemplate transactionTemplate;
    @Qualifier("aiTaskExecutor")
    private final Executor aiTaskExecutor;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public SseEmitter chat(Integer userId, Long sessionId, String userMessage) {
        if (!StringUtils.hasText(userMessage)) {
            throw new IllegalArgumentException("消息不能为空");
        }

        sessionService.requireEditableSession(sessionId, userId);

        SseEmitter emitter = new SseEmitter(300000L);
        emitter.onTimeout(() -> {
            try {
                emitter.complete();
            } catch (Exception ignored) {
            }
        });

        CompletableFuture.runAsync(() -> {
            try {
                transactionTemplate.executeWithoutResult(status -> saveUserMessage(sessionId, userMessage.trim()));

                List<Map<String, Object>> messages = buildLlmMessages(sessionId);
                List<Map<String, Object>> tools = AiSceneToolExecutor.toolDefinitions();

                boolean draftUpdated = false;
                boolean finished = false;
                for (int round = 0; round < MAX_TOOL_ROUNDS; round++) {
                    Map<String, Object> assistantMessage = llmClient.chatCompletion(messages, tools);
                    List<Map<String, Object>> toolCalls = extractToolCalls(assistantMessage);

                    if (toolCalls != null && !toolCalls.isEmpty()) {
                        persistAssistantToolCall(sessionId, assistantMessage, toolCalls);
                        messages.add(copyAssistantMessage(assistantMessage));

                        for (Map<String, Object> toolCall : toolCalls) {
                            String toolCallId = String.valueOf(toolCall.get("id"));
                            Map<String, Object> function = (Map<String, Object>) toolCall.get("function");
                            String toolName = String.valueOf(function.get("name"));
                            String arguments = String.valueOf(function.get("arguments"));

                            AiSceneToolExecutor.ToolResult result = toolExecutor.execute(toolName, arguments, sessionId);
                            if (result.draftUpdated()) {
                                draftUpdated = true;
                                sessionService.incrementDraftVersion(sessionId);
                            }

                            persistToolMessage(sessionId, toolCallId, toolName, result.content());
                            messages.add(Map.of(
                                    "role", "tool",
                                    "tool_call_id", toolCallId,
                                    "content", result.content()
                            ));
                        }
                        continue;
                    }

                    String content = assistantMessage.get("content") == null
                            ? ""
                            : String.valueOf(assistantMessage.get("content"));
                    if (content.isBlank()) {
                        content = "已完成场景更新，可点击预览查看效果。";
                    }

                    emitter.send(SseEmitter.event().name("message").data(content));
                    persistAssistantMessage(sessionId, content);
                    finished = true;
                    break;
                }

                if (!finished) {
                    String fallback = "场景修改轮次过多，请补充更具体的需求后重试。";
                    emitter.send(SseEmitter.event().name("message").data(fallback));
                    emitter.send(SseEmitter.event().name("done").data("[DONE]"));
                    persistAssistantMessage(sessionId, fallback);
                } else {
                    if (draftUpdated) {
                        emitter.send(SseEmitter.event().name("draft_updated").data("draft_updated"));
                    }
                    emitter.send(SseEmitter.event().name("done").data("[DONE]"));
                }

                sessionService.touchSession(sessionId);
                emitter.complete();
            } catch (Exception e) {
                log.error("AI scene chat error, sessionId={}", sessionId, e);
                try {
                    emitter.send(SseEmitter.event().name("error").data("AI服务暂时不可用"));
                } catch (IOException ignored) {
                }
                emitter.completeWithError(e);
            }
        }, aiTaskExecutor);

        return emitter;
    }

    private void saveUserMessage(Long sessionId, String content) {
        AiSceneMessage message = new AiSceneMessage();
        message.setSessionId(sessionId);
        message.setRole("user");
        message.setContent(content);
        message.setIsDeleted(0);
        message.setCreateTime(LocalDateTime.now());
        messageMapper.insert(message);
    }

    private void persistAssistantMessage(Long sessionId, String content) {
        AiSceneMessage message = new AiSceneMessage();
        message.setSessionId(sessionId);
        message.setRole("assistant");
        message.setContent(content);
        message.setIsDeleted(0);
        message.setCreateTime(LocalDateTime.now());
        messageMapper.insert(message);
    }

    private void persistAssistantToolCall(Long sessionId,
                                          Map<String, Object> assistantMessage,
                                          List<Map<String, Object>> toolCalls) throws Exception {
        AiSceneMessage message = new AiSceneMessage();
        message.setSessionId(sessionId);
        message.setRole("assistant");
        message.setContent(assistantMessage.get("content") == null
                ? ""
                : String.valueOf(assistantMessage.get("content")));
        message.setToolCallsJson(objectMapper.writeValueAsString(toolCalls));
        message.setIsDeleted(0);
        message.setCreateTime(LocalDateTime.now());
        messageMapper.insert(message);
    }

    private void persistToolMessage(Long sessionId, String toolCallId, String toolName, String content) {
        String stored = content;
        if (stored != null && stored.length() > 12000) {
            stored = stored.substring(0, 12000) + "\n...(内容已截断，完整结果仅在当轮工具调用中可用)";
        }
        AiSceneMessage message = new AiSceneMessage();
        message.setSessionId(sessionId);
        message.setRole("tool");
        message.setToolCallId(toolCallId);
        message.setToolName(toolName);
        message.setContent(stored == null ? "" : stored);
        message.setIsDeleted(0);
        message.setCreateTime(LocalDateTime.now());
        messageMapper.insert(message);
    }

    private List<Map<String, Object>> buildLlmMessages(Long sessionId) {
        List<AiSceneMessage> history = sessionService.listMessages(sessionId);
        int from = Math.max(0, history.size() - MAX_HISTORY_MESSAGES);
        List<AiSceneMessage> recent = history.subList(from, history.size());

        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", SYSTEM_PROMPT));

        for (AiSceneMessage msg : recent) {
            switch (msg.getRole()) {
                case "user" -> messages.add(Map.of("role", "user", "content", msg.getContent()));
                case "assistant" -> messages.add(buildAssistantMessage(msg));
                case "tool" -> messages.add(Map.of(
                        "role", "tool",
                        "tool_call_id", msg.getToolCallId(),
                        "content", msg.getContent()
                ));
                default -> {
                }
            }
        }
        return messages;
    }

    private Map<String, Object> buildAssistantMessage(AiSceneMessage msg) {
        Map<String, Object> message = new HashMap<>();
        message.put("role", "assistant");
        message.put("content", msg.getContent() == null ? "" : msg.getContent());
        if (StringUtils.hasText(msg.getToolCallsJson())) {
            try {
                List<Map<String, Object>> toolCalls = objectMapper.readValue(
                        msg.getToolCallsJson(), new TypeReference<>() {});
                message.put("tool_calls", toolCalls);
            } catch (Exception e) {
                log.warn("解析 tool_calls_json 失败: messageId={}", msg.getId(), e);
            }
        }
        return message;
    }

    private Map<String, Object> copyAssistantMessage(Map<String, Object> assistantMessage) {
        Map<String, Object> copy = new HashMap<>();
        copy.put("role", "assistant");
        copy.put("content", assistantMessage.get("content") == null ? "" : assistantMessage.get("content"));
        if (assistantMessage.get("tool_calls") != null) {
            copy.put("tool_calls", assistantMessage.get("tool_calls"));
        }
        return copy;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> extractToolCalls(Map<String, Object> assistantMessage) {
        Object toolCalls = assistantMessage.get("tool_calls");
        if (toolCalls instanceof List<?> list && !list.isEmpty()) {
            return (List<Map<String, Object>>) toolCalls;
        }
        return null;
    }
}

package com.cupk.module.ai.service;

import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.security.CurrentUserInfo;
import com.cupk.security.CurrentUserInfoHolder;
import com.cupk.module.ai.config.DeepSeekConfig;
import com.cupk.module.ai.dto.ToolResult;
import com.cupk.module.ai.entity.AiChatMessage;
import com.cupk.module.ai.tool.AiToolDefinitions;
import com.cupk.module.ai.tool.AiToolExecutor;
import com.cupk.module.ai.mapper.AiChatMessageMapper;
import com.cupk.module.ai.mapper.AiChatSessionMapper;
import com.cupk.module.challenge.entity.Chapter;
import com.cupk.module.challenge.entity.Level;
import com.cupk.module.challenge.entity.Question;
import com.cupk.module.challenge.mapper.ChapterMapper;
import com.cupk.module.challenge.mapper.LevelMapper;
import com.cupk.module.challenge.mapper.QuestionMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Slf4j
@Service
public class AiChatService {

    private final AiChatSessionMapper sessionMapper;
    private final AiChatMessageMapper messageMapper;
    private final AiSessionService sessionService;
    private final AiPaymentService paymentService;
    private final AiToolExecutor toolExecutor;
    private final DeepSeekConfig.DeepSeekProperties deepSeekProperties;
    private final TransactionTemplate transactionTemplate;
    private final Executor aiTaskExecutor;
    private final QuestionMapper questionMapper;
    private final LevelMapper levelMapper;
    private final ChapterMapper chapterMapper;

    public AiChatService(AiChatSessionMapper sessionMapper,
                         AiChatMessageMapper messageMapper,
                         AiSessionService sessionService,
                         AiPaymentService paymentService,
                         AiToolExecutor toolExecutor,
                         DeepSeekConfig.DeepSeekProperties deepSeekProperties,
                         TransactionTemplate transactionTemplate,
                         Executor aiTaskExecutor,
                         QuestionMapper questionMapper,
                         LevelMapper levelMapper,
                         ChapterMapper chapterMapper) {
        this.sessionMapper = sessionMapper;
        this.messageMapper = messageMapper;
        this.sessionService = sessionService;
        this.paymentService = paymentService;
        this.toolExecutor = toolExecutor;
        this.deepSeekProperties = deepSeekProperties;
        this.transactionTemplate = transactionTemplate;
        this.aiTaskExecutor = aiTaskExecutor;
        this.questionMapper = questionMapper;
        this.levelMapper = levelMapper;
        this.chapterMapper = chapterMapper;
    }

    private static final String STUDENT_SYSTEM_PROMPT =
            "你是 EduStar 平台的 AI 学习助手，擅长用中文回答学生的问题。回答应简洁、准确、友好。使用 Markdown 格式组织内容。" +
            "你可以通过以下工具帮助学生：" +
            "- navigate: 跳转到学生端页面" +
            "- join_class: 使用邀请码加入班级" +
            "- send_message: 给其他用户发送私信" +
            "- analyze_learning: 分析学生的学习数据并提供学习建议" +
            "当学生请求执行对应操作时，直接调用工具完成。";

    private static final String TEACHER_SYSTEM_PROMPT =
            "你是 EduStar 教学管理平台的 AI 管理助手，擅长用中文帮助教师进行教学管理操作。回答应简洁、准确、友好。使用 Markdown 格式组织内容。" +
            "你可以通过工具调用执行以下操作：" +
            "- 用户管理：list_users(查询)、create_user(创建)、delete_user(删除)" +
            "- 课程管理：list_courses、create_course、update_course、delete_course、toggle_course(上下架)" +
            "- 班级管理：list_classes、create_class、delete_class、add_student_to_class、remove_student_from_class" +
            "- Banner管理：list_banners、create_banner、update_banner、delete_banner、toggle_banner(启禁用)" +
            "- 公告管理：list_announcements、create_announcement、delete_announcement、toggle_announcement_publish" +
            "- 作业管理：list_homeworks、create_homework、delete_homework" +
            "- OJ题目管理：list_oj_problems、create_oj_problem、delete_oj_problem" +
            "- 论坛管理：list_forum_posts、delete_forum_post、toggle_forum_pin(置顶)" +
            "当用户请求执行某操作时，直接调用对应工具完成任务，然后用自然语言告知结果。";

    private static final class PendingToolCall {
        String id;
        String name;
        StringBuilder arguments = new StringBuilder();
    }

    // ==================== Public Endpoints ====================

    public SseEmitter chat(Integer userId, Integer sessionId, String userMessage, String roleName) {
        if (!"TEACHER".equals(roleName) && !paymentService.isUnlocked(userId)) {
            throw new BusinessException(ErrorCode.AI_NOT_UNLOCKED);
        }
        sessionService.getSessionDetail(sessionId, userId);

        SseEmitter emitter = new SseEmitter(120000L);
        emitter.onCompletion(() -> {});
        emitter.onTimeout(() -> {
            try { emitter.complete(); } catch (Exception ignored) {}
        });

        CurrentUserInfo currentUserInfo = CurrentUserInfoHolder.optional().orElse(null);

        CompletableFuture.runAsync(() -> {
            CurrentUserInfoHolder.set(currentUserInfo);
            try {
                String reply = transactionTemplate.execute(status -> {
                    AiChatMessage userMsg = new AiChatMessage();
                    userMsg.setSessionId(sessionId);
                    userMsg.setRole("user");
                    userMsg.setContent(userMessage);
                    messageMapper.insert(userMsg);

                    List<AiChatMessage> history = sessionService.getMessages(sessionId);
                    List<Map<String, Object>> messages = buildMessages(history, roleName);

                    String result = callDeepSeekWithTools(messages, emitter, userId, roleName);

                    saveAssistantMessage(sessionId, result);

                    com.cupk.module.ai.entity.AiChatSession session = sessionMapper.selectById(sessionId);
                    if (session != null && session.getTitle() != null
                            && session.getTitle().startsWith("聊天 ")) {
                        String title = userMessage.replace("\n", " ").replace("\r", "");
                        title = title.length() > 20 ? title.substring(0, 20) + "..." : title;
                        session.setTitle(title);
                        session.setUpdateTime(java.time.LocalDateTime.now());
                        sessionMapper.updateById(session);
                    }

                    return result;
                });

                emitter.complete();
            } catch (Exception e) {
                log.error("AI chat error", e);
                try {
                    emitter.send(SseEmitter.event().name("error").data("AI服务暂时不可用"));
                } catch (IOException ignored) {}
                emitter.completeWithError(e);
            } finally {
                CurrentUserInfoHolder.clear();
            }
        }, aiTaskExecutor);

        return emitter;
    }

    public SseEmitter explainSelectedText(Integer userId, String selectedText) {
        if (!paymentService.isUnlocked(userId)) {
            throw new BusinessException(ErrorCode.AI_NOT_UNLOCKED);
        }

        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", STUDENT_SYSTEM_PROMPT +
                "当学生选中了一段文字让你解释时，请用通俗易懂的语言解释这段文字的含义，如果涉及专业术语请一并说明。"));
        messages.add(Map.of("role", "user", "content", "请帮我解释以下文字的含义：\n\n" + selectedText));

        return streamOnly(messages);
    }

    public SseEmitter challengeHint(Integer userId, Integer levelId, Integer questionId, String description) {
        if (!paymentService.isUnlocked(userId)) {
            throw new BusinessException(ErrorCode.AI_NOT_UNLOCKED);
        }

        StringBuilder ctx = new StringBuilder();
        if (questionId != null) {
            Question q = questionMapper.selectById(questionId);
            if (q != null) {
                ctx.append("【题目】").append(q.getStem()).append("\n");
                ctx.append("【题型】").append("SINGLE_CHOICE".equals(q.getQuestionType()) ? "单选题" : "填空题").append("\n");
                ctx.append("【选项】");
                if (q.getOptionA() != null) ctx.append("A. ").append(q.getOptionA()).append("  ");
                if (q.getOptionB() != null) ctx.append("B. ").append(q.getOptionB()).append("  ");
                if (q.getOptionC() != null) ctx.append("C. ").append(q.getOptionC()).append("  ");
                if (q.getOptionD() != null) ctx.append("D. ").append(q.getOptionD());
                ctx.append("\n");
                ctx.append("【正确答案】").append(q.getCorrectAnswer()).append("\n");
                if (q.getExplanation() != null) ctx.append("【解析】").append(q.getExplanation()).append("\n");
                levelId = (levelId == null) ? q.getLevelId() : levelId;
            }
        }
        if (levelId != null) {
            Level level = levelMapper.selectById(levelId);
            if (level != null) {
                ctx.append("【所属关卡】").append(level.getLevelName()).append("\n");
                if (level.getChapterId() != null) {
                    Chapter chapter = chapterMapper.selectById(level.getChapterId());
                    if (chapter != null) ctx.append("【所属章节】").append(chapter.getChapterName()).append("\n");
                }
            }
        }
        if (description != null && !description.isEmpty()) ctx.append("【学生补充】").append(description).append("\n");

        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", STUDENT_SYSTEM_PROMPT +
                "当学生向你寻求闯关提示时，请给出引导性的思路和知识点提示，但不要直接给出完整答案。"));
        messages.add(Map.of("role", "user", "content",
                "我在做一道编程闯关题，请给我一些提示：\n\n" + ctx));

        return streamOnly(messages);
    }

    // ==================== Message Building ====================

    private List<Map<String, Object>> buildMessages(List<AiChatMessage> history, String roleName) {
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content",
                "TEACHER".equals(roleName) ? TEACHER_SYSTEM_PROMPT : STUDENT_SYSTEM_PROMPT));

        List<AiChatMessage> recent = history.size() > 20
                ? history.subList(history.size() - 20, history.size()) : history;
        for (AiChatMessage msg : recent) {
            messages.add(Map.of("role", (Object) msg.getRole(), "content", (Object) msg.getContent()));
        }

        return messages;
    }

    // ==================== Streaming ====================

    private SseEmitter streamOnly(List<Map<String, Object>> messages) {
        SseEmitter emitter = new SseEmitter(120000L);
        emitter.onCompletion(() -> {});
        emitter.onTimeout(() -> {
            try { emitter.complete(); } catch (Exception ignored) {}
        });

        CompletableFuture.runAsync(() -> {
            try {
                callDeepSeekStream(messages, emitter, false);
                emitter.complete();
            } catch (Exception e) {
                log.error("AI stream error", e);
                try {
                    emitter.send(SseEmitter.event().name("error").data("AI服务暂时不可用"));
                } catch (IOException ignored) {}
                emitter.completeWithError(e);
            }
        }, aiTaskExecutor);

        return emitter;
    }

    private String callDeepSeekWithTools(List<Map<String, Object>> messages, SseEmitter emitter,
                                          Integer userId, String roleName) {
        boolean hasTools = runStreamCall(messages, emitter, userId, roleName);

        if (!hasTools) {
            try { emitter.send(SseEmitter.event().name("done").data("[DONE]")); } catch (IOException ignored) {}
            return extractTextContent(messages);
        }

        // Second pass: send results back to DeepSeek for natural language summary
        String secondPassResponse;
        try {
            secondPassResponse = callDeepSeekStream(messages, emitter, false);
        } catch (Exception e) {
            log.error("Second-pass DeepSeek call failed", e);
            secondPassResponse = "";
        }

        return secondPassResponse;
    }

    /**
     * @return true if any tool calls were detected and executed
     */
    private boolean runStreamCall(List<Map<String, Object>> messages, SseEmitter emitter,
                                    Integer userId, String roleName) {
        List<PendingToolCall> pendingToolCalls = new ArrayList<>();

        String result = callDeepSeekStream(messages, emitter, true, pendingToolCalls, false, roleName);

        if (pendingToolCalls.isEmpty()) {
            // Add the assistant text response to messages
            if (!result.isEmpty()) {
                messages.add(Map.of("role", "assistant", "content", result));
            }
            return false;
        }

        // Execute tools
        List<ToolResult> toolResults = new ArrayList<>();
        for (PendingToolCall ptc : pendingToolCalls) {
            try {
                Map<String, Object> args = objectMapper.readValue(ptc.arguments.toString(), Map.class);
                ToolResult tr = toolExecutor.execute(ptc.name, args, userId, roleName);

                // Send tool result to frontend
                Map<String, Object> sseEvent = new LinkedHashMap<>();
                sseEvent.put("type", "tool_result");
                sseEvent.put("toolName", tr.getToolName());
                sseEvent.put("success", tr.isSuccess());
                sseEvent.put("message", tr.getMessage());
                if (tr.getData() != null) sseEvent.put("data", tr.getData());
                emitter.send(SseEmitter.event().name("tool_result").data(objectMapper.writeValueAsString(sseEvent)));

                // Navigate: send dedicated SSE event for frontend routing
                if ("navigate".equals(ptc.name) && tr.isSuccess() && tr.getData() != null) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> data = (Map<String, Object>) tr.getData();
                    Map<String, Object> navEvent = new LinkedHashMap<>();
                    navEvent.put("type", "navigate");
                    navEvent.put("path", data.get("path"));
                    emitter.send(SseEmitter.event().name("navigate")
                            .data(objectMapper.writeValueAsString(navEvent)));
                }

                toolResults.add(tr);
            } catch (Exception e) {
                log.error("Tool execution failed: {}", ptc.name, e);
                ToolResult tr = ToolResult.error(ptc.name, "工具执行异常: " + e.getMessage());
                toolResults.add(tr);
            }
        }

        // Add assistant message with tool_calls to history
        List<Map<String, Object>> toolCallsList = new ArrayList<>();
        for (PendingToolCall ptc : pendingToolCalls) {
            Map<String, Object> tc = new LinkedHashMap<>();
            tc.put("id", ptc.id);
            tc.put("type", "function");
            Map<String, String> func = new LinkedHashMap<>();
            func.put("name", ptc.name);
            func.put("arguments", ptc.arguments.toString());
            tc.put("function", func);
            toolCallsList.add(tc);
        }
        messages.add(Map.of("role", "assistant", "content", result != null ? result : "",
                "tool_calls", toolCallsList));

        // Add tool result messages
        for (int i = 0; i < toolResults.size(); i++) {
            ToolResult tr = toolResults.get(i);
            messages.add(Map.of("role", "tool",
                    "tool_call_id", pendingToolCalls.get(i).id,
                    "content", objectMapper.valueToTree(tr).toString()));
        }

        return true;
    }

    // ==================== DeepSeek HTTP ====================

    private String callDeepSeekStream(List<Map<String, Object>> messages, SseEmitter emitter,
                                       boolean withTools) {
        return callDeepSeekStream(messages, emitter, withTools, null, true, null);
    }

    private String callDeepSeekStream(List<Map<String, Object>> messages, SseEmitter emitter,
                                       boolean withTools, boolean sendDone) {
        return callDeepSeekStream(messages, emitter, withTools, null, sendDone, null);
    }

    /**
     * @param pendingToolCalls if non-null, captures tool call info instead of executing inline
     */
    private String callDeepSeekStream(List<Map<String, Object>> messages, SseEmitter emitter,
                                       boolean withTools, List<PendingToolCall> pendingToolCalls,
                                       String roleName) {
        return callDeepSeekStream(messages, emitter, withTools, pendingToolCalls, true, roleName);
    }

    private String callDeepSeekStream(List<Map<String, Object>> messages, SseEmitter emitter,
                                       boolean withTools, List<PendingToolCall> pendingToolCalls,
                                       boolean sendDone, String roleName) {
        try {
            java.net.URL url = new java.net.URL(deepSeekProperties.getApiUrl());
            java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Authorization", "Bearer " + deepSeekProperties.getApiKey());
            conn.setRequestProperty("Accept", "text/event-stream");
            conn.setDoOutput(true);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(120000);

            Map<String, Object> reqBody = new HashMap<>();
            reqBody.put("model", deepSeekProperties.getModel());
            reqBody.put("messages", messages);
            reqBody.put("stream", true);

            if (withTools) {
                reqBody.put("tools", buildToolsForRole(roleName));
            }

            String jsonBody = objectMapper.writeValueAsString(reqBody);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
            }

            int status = conn.getResponseCode();
            if (status != 200) {
                String errorBody = new String(conn.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
                throw new RuntimeException("DeepSeek API returned " + status + ": " + errorBody);
            }

            StringBuilder fullContent = new StringBuilder();
            Map<Integer, PendingToolCall> toolCallMap = new HashMap<>();

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.startsWith("data: ")) continue;
                    String data = line.substring(6);
                    if ("[DONE]".equals(data)) break;

                    try {
                        Map<String, Object> chunk = objectMapper.readValue(data, Map.class);
                        List<Map<String, Object>> choices = (List<Map<String, Object>>) chunk.get("choices");
                        if (choices == null || choices.isEmpty()) continue;

                        Map<String, Object> delta = (Map<String, Object>) choices.get(0).get("delta");
                        if (delta == null) continue;

                        List<Map<String, Object>> toolCalls = (List<Map<String, Object>>) delta.get("tool_calls");
                        if (toolCalls != null) {
                            for (Map<String, Object> tc : toolCalls) {
                                int idx = ((Number) tc.get("index")).intValue();
                                PendingToolCall ptc = toolCallsComputeIfAbsent(toolCallMap, idx);
                                String tcId = (String) tc.get("id");
                                if (tcId != null) ptc.id = tcId;

                                Map<String, Object> func = (Map<String, Object>) tc.get("function");
                                if (func != null) {
                                    String name = (String) func.get("name");
                                    if (name != null) ptc.name = name;
                                    String args = (String) func.get("arguments");
                                    if (args != null) ptc.arguments.append(args);
                                }
                            }
                            continue;
                        }

                        String token = (String) delta.get("content");
                        if (token == null || token.isEmpty()) continue;

                        fullContent.append(token);
                        emitter.send(SseEmitter.event().name("message").data(token));
                    } catch (Exception e) {
                        log.warn("Failed to parse SSE chunk: {}", data, e);
                    }
                }
            }

            if (pendingToolCalls != null) {
                // Return parsed tool calls to the caller for execution
                for (int i = 0; i < toolCallMap.size(); i++) {
                    PendingToolCall ptc = toolCallMap.get(i);
                    if (ptc != null && ptc.name != null) {
                        pendingToolCalls.add(ptc);
                    }
                }
            } else {
                // Legacy: execute navigate inline (for backward compat with explain/challenge-hint)
                for (PendingToolCall ptc : toolCallMap.values()) {
                    if ("navigate".equals(ptc.name) && ptc.arguments.length() > 0) {
                        Map<String, Object> argsMap = objectMapper.readValue(ptc.arguments.toString(), Map.class);
                        String path = (String) argsMap.get("path");
                        if (path != null) {
                            Map<String, String> navEvent = new HashMap<>();
                            navEvent.put("type", "navigate");
                            navEvent.put("path", path);
                            emitter.send(SseEmitter.event().name("navigate")
                                    .data(objectMapper.writeValueAsString(navEvent)));
                        }
                    }
                }
            }

            if (sendDone) {
                emitter.send(SseEmitter.event().name("done").data("[DONE]"));
            }
            return fullContent.toString();
        } catch (IOException e) {
            log.error("DeepSeek API call failed", e);
            throw new RuntimeException("AI服务调用失败", e);
        }
    }

    private static PendingToolCall toolCallsComputeIfAbsent(Map<Integer, PendingToolCall> map, int idx) {
        PendingToolCall ptc = map.get(idx);
        if (ptc == null) {
            ptc = new PendingToolCall();
            map.put(idx, ptc);
        }
        return ptc;
    }

    private String extractTextContent(List<Map<String, Object>> messages) {
        if (messages.isEmpty()) return "";
        Map<String, Object> last = messages.get(messages.size() - 1);
        Object content = last.get("content");
        return content instanceof String ? (String) content : "";
    }

    private List<Map<String, Object>> buildToolsForRole(String roleName) {
        boolean isTeacher = "TEACHER".equals(roleName);
        List<String> allowedNames = isTeacher
                ? AiToolDefinitions.ADMIN_TOOL_NAMES
                : AiToolDefinitions.STUDENT_TOOL_NAMES;

        List<Map<String, Object>> tools = new ArrayList<>();
        for (String name : allowedNames) {
            try {
                tools.add(objectMapper.readValue(AiToolDefinitions.getJson(name), Map.class));
            } catch (Exception e) {
                log.warn("Failed to parse tool JSON for: {}", name, e);
            }
        }
        return tools;
    }

    private final ObjectMapper objectMapper = new ObjectMapper();

    // ==================== Persistence ====================

    protected void saveAssistantMessage(Integer sessionId, String content) {
        AiChatMessage msg = new AiChatMessage();
        msg.setSessionId(sessionId);
        msg.setRole("assistant");
        msg.setContent(content);
        messageMapper.insert(msg);

        com.cupk.module.ai.entity.AiChatSession session = sessionMapper.selectById(sessionId);
        if (session != null) {
            session.setUpdateTime(java.time.LocalDateTime.now());
            sessionMapper.updateById(session);
        }
    }
}

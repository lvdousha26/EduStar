package com.cupk.module.ai.service;

import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.module.ai.config.DeepSeekConfig;
import com.cupk.module.ai.entity.AiChatMessage;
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
        this.deepSeekProperties = deepSeekProperties;
        this.transactionTemplate = transactionTemplate;
        this.aiTaskExecutor = aiTaskExecutor;
        this.questionMapper = questionMapper;
        this.levelMapper = levelMapper;
        this.chapterMapper = chapterMapper;
    }

    private static final String NAVIGATE_TOOL_JSON = """
            {
              "type": "function",
              "function": {
                "name": "navigate",
                "description": "跳转到学生端页面。当学生要求打开、前往、跳转某个页面时调用。",
                "parameters": {
                  "type": "object",
                  "properties": {
                    "path": {
                      "type": "string",
                      "enum": [
                        "/student/home","/student/courses","/student/challenges",
                        "/student/oj","/student/lab","/student/homeworks",
                        "/student/forum","/student/messages","/student/notices",
                        "/student/profile","/student/heatmap","/student/orders","/student/grades"
                      ]
                    }
                  },
                  "required": ["path"]
                }
              }
            }""";

    private static final String SYSTEM_PROMPT = "你是 EduStar 平台的 AI 学习助手，擅长用中文回答学生的问题。回答应简洁、准确、友好。使用 Markdown 格式组织内容。当学生要求跳转到某个页面时，调用 navigate 工具完成跳转，跳转后给出一句简短的确认。";

    public SseEmitter chat(Integer userId, Integer sessionId, String userMessage) {
        if (!paymentService.isUnlocked(userId)) {
            throw new BusinessException(ErrorCode.AI_NOT_UNLOCKED);
        }
        sessionService.getSessionDetail(sessionId, userId);

        SseEmitter emitter = new SseEmitter(120000L);
        emitter.onCompletion(() -> {});
        emitter.onTimeout(() -> {
            try { emitter.complete(); } catch (Exception ignored) {}
        });

        CompletableFuture.runAsync(() -> {
            try {
                String reply = transactionTemplate.execute(status -> {
                    AiChatMessage userMsg = new AiChatMessage();
                    userMsg.setSessionId(sessionId);
                    userMsg.setRole("user");
                    userMsg.setContent(userMessage);
                    messageMapper.insert(userMsg);

                    List<AiChatMessage> history = sessionService.getMessages(sessionId);
                    List<Map<String, String>> messages = buildMessages(history);

                    String result = callDeepSeekStream(messages, emitter);

                    saveAssistantMessage(sessionId, result);

                    // 首次对话后，用用户第一条消息作为会话标题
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
                } catch (IOException ignored) {
                }
                emitter.completeWithError(e);
            }
        }, aiTaskExecutor);

        return emitter;
    }

    public SseEmitter explainSelectedText(Integer userId, String selectedText) {
        if (!paymentService.isUnlocked(userId)) {
            throw new BusinessException(ErrorCode.AI_NOT_UNLOCKED);
        }

        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> system = new HashMap<>();
        system.put("role", "system");
        system.put("content", SYSTEM_PROMPT + "当学生选中了一段文字让你解释时，请用通俗易懂的语言解释这段文字的含义，如果涉及专业术语请一并说明。");
        messages.add(system);

        Map<String, String> user = new HashMap<>();
        user.put("role", "user");
        user.put("content", "请帮我解释以下文字的含义：\n\n" + selectedText);
        messages.add(user);

        SseEmitter emitter = new SseEmitter(120000L);
        emitter.onCompletion(() -> {});
        emitter.onTimeout(() -> {
            try { emitter.complete(); } catch (Exception ignored) {}
        });

        CompletableFuture.runAsync(() -> {
            try {
                callDeepSeekStream(messages, emitter);
                emitter.complete();
            } catch (Exception e) {
                log.error("AI explain error", e);
                try {
                    emitter.send(SseEmitter.event().name("error").data("AI服务暂时不可用"));
                } catch (IOException ignored) {
                }
                emitter.completeWithError(e);
            }
        }, aiTaskExecutor);

        return emitter;
    }

    public SseEmitter challengeHint(Integer userId, Integer levelId, Integer questionId, String description) {
        if (!paymentService.isUnlocked(userId)) {
            throw new BusinessException(ErrorCode.AI_NOT_UNLOCKED);
        }

        // 从数据库查询完整题目、关卡、章节信息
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
                if (q.getExplanation() != null) {
                    ctx.append("【解析】").append(q.getExplanation()).append("\n");
                }
                levelId = (levelId == null) ? q.getLevelId() : levelId;
            }
        }
        if (levelId != null) {
            Level level = levelMapper.selectById(levelId);
            if (level != null) {
                ctx.append("【所属关卡】").append(level.getLevelName()).append("\n");
                if (level.getChapterId() != null) {
                    Chapter chapter = chapterMapper.selectById(level.getChapterId());
                    if (chapter != null) {
                        ctx.append("【所属章节】").append(chapter.getChapterName()).append("\n");
                    }
                }
            }
        }
        if (description != null && !description.isEmpty()) {
            ctx.append("【学生补充】").append(description).append("\n");
        }

        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> system = new HashMap<>();
        system.put("role", "system");
        system.put("content", SYSTEM_PROMPT
                + "当学生向你寻求闯关提示时，请给出引导性的思路和知识点提示，但不要直接给出完整答案。"
                + "题干中已附有正确答案和官方解析，你可以据此给出更精准的知识点引导，"
                + "帮助学生理解相关概念和解题思路，而不是直接告诉学生选哪个选项。");
        messages.add(system);

        Map<String, String> user = new HashMap<>();
        user.put("role", "user");
        user.put("content", "我在做一道编程闯关题，请给我一些提示，帮助我理解题目背后的知识点和解题思路：\n\n" + ctx);
        messages.add(user);

        SseEmitter emitter = new SseEmitter(120000L);
        emitter.onCompletion(() -> {});
        emitter.onTimeout(() -> {
            try { emitter.complete(); } catch (Exception ignored) {}
        });

        CompletableFuture.runAsync(() -> {
            try {
                callDeepSeekStream(messages, emitter);
                emitter.complete();
            } catch (Exception e) {
                log.error("AI challenge hint error", e);
                try {
                    emitter.send(SseEmitter.event().name("error").data("AI服务暂时不可用"));
                } catch (IOException ignored) {
                }
                emitter.completeWithError(e);
            }
        }, aiTaskExecutor);

        return emitter;
    }

    private List<Map<String, String>> buildMessages(List<AiChatMessage> history) {
        List<Map<String, String>> messages = new ArrayList<>();

        Map<String, String> system = new HashMap<>();
        system.put("role", "system");
        system.put("content", SYSTEM_PROMPT);
        messages.add(system);

        List<AiChatMessage> recent = history.size() > 20 ? history.subList(history.size() - 20, history.size()) : history;
        for (AiChatMessage msg : recent) {
            Map<String, String> m = new HashMap<>();
            m.put("role", msg.getRole());
            m.put("content", msg.getContent());
            messages.add(m);
        }

        return messages;
    }

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String callDeepSeekStream(List<Map<String, String>> messages, SseEmitter emitter) {
        return callDeepSeekStream(messages, emitter, true);
    }

    private String callDeepSeekStream(List<Map<String, String>> messages, SseEmitter emitter, boolean withTools) {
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
                reqBody.put("tools", List.of(objectMapper.readValue(NAVIGATE_TOOL_JSON, Map.class)));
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
            Map<Integer, StringBuilder> toolCallArgs = new HashMap<>();
            Map<Integer, String> toolCallNames = new HashMap<>();

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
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

                        // 处理 tool_calls
                        List<Map<String, Object>> toolCalls = (List<Map<String, Object>>) delta.get("tool_calls");
                        if (toolCalls != null) {
                            for (Map<String, Object> tc : toolCalls) {
                                int idx = ((Number) tc.get("index")).intValue();
                                Map<String, Object> func = (Map<String, Object>) tc.get("function");
                                if (func != null) {
                                    String name = (String) func.get("name");
                                    if (name != null) {
                                        toolCallNames.put(idx, name);
                                        toolCallArgs.put(idx, new StringBuilder());
                                    }
                                    String args = (String) func.get("arguments");
                                    if (args != null) {
                                        toolCallArgs.computeIfAbsent(idx, k -> new StringBuilder()).append(args);
                                    }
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

            // 处理完成后的 tool_call 执行
            for (Map.Entry<Integer, String> entry : toolCallNames.entrySet()) {
                int idx = entry.getKey();
                String name = entry.getValue();
                StringBuilder argsBuilder = toolCallArgs.get(idx);
                if ("navigate".equals(name) && argsBuilder != null && argsBuilder.length() > 0) {
                    Map<String, Object> argsMap = objectMapper.readValue(argsBuilder.toString(), Map.class);
                    String path = (String) argsMap.get("path");
                    if (path != null) {
                        Map<String, String> navEvent = new HashMap<>();
                        navEvent.put("type", "navigate");
                        navEvent.put("path", path);
                        emitter.send(SseEmitter.event().name("navigate").data(objectMapper.writeValueAsString(navEvent)));
                    }
                }
            }

            emitter.send(SseEmitter.event().name("done").data("[DONE]"));
            return fullContent.toString();
        } catch (IOException e) {
            log.error("DeepSeek API call failed", e);
            throw new RuntimeException("AI服务调用失败", e);
        }
    }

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

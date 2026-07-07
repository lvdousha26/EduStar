package com.cupk.module.aiscene.service;

import com.cupk.module.aiscene.dto.AiSceneChatResponseVO;
import com.cupk.module.aiscene.dto.AiSceneForkInfo;
import com.cupk.module.aiscene.dto.AiSceneToolStepVO;
import com.cupk.module.aiscene.entity.AiSceneMessage;
import com.cupk.module.aiscene.mapper.AiSceneMessageMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiSceneChatService {

    private static final int MAX_HISTORY_MESSAGES = 30;

    private static final String SYSTEM_PROMPT = """
            你是 EduStar 平台的算法场景创作助手，帮助学生编写可在实验室中运行的 .scene.js 动画场景文件。

            工作方式：
            1. 使用工具读取 SCENE-SDK.md、官方示例和 sdk-src-code 源码，确保 API 用法正确。
            2. 修改场景时，优先用 patch_draft 做局部替换；仅从零创建或大规模重构时用 write_draft 写入完整草稿。
            3. patch_draft 的 old_text 必须与草稿完全一致（含空格与换行），且只能唯一匹配一处；不确定时先 read_draft。
            4. 每次 write_draft 必须输出完整可运行文件，包含 export const meta、createScene(engine, sdk)，推荐包含 cleanup。
            5. 优先使用 createScene(engine, sdk) 并从 sdk 解构 API，不要 import 外部包。
            6. 修改前先 read_draft 了解当前内容；不确定 API 时先 read_sdk_source 或 read_example。
            7. 用中文与用户交流，说明做了什么、如何预览、还需要什么信息。

            场景契约要点：
            - 必须在 export const meta 中声明 meta.input，否则实验室右侧不会出现输入框
            - meta.input.type 只能是 numbers、heap-values、step、array2d、linkedlist、grid、matrix 之一
            - meta.id 由系统自动分配并保持全局唯一，请勿修改 meta.id
            - meta.name 由用户在发布时命名；改编草稿中可能带「（副本）」后缀，发布前无需改名
            - 图遍历/BFS/DFS/Dijkstra 等需要起点时：meta.input 用 type:'numbers'，maxCount:1，min:0，max:顶点数-1，description 说明格式
            - run() 内校验失败必须 return {ok:false, error:'...'}，不要 throw；这类错误是用户输入问题，不是场景 bug
            - registerSceneApi 需提供 isBusy、stop、run；run({values}) 从 values 字符串解析；可用 sdk.parseNumberList 解析数字
            - 图边用 Link.reference，节点须先 engine.addGameObject 后再 connect，勿对未挂载对象建 Link
            - 动画用 engine.startCoroutine 与 yield 等待
            - 从数组/可视化列表中移除 GameObject 后，须对已不再使用的节点调用 destroy()，避免残留对象继续渲染或占用资源
            """;

    private static final String FORK_CONTEXT_TEMPLATE = """

            底板场景说明（当前会话）：
            - 草稿已从场景「%s」（原 id: %s）复制而来，已包含完整可运行代码（约 %d 字符）。
            - meta.id 已自动分配为临时唯一标识 %s；发布时系统会再次生成正式 id，请勿修改 meta.id。
            - meta.name 已标注「（副本）」；用户发布时会自行输入场景名称。
            - 优先使用 patch_draft 做局部修改，不要从零重写；修改前务必 read_draft 了解现有实现。
            - 若 read_draft 内容像空白模板（如 id 为 ai-draft），说明草稿未正确加载，请立即调用 read_base_scene 读取底板源码并用 write_draft 写入。
            """;

    private final AiSceneSessionService sessionService;
    private final AiSceneDraftService draftService;
    private final AiSceneMessageMapper messageMapper;
    private final AiSceneLlmClient llmClient;
    private final AiSceneToolExecutor toolExecutor;
    private final TransactionTemplate transactionTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AiSceneChatResponseVO chat(Integer userId, Long sessionId, String userMessage) {
        if (!StringUtils.hasText(userMessage)) {
            throw new IllegalArgumentException("消息不能为空");
        }
        sessionService.requireEditableSession(sessionId, userId);

        transactionTemplate.executeWithoutResult(status -> saveUserMessage(sessionId, userMessage.trim()));

        List<Map<String, Object>> messages = buildLlmMessages(sessionId);
        List<Map<String, Object>> tools = AiSceneToolExecutor.toolDefinitions();
        List<AiSceneToolStepVO> steps = new ArrayList<>();
        boolean draftUpdated = false;

        while (true) {
            Map<String, Object> assistantMessage = llmClient.chatCompletion(messages, tools);
            List<Map<String, Object>> toolCalls = extractToolCalls(assistantMessage);

            if (toolCalls != null && !toolCalls.isEmpty()) {
                try {
                    persistAssistantToolCall(sessionId, assistantMessage, toolCalls);
                } catch (Exception e) {
                    throw new RuntimeException("保存工具调用记录失败", e);
                }
                messages.add(copyAssistantMessage(assistantMessage));

                for (Map<String, Object> toolCall : toolCalls) {
                    String toolCallId = String.valueOf(toolCall.get("id"));
                    Map<String, Object> function = (Map<String, Object>) toolCall.get("function");
                    String toolName = String.valueOf(function.get("name"));
                    String arguments = String.valueOf(function.get("arguments"));
                    String label = toolLabel(toolName, arguments);

                    AiSceneToolExecutor.ToolResult result = toolExecutor.execute(toolName, arguments, sessionId);
                    if (result.draftUpdated()) {
                        draftUpdated = true;
                        sessionService.incrementDraftVersion(sessionId);
                    }

                    steps.add(AiSceneToolStepVO.builder()
                            .stepId(toolCallId)
                            .tool(toolName)
                            .label(label)
                            .status("done")
                            .summary(summarizeToolResult(toolName, result.content()))
                            .build());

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
                content = draftUpdated
                        ? "场景草稿已更新，画布将自动加载最新版本。"
                        : "已完成处理，如需继续请告诉我。";
            }
            persistAssistantMessage(sessionId, content);
            sessionService.touchSession(sessionId);

            return AiSceneChatResponseVO.builder()
                    .content(content)
                    .draftUpdated(draftUpdated)
                    .steps(steps)
                    .build();
        }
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
        if (stored != null && stored.length() > 12000
                && !"read_draft".equals(toolName)
                && !"read_base_scene".equals(toolName)) {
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
        int from = alignHistoryWindowStart(history, Math.max(0, history.size() - MAX_HISTORY_MESSAGES));
        List<AiSceneMessage> recent = history.subList(from, history.size());

        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", buildSystemPrompt(sessionId)));

        Set<String> pendingToolCallIds = Set.of();
        boolean awaitingToolResponses = false;

        for (AiSceneMessage msg : recent) {
            switch (msg.getRole()) {
                case "user" -> {
                    awaitingToolResponses = false;
                    pendingToolCallIds = Set.of();
                    messages.add(Map.of("role", "user", "content", nullToEmpty(msg.getContent())));
                }
                case "assistant" -> {
                    Map<String, Object> assistantMsg = buildAssistantMessage(msg);
                    Set<String> toolCallIds = extractToolCallIds(assistantMsg);
                    if (!toolCallIds.isEmpty()) {
                        awaitingToolResponses = true;
                        pendingToolCallIds = new HashSet<>(toolCallIds);
                    } else {
                        awaitingToolResponses = false;
                        pendingToolCallIds = Set.of();
                    }
                    messages.add(assistantMsg);
                }
                case "tool" -> {
                    String toolCallId = msg.getToolCallId();
                    if (awaitingToolResponses
                            && toolCallId != null
                            && pendingToolCallIds.contains(toolCallId)) {
                        messages.add(Map.of(
                                "role", "tool",
                                "tool_call_id", toolCallId,
                                "content", resolveToolMessageContent(sessionId, msg)
                        ));
                        Set<String> remaining = new HashSet<>(pendingToolCallIds);
                        remaining.remove(toolCallId);
                        pendingToolCallIds = remaining;
                        if (remaining.isEmpty()) {
                            awaitingToolResponses = false;
                        }
                    } else {
                        log.warn("跳过无匹配的 tool 消息: messageId={}, toolCallId={}",
                                msg.getId(), toolCallId);
                    }
                }
                default -> {
                }
            }
        }
        return messages;
    }

    private int alignHistoryWindowStart(List<AiSceneMessage> history, int from) {
        while (from < history.size() && "tool".equals(history.get(from).getRole())) {
            from++;
        }
        while (from < history.size()) {
            AiSceneMessage msg = history.get(from);
            if (!"assistant".equals(msg.getRole()) || !StringUtils.hasText(msg.getToolCallsJson())) {
                break;
            }
            int next = from + 1;
            if (next < history.size() && "tool".equals(history.get(next).getRole())) {
                break;
            }
            from++;
        }
        return from;
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    @SuppressWarnings("unchecked")
    private Set<String> extractToolCallIds(Map<String, Object> assistantMessage) {
        Set<String> ids = new HashSet<>();
        Object toolCalls = assistantMessage.get("tool_calls");
        if (!(toolCalls instanceof List<?> list)) {
            return ids;
        }
        for (Object item : list) {
            if (item instanceof Map<?, ?> toolCall && toolCall.get("id") != null) {
                ids.add(String.valueOf(toolCall.get("id")));
            }
        }
        return ids;
    }

    private String buildSystemPrompt(Long sessionId) {
        StringBuilder prompt = new StringBuilder(SYSTEM_PROMPT);
        draftService.readForkInfo(sessionId).ifPresent(fork -> prompt.append(formatForkContext(sessionId, fork)));
        return prompt.toString();
    }

    private String formatForkContext(Long sessionId, AiSceneForkInfo fork) {
        String baseName = fork.getBaseSceneName() == null ? "未知场景" : fork.getBaseSceneName();
        String baseId = fork.getBaseSceneId() == null ? "unknown" : fork.getBaseSceneId();
        String forkedId = fork.getForkedMetaId() == null ? "unknown" : fork.getForkedMetaId();
        long draftSize = draftService.draftSize(sessionId);
        return String.format(FORK_CONTEXT_TEMPLATE, baseName, baseId, draftSize, forkedId);
    }

    private String resolveToolMessageContent(Long sessionId, AiSceneMessage msg) {
        if ("read_draft".equals(msg.getToolName())) {
            try {
                return draftService.readDraft(sessionId);
            } catch (Exception e) {
                log.warn("重建 read_draft 工具消息失败: sessionId={}", sessionId, e);
            }
        }
        if ("read_base_scene".equals(msg.getToolName())) {
            try {
                return toolExecutor.execute("read_base_scene", "{}", sessionId).content();
            } catch (Exception e) {
                log.warn("重建 read_base_scene 工具消息失败: sessionId={}", sessionId, e);
            }
        }
        return msg.getContent() == null ? "" : msg.getContent();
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

    private String toolLabel(String toolName, String arguments) {
        return switch (toolName) {
            case "read_sdk_doc" -> "读取 SDK 文档 SCENE-SDK.md";
            case "list_examples" -> "列出官方示例场景";
            case "read_example" -> "读取示例：" + extractArgPreview(arguments, "name");
            case "list_sdk_sources" -> "浏览 SDK 源码目录" + prefixHint(arguments);
            case "read_sdk_source" -> "读取 SDK 源码：" + extractArgPreview(arguments, "path");
            case "read_draft" -> "读取当前场景草稿";
            case "read_base_scene" -> "读取底板场景源码";
            case "patch_draft" -> "局部修改场景草稿";
            case "write_draft" -> "写入场景草稿";
            default -> "执行工具 " + toolName;
        };
    }

    private String prefixHint(String arguments) {
        String prefix = extractArgPreview(arguments, "prefix");
        return StringUtils.hasText(prefix) ? "（" + prefix + "）" : "";
    }

    private String extractArgPreview(String arguments, String key) {
        if (!StringUtils.hasText(arguments)) {
            return "";
        }
        try {
            Map<String, Object> args = objectMapper.readValue(arguments, Map.class);
            Object value = args.get(key);
            if (value == null) {
                return "";
            }
            String text = String.valueOf(value);
            return text.length() > 48 ? text.substring(0, 48) + "…" : text;
        } catch (Exception e) {
            return "";
        }
    }

    private String summarizeToolResult(String toolName, String result) {
        if (!StringUtils.hasText(result)) {
            return "完成";
        }
        if ("write_draft".equals(toolName) || "patch_draft".equals(toolName)) {
            return result;
        }
        int len = result.length();
        if (len > 80) {
            return "已获取 " + len + " 字符";
        }
        return result.replace("\n", " ");
    }
}

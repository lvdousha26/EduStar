package com.cupk.module.aiscene.service;

import com.cupk.module.ai.config.DeepSeekConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiSceneLlmClient {

    private final DeepSeekConfig.DeepSeekProperties deepSeekProperties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 非流式调用 DeepSeek（支持 tools），返回完整 assistant message。
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> chatCompletion(List<Map<String, Object>> messages,
                                              List<Map<String, Object>> tools) {
        return chatCompletionStream(messages, tools, token -> {});
    }

    /**
     * 流式调用 DeepSeek（支持 tools），边收 token 边回调，返回完整 assistant message。
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> chatCompletionStream(List<Map<String, Object>> messages,
                                                    List<Map<String, Object>> tools,
                                                    Consumer<String> onContentToken) {
        try {
            java.net.URL url = new java.net.URL(deepSeekProperties.getApiUrl());
            java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Authorization", "Bearer " + deepSeekProperties.getApiKey());
            conn.setRequestProperty("Accept", "text/event-stream");
            conn.setDoOutput(true);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(180000);

            Map<String, Object> reqBody = new HashMap<>();
            reqBody.put("model", deepSeekProperties.getModel());
            reqBody.put("messages", messages);
            reqBody.put("stream", true);
            if (tools != null && !tools.isEmpty()) {
                reqBody.put("tools", tools);
            }

            String jsonBody = objectMapper.writeValueAsString(reqBody);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
            }

            int status = conn.getResponseCode();
            if (status != 200) {
                String errorBody = conn.getErrorStream() != null
                        ? new String(conn.getErrorStream().readAllBytes(), StandardCharsets.UTF_8)
                        : "";
                throw new RuntimeException("DeepSeek API returned " + status + ": " + errorBody);
            }

            StringBuilder content = new StringBuilder();
            Map<Integer, ToolCallBuilder> toolCallBuilders = new LinkedHashMap<>();

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.startsWith("data: ")) {
                        continue;
                    }
                    String data = line.substring(6);
                    if ("[DONE]".equals(data)) {
                        break;
                    }
                    try {
                        Map<String, Object> chunk = objectMapper.readValue(data, Map.class);
                        List<Map<String, Object>> choices = (List<Map<String, Object>>) chunk.get("choices");
                        if (choices == null || choices.isEmpty()) {
                            continue;
                        }
                        Map<String, Object> delta = (Map<String, Object>) choices.get(0).get("delta");
                        if (delta == null) {
                            continue;
                        }

                        String token = (String) delta.get("content");
                        if (StringUtils.hasText(token)) {
                            content.append(token);
                            onContentToken.accept(token);
                        }

                        Object toolCallsObj = delta.get("tool_calls");
                        if (toolCallsObj instanceof List<?> toolCallDeltas) {
                            mergeToolCallDeltas(toolCallBuilders, toolCallDeltas);
                        }
                    } catch (Exception e) {
                        log.warn("Failed to parse SSE chunk: {}", data, e);
                    }
                }
            }

            return buildAssistantMessage(content.toString(), toolCallBuilders);
        } catch (IOException e) {
            log.error("DeepSeek streaming API call failed", e);
            throw new RuntimeException("AI服务调用失败", e);
        }
    }

    @SuppressWarnings("unchecked")
    private void mergeToolCallDeltas(Map<Integer, ToolCallBuilder> builders, List<?> toolCallDeltas) {
        for (Object item : toolCallDeltas) {
            if (!(item instanceof Map<?, ?> rawDelta)) {
                continue;
            }
            Object indexObj = rawDelta.get("index");
            if (indexObj == null) {
                continue;
            }
            int index = indexObj instanceof Number number ? number.intValue() : Integer.parseInt(String.valueOf(indexObj));
            ToolCallBuilder builder = builders.computeIfAbsent(index, ignored -> new ToolCallBuilder());

            Object id = rawDelta.get("id");
            if (id != null) {
                builder.id = String.valueOf(id);
            }

            Object functionObj = rawDelta.get("function");
            if (functionObj instanceof Map<?, ?> function) {
                Object name = function.get("name");
                if (name != null) {
                    builder.name = String.valueOf(name);
                }
                Object arguments = function.get("arguments");
                if (arguments != null) {
                    builder.arguments.append(arguments);
                }
            }
        }
    }

    private Map<String, Object> buildAssistantMessage(String content, Map<Integer, ToolCallBuilder> toolCallBuilders) {
        Map<String, Object> message = new HashMap<>();
        message.put("role", "assistant");
        message.put("content", content == null ? "" : content);

        if (!toolCallBuilders.isEmpty()) {
            List<Map<String, Object>> toolCalls = new ArrayList<>();
            for (Map.Entry<Integer, ToolCallBuilder> entry : toolCallBuilders.entrySet()) {
                ToolCallBuilder builder = entry.getValue();
                Map<String, Object> function = new HashMap<>();
                function.put("name", builder.name == null ? "" : builder.name);
                function.put("arguments", builder.arguments.toString());

                Map<String, Object> toolCall = new HashMap<>();
                toolCall.put("id", builder.id == null ? "call_" + entry.getKey() : builder.id);
                toolCall.put("type", "function");
                toolCall.put("function", function);
                toolCalls.add(toolCall);
            }
            message.put("tool_calls", toolCalls);
        }
        return message;
    }

    private static final class ToolCallBuilder {
        private String id;
        private String name;
        private final StringBuilder arguments = new StringBuilder();
    }
}

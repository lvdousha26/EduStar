package com.cupk.module.aiscene.service;

import com.cupk.module.ai.config.DeepSeekConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiSceneLlmClient {

    private final DeepSeekConfig.DeepSeekProperties deepSeekProperties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @SuppressWarnings("unchecked")
    public Map<String, Object> chatCompletion(List<Map<String, Object>> messages,
                                              List<Map<String, Object>> tools) {
        try {
            java.net.URL url = new java.net.URL(deepSeekProperties.getApiUrl());
            java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Authorization", "Bearer " + deepSeekProperties.getApiKey());
            conn.setDoOutput(true);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(180000);

            Map<String, Object> reqBody = new HashMap<>();
            reqBody.put("model", deepSeekProperties.getModel());
            reqBody.put("messages", messages);
            reqBody.put("stream", false);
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

            Map<String, Object> response = objectMapper.readValue(conn.getInputStream(), Map.class);
            List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
            if (choices == null || choices.isEmpty()) {
                throw new RuntimeException("DeepSeek API 返回空 choices");
            }
            return (Map<String, Object>) choices.get(0).get("message");
        } catch (IOException e) {
            log.error("DeepSeek API call failed", e);
            throw new RuntimeException("AI服务调用失败", e);
        }
    }

    @SuppressWarnings("unchecked")
    public String chatCompletionStream(List<Map<String, Object>> messages, SseEmitter emitter) {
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

            StringBuilder fullContent = new StringBuilder();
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
                        if (token == null || token.isEmpty()) {
                            continue;
                        }
                        fullContent.append(token);
                        emitter.send(SseEmitter.event().name("message").data(token));
                    } catch (Exception e) {
                        log.warn("Failed to parse SSE chunk: {}", data, e);
                    }
                }
            }

            emitter.send(SseEmitter.event().name("done").data("[DONE]"));
            return fullContent.toString();
        } catch (IOException e) {
            log.error("DeepSeek streaming API call failed", e);
            throw new RuntimeException("AI服务调用失败", e);
        }
    }
}

package com.cupk.module.scene.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

/**
 * 从 scene.js 文件中解析 export const meta = {...} 的工具类。
 * <p>
 * 处理思路：
 * 1. 定位 "export const meta = " 起始位置
 * 2. 用括号深度计数找到完整的对象字面量
 * 3. 将 JS 对象字面量转换为合法 JSON
 * 4. 用 Jackson 解析
 */
@Slf4j
public final class SceneMetaParser {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private SceneMetaParser() {
    }

    /**
     * 从 JS 源码中解析 meta 对象，返回 Jackson JsonNode。
     *
     * @param jsContent scene.js 文件完整内容
     * @return 解析后的 meta JsonNode，解析失败返回 null
     */
    public static JsonNode parseMeta(String jsContent) {
        if (jsContent == null || jsContent.isEmpty()) {
            return null;
        }

        // 1. 找到 "export const meta ="
        int startIdx = jsContent.indexOf("export const meta");
        if (startIdx == -1) {
            log.debug("未找到 export const meta");
            return null;
        }

        // 跳过 "export const meta" 之后找到 =
        int eqIdx = jsContent.indexOf('=', startIdx);
        if (eqIdx == -1) {
            return null;
        }

        // 找到 {
        int braceStart = jsContent.indexOf('{', eqIdx);
        if (braceStart == -1) {
            return null;
        }

        // 2. 括号深度计数提取对象字面量
        int braceEnd = findMatchingBrace(jsContent, braceStart);
        if (braceEnd == -1) {
            log.debug("无法找到匹配的 }");
            return null;
        }

        String objectLiteral = jsContent.substring(braceStart, braceEnd + 1);

        // 3. JS → JSON
        String json = jsObjectToJson(objectLiteral);

        // 4. 解析
        try {
            return MAPPER.readTree(json);
        } catch (Exception e) {
            log.warn("meta JSON 解析失败: {}", e.getMessage());
            log.debug("转换后的 JSON: {}", json);
            return null;
        }
    }

    /**
     * 找到与 start 处 { 匹配的 }
     */
    private static int findMatchingBrace(String content, int start) {
        int depth = 0;
        boolean inString = false;
        char stringChar = 0;
        boolean inLineComment = false;
        boolean inBlockComment = false;

        for (int i = start; i < content.length(); i++) {
            char c = content.charAt(i);
            char prev = i > 0 ? content.charAt(i - 1) : 0;

            // 注释处理
            if (!inString) {
                if (!inBlockComment && c == '/' && i + 1 < content.length()) {
                    char next = content.charAt(i + 1);
                    if (next == '/') {
                        inLineComment = true;
                        i++;
                        continue;
                    }
                    if (next == '*') {
                        inBlockComment = true;
                        i++;
                        continue;
                    }
                }
                if (inBlockComment && c == '*' && i + 1 < content.length() && content.charAt(i + 1) == '/') {
                    inBlockComment = false;
                    i++;
                    continue;
                }
                if (inLineComment && c == '\n') {
                    inLineComment = false;
                }
            }

            if (inLineComment || inBlockComment) {
                continue;
            }

            // 字符串处理
            if (!inString && (c == '"' || c == '\'' || c == '`')) {
                inString = true;
                stringChar = c;
                continue;
            }
            if (inString) {
                if (c == stringChar && prev != '\\') {
                    inString = false;
                }
                continue;
            }

            // 括号计数
            if (c == '{') {
                depth++;
            }
            if (c == '}') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }

        return -1;
    }

    /**
     * 将 JS 对象字面量字符串转换为合法 JSON。
     */
    static String jsObjectToJson(String js) {
        // 1. 移除单行注释 //...
        js = js.replaceAll("//[^\n]*", "");
        // 2. 移除多行注释 /* ... */
        js = js.replaceAll("/\\*[\\s\\S]*?\\*/", "");

        // 3. 处理字符串：先将所有字符串替换为占位符，避免内容被误改
        //    收集所有字符串
        java.util.List<String> strings = new java.util.ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean inString = false;
        char stringChar = 0;

        for (int i = 0; i < js.length(); i++) {
            char c = js.charAt(i);
            char prev = i > 0 ? js.charAt(i - 1) : 0;

            if (!inString && (c == '"' || c == '\'' || c == '`')) {
                inString = true;
                stringChar = c;
                sb.append("\u0000S").append(strings.size()).append("S\u0000");
                strings.add(c == '\'' ? "\"" + "" : "\""); // start collecting
                continue;
            }
            if (inString) {
                if (c == stringChar && prev != '\\') {
                    inString = false;
                    // Close the string: wrap collected content in double quotes
                    strings.set(strings.size() - 1,
                            "\"" + escapeJsonString(strings.get(strings.size() - 1).substring(1)) + "\"");
                    continue;
                }
                // Collect string content
                String current = strings.get(strings.size() - 1);
                strings.set(strings.size() - 1, current + c);
                continue;
            }
            sb.append(c);
        }

        String result = sb.toString();

        // 4. 为无引号的 key 加引号: word:
        result = result.replaceAll("(\\{|,)\\s*([a-zA-Z_$][a-zA-Z0-9_$]*)\\s*:", "$1\"$2\":");

        // 5. 移除尾随逗号
        result = result.replaceAll(",\\s*}", "}");
        result = result.replaceAll(",\\s*\\]", "]");

        // 6. 还原字符串
        for (int i = 0; i < strings.size(); i++) {
            result = result.replace("\u0000S" + i + "S\u0000", strings.get(i));
        }

        return result;
    }

    private static String escapeJsonString(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    /**
     * 便捷方法：从 meta JsonNode 中提取场景分组。
     */
    public static String extractGroup(JsonNode meta) {
        return meta != null && meta.has("group") ? meta.get("group").asText() : null;
    }

    /**
     * 便捷方法：从 meta JsonNode 中提取场景 ID。
     */
    public static String extractSceneId(JsonNode meta) {
        return meta != null && meta.has("id") ? meta.get("id").asText() : null;
    }

    /**
     * 便捷方法：从 meta JsonNode 中提取场景名称。
     */
    public static String extractSceneName(JsonNode meta) {
        return meta != null && meta.has("name") ? meta.get("name").asText() : null;
    }

    /**
     * 便捷方法：从 meta JsonNode 中提取 hint。
     */
    public static String extractHint(JsonNode meta) {
        return meta != null && meta.has("hint") ? meta.get("hint").asText() : null;
    }

    /**
     * 便捷方法：从 meta JsonNode 中提取 input type。
     */
    public static String extractInputType(JsonNode meta) {
        if (meta == null || !meta.has("input")) return null;
        JsonNode input = meta.get("input");
        return input.has("type") ? input.get("type").asText() : null;
    }

    /**
     * 便捷方法：从 meta JsonNode 中提取完整 input 配置 JSON 字符串。
     */
    public static String extractInputConfig(JsonNode meta) {
        if (meta == null || !meta.has("input")) return null;
        return meta.get("input").toString();
    }
}

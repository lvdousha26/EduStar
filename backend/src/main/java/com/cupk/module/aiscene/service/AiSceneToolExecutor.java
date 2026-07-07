package com.cupk.module.aiscene.service;

import com.cupk.module.aiscene.dto.AiSceneForkInfo;
import com.cupk.module.scene.service.SceneFileService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiSceneToolExecutor {

    private final AiSceneReferenceService referenceService;
    private final AiSceneDraftService draftService;
    private final SceneFileService sceneFileService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public record ToolResult(String content, boolean draftUpdated) {
    }

    public ToolResult execute(String toolName, String argumentsJson, Long sessionId) {
        try {
            Map<String, Object> args = parseArgs(argumentsJson);
            return switch (toolName) {
                case "read_sdk_doc" -> new ToolResult(referenceService.readSdkDoc(), false);
                case "list_examples" -> new ToolResult(toJson(referenceService.listExamples()), false);
                case "read_example" -> new ToolResult(
                        referenceService.readExample(stringArg(args, "name")), false);
                case "list_sdk_sources" -> new ToolResult(
                        toJson(referenceService.listSdkSources(stringArg(args, "prefix"))), false);
                case "read_sdk_source" -> new ToolResult(
                        referenceService.readSdkSource(stringArg(args, "path")), false);
                case "read_draft" -> new ToolResult(draftService.readDraft(sessionId), false);
                case "read_base_scene" -> {
                    Optional<AiSceneForkInfo> forkInfo = draftService.readForkInfo(sessionId);
                    if (forkInfo.isEmpty() || forkInfo.get().getBaseSceneFileId() == null) {
                        yield new ToolResult("当前会话没有底板场景", false);
                    }
                    Long baseId = forkInfo.get().getBaseSceneFileId();
                    String baseContent = sceneFileService.getContent(baseId);
                    yield new ToolResult(baseContent, false);
                }
                case "patch_draft" -> {
                    String oldText = stringArg(args, "old_text");
                    String newText = stringArg(args, "new_text");
                    int size = draftService.patchDraft(sessionId, oldText, newText);
                    yield new ToolResult("草稿已局部更新，当前共 " + size + " 字符", true);
                }
                case "write_draft" -> {
                    String content = stringArg(args, "content");
                    draftService.writeDraft(sessionId, content);
                    yield new ToolResult("草稿已更新，共 " + content.length() + " 字符", true);
                }
                default -> new ToolResult("未知工具: " + toolName, false);
            };
        } catch (Exception e) {
            log.warn("工具执行失败: tool={}, sessionId={}, error={}", toolName, sessionId, e.getMessage());
            return new ToolResult("工具执行失败: " + e.getMessage(), false);
        }
    }

    public static List<Map<String, Object>> toolDefinitions() {
        return List.of(
                tool("read_sdk_doc", "读取场景开发 SDK 完整文档 SCENE-SDK.md", Map.of()),
                tool("list_examples", "列出所有官方示例场景文件名", Map.of()),
                tool("read_example", "读取指定官方示例场景完整源码",
                        Map.of("name", prop("string", "示例文件名，如 demo.scene.js 或 bubble-sort"))),
                tool("list_sdk_sources", "列出 sdk-src-code 下的 JS 源码文件路径，可按目录前缀过滤",
                        Map.of("prefix", prop("string", "可选目录前缀，如 prefabs/ 或 scenes/"))),
                tool("read_sdk_source", "读取 sdk-src-code 下指定 JS 源码文件",
                        Map.of("path", prop("string", "相对 sdk-src-code 的路径，如 prefabs/arrayList.js"))),
                tool("read_draft", "读取当前会话的场景草稿完整内容", Map.of()),
                tool("read_base_scene", "读取本会话底板场景的原始源码（基于已有场景改编时可用）", Map.of()),
                tool("patch_draft", "局部替换草稿中的文本（old_text 须与草稿完全一致且仅出现一次）",
                        Map.of(
                                "old_text", prop("string", "要被替换的原文，须与草稿完全一致（含空格与换行）"),
                                "new_text", prop("string", "替换后的新文本，可为空字符串表示删除")
                        )),
                tool("write_draft", "将完整场景 JS 源码写入当前会话草稿（必须包含 export const meta 与 createScene）",
                        Map.of("content", prop("string", "完整的 .scene.js 文件内容")))
        );
    }

    private static Map<String, Object> tool(String name, String description, Map<String, Object> properties) {
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("type", "object");
        parameters.put("properties", properties);
        parameters.put("required", properties.keySet().stream().filter(k -> !"prefix".equals(k)).toList());

        Map<String, Object> function = new HashMap<>();
        function.put("name", name);
        function.put("description", description);
        function.put("parameters", parameters);

        Map<String, Object> tool = new HashMap<>();
        tool.put("type", "function");
        tool.put("function", function);
        return tool;
    }

    private static Map<String, Object> prop(String type, String description) {
        Map<String, Object> p = new HashMap<>();
        p.put("type", type);
        p.put("description", description);
        return p;
    }

    private Map<String, Object> parseArgs(String argumentsJson) {
        if (argumentsJson == null || argumentsJson.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(argumentsJson, Map.class);
        } catch (Exception e) {
            return Map.of();
        }
    }

    private String stringArg(Map<String, Object> args, String key) {
        Object value = args.get(key);
        return value == null ? "" : String.valueOf(value);
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "[]";
        }
    }
}

package com.cupk.module.aiscene.util;

import com.cupk.module.scene.entity.SceneFile;
import com.cupk.module.scene.util.SceneMetaParser;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.util.StringUtils;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class AiSceneContentHelper {

    private static final Pattern META_FIELD_PATTERN = Pattern.compile(
            "((?<![\\w$])%s\\s*:\\s*)(['\"`])(.*?)(\\2)",
            Pattern.DOTALL);

    private AiSceneContentHelper() {
    }

    /** 生成全局唯一的场景 meta.id（与底板 id 无关，避免 copy-copy 叠加）。 */
    public static String generateUniqueSceneId() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        return "scene-" + suffix;
    }

    public static String rewriteMetaForFork(String content, SceneFile baseScene) {
        String baseName = StringUtils.hasText(baseScene.getSceneName())
                ? baseScene.getSceneName()
                : stripExtension(baseScene.getFileName());

        String newId = generateUniqueSceneId();
        String newName = baseName + "（副本）";

        String rewritten = replaceMetaField(content, "id", newId);
        rewritten = replaceMetaField(rewritten, "name", newName);
        return rewritten;
    }

    public static String rewriteMetaForNewSession(String content) {
        return replaceMetaField(content, "id", generateUniqueSceneId());
    }

    public static String applyPublishSceneName(String content, String sceneName) {
        return replaceMetaField(content, "name", sceneName);
    }

    public static String applyMetaId(String content, String sceneId) {
        return replaceMetaField(content, "id", sceneId);
    }

    public static String extractForkedMetaId(String content) {
        JsonNode meta = SceneMetaParser.parseMeta(content);
        return meta == null ? null : SceneMetaParser.extractSceneId(meta);
    }

    static String replaceMetaField(String content, String fieldName, String newValue) {
        int[] range = findMetaBlockRange(content);
        if (range == null) {
            return content;
        }

        String before = content.substring(0, range[0]);
        String metaBlock = content.substring(range[0], range[1] + 1);
        String after = content.substring(range[1] + 1);

        Pattern pattern = Pattern.compile(
                String.format(META_FIELD_PATTERN.pattern(), Pattern.quote(fieldName)),
                Pattern.DOTALL);
        Matcher matcher = pattern.matcher(metaBlock);
        if (matcher.find()) {
            String replacement = matcher.group(1) + "'" + escapeJsSingleQuoted(newValue) + "'";
            metaBlock = matcher.replaceFirst(Matcher.quoteReplacement(replacement));
        } else {
            metaBlock = metaBlock.replaceFirst("\\{", "{\n  " + fieldName + ": '" + escapeJsSingleQuoted(newValue) + "',");
        }
        return before + metaBlock + after;
    }

    private static int[] findMetaBlockRange(String jsContent) {
        if (!StringUtils.hasText(jsContent)) {
            return null;
        }

        int startIdx = jsContent.indexOf("export const meta");
        if (startIdx == -1) {
            return null;
        }

        int eqIdx = jsContent.indexOf('=', startIdx);
        if (eqIdx == -1) {
            return null;
        }

        int braceStart = jsContent.indexOf('{', eqIdx);
        if (braceStart == -1) {
            return null;
        }

        int braceEnd = findMatchingBrace(jsContent, braceStart);
        if (braceEnd == -1) {
            return null;
        }
        return new int[]{braceStart, braceEnd};
    }

    private static int findMatchingBrace(String content, int start) {
        int depth = 0;
        boolean inString = false;
        char stringChar = 0;
        boolean inLineComment = false;
        boolean inBlockComment = false;

        for (int i = start; i < content.length(); i++) {
            char c = content.charAt(i);
            char prev = i > 0 ? content.charAt(i - 1) : 0;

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

    private static String escapeJsSingleQuoted(String value) {
        return value.replace("\\", "\\\\").replace("'", "\\'");
    }

    private static String stripExtension(String fileName) {
        if (!StringUtils.hasText(fileName)) {
            return "scene";
        }
        return fileName.replaceAll("\\.scene\\.js$", "").replaceAll("\\.js$", "");
    }
}

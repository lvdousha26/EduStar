package com.cupk.module.aiscene.service;

import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
public class AiSceneReferenceService {

    private static final String SDK_DOC = "SCENE-SDK.md";
    private static final String EXAMPLES_PREFIX = "examples/";
    private static final String SDK_SRC_PREFIX = "sdk-src-code/";

    private final ResourcePatternResolver resourceResolver = new PathMatchingResourcePatternResolver();

    public String readSdkDoc() {
        return readClasspathResource(SDK_DOC);
    }

    public List<String> listExamples() {
        return listClasspathFiles("classpath:examples/**/*.js", EXAMPLES_PREFIX);
    }

    public String readExample(String name) {
        String safeName = sanitizeFileName(name);
        if (!safeName.endsWith(".js")) {
            safeName = safeName + ".scene.js";
        }
        if (!safeName.endsWith(".scene.js") && !safeName.endsWith(".js")) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "示例文件名无效");
        }
        return readClasspathResource(EXAMPLES_PREFIX + safeName);
    }

    public List<String> listSdkSources(String prefix) {
        String normalizedPrefix = normalizeSdkPath(prefix);
        List<String> all = listClasspathFiles("classpath:sdk-src-code/**/*.js", SDK_SRC_PREFIX);
        if (!StringUtils.hasText(normalizedPrefix)) {
            return all;
        }
        return all.stream()
                .filter(path -> path.startsWith(normalizedPrefix))
                .toList();
    }

    public String readSdkSource(String path) {
        String safePath = normalizeSdkPath(path);
        if (!safePath.endsWith(".js")) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "仅支持读取 .js 源码文件");
        }
        return readClasspathResource(SDK_SRC_PREFIX + safePath);
    }

    private List<String> listClasspathFiles(String pattern, String stripPrefix) {
        try {
            Resource[] resources = resourceResolver.getResources(pattern);
            List<String> names = new ArrayList<>();
            for (Resource resource : resources) {
                if (!resource.isReadable()) {
                    continue;
                }
                String filename = resource.getFilename();
                if (filename == null) {
                    continue;
                }
                String uri = resource.getURI().toString();
                int idx = uri.indexOf(stripPrefix);
                if (idx >= 0) {
                    names.add(uri.substring(idx + stripPrefix.length()));
                } else {
                    names.add(filename);
                }
            }
            names.sort(Comparator.naturalOrder());
            return names;
        } catch (IOException e) {
            log.error("列出 classpath 资源失败: pattern={}", pattern, e);
            throw new BusinessException(ErrorCode.SERVER_INTERNAL_ERROR, "读取参考资料列表失败");
        }
    }

    private String readClasspathResource(String classpathPath) {
        try {
            Resource resource = resourceResolver.getResource("classpath:" + classpathPath);
            if (!resource.exists() || !resource.isReadable()) {
                throw new BusinessException(ErrorCode.AI_SCENE_REFERENCE_NOT_FOUND);
            }
            return new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        } catch (BusinessException e) {
            throw e;
        } catch (IOException e) {
            log.error("读取 classpath 资源失败: {}", classpathPath, e);
            throw new BusinessException(ErrorCode.AI_SCENE_REFERENCE_NOT_FOUND);
        }
    }

    private String sanitizeFileName(String name) {
        if (!StringUtils.hasText(name)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文件名不能为空");
        }
        String trimmed = name.trim().replace('\\', '/');
        if (trimmed.contains("..") || trimmed.contains("/")) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文件名不能包含路径");
        }
        return trimmed;
    }

    private String normalizeSdkPath(String path) {
        if (!StringUtils.hasText(path)) {
            return "";
        }
        String normalized = path.trim().replace('\\', '/');
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        if (normalized.contains("..")) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "路径不能包含 ..");
        }
        if (normalized.startsWith(SDK_SRC_PREFIX)) {
            normalized = normalized.substring(SDK_SRC_PREFIX.length());
        }
        return normalized;
    }
}

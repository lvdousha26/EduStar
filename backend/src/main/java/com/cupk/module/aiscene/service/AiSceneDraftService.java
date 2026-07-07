package com.cupk.module.aiscene.service;

import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

@Slf4j
@Service
public class AiSceneDraftService {

    private static final String DRAFT_FILE_NAME = "draft.scene.js";

    private final Path draftsRoot;

    public AiSceneDraftService(@Value("${file.upload-path:uploads}") String uploadPath) {
        Path uploadRoot = Paths.get(uploadPath).toAbsolutePath().normalize();
        this.draftsRoot = uploadRoot.resolve("scene-drafts");
    }

    public void initDraft(Long sessionId) {
        try {
            Path sessionDir = sessionDir(sessionId);
            Files.createDirectories(sessionDir);
            Path draftPath = sessionDir.resolve(DRAFT_FILE_NAME);
            if (Files.exists(draftPath)) {
                return;
            }
            ClassPathResource template = new ClassPathResource("aiscene/scene-draft-template.js");
            String content = new String(template.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            Files.writeString(draftPath, content, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            log.info("初始化场景草稿: sessionId={}", sessionId);
        } catch (IOException e) {
            log.error("初始化场景草稿失败: sessionId={}", sessionId, e);
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "初始化场景草稿失败");
        }
    }

    public String readDraft(Long sessionId) {
        Path draftPath = draftPath(sessionId);
        if (!Files.exists(draftPath)) {
            throw new BusinessException(ErrorCode.AI_SCENE_DRAFT_NOT_FOUND);
        }
        try {
            return Files.readString(draftPath, StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.error("读取场景草稿失败: sessionId={}", sessionId, e);
            throw new BusinessException(ErrorCode.SERVER_INTERNAL_ERROR, "读取场景草稿失败");
        }
    }

    public void writeDraft(Long sessionId, String content) {
        if (content == null || content.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "草稿内容不能为空");
        }
        try {
            Files.createDirectories(sessionDir(sessionId));
            Files.writeString(draftPath(sessionId), content, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            log.error("写入场景草稿失败: sessionId={}", sessionId, e);
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "写入场景草稿失败");
        }
    }

    public boolean hasDraft(Long sessionId) {
        return Files.exists(draftPath(sessionId));
    }

    public long draftSize(Long sessionId) {
        try {
            Path path = draftPath(sessionId);
            return Files.exists(path) ? Files.size(path) : 0L;
        } catch (IOException e) {
            return 0L;
        }
    }

    public void deleteDraft(Long sessionId) {
        try {
            Path sessionDir = sessionDir(sessionId);
            if (!Files.exists(sessionDir)) {
                return;
            }
            try (var stream = Files.walk(sessionDir)) {
                stream.sorted((a, b) -> b.compareTo(a))
                        .forEach(path -> {
                            try {
                                Files.deleteIfExists(path);
                            } catch (IOException e) {
                                log.warn("删除草稿文件失败: {}", path, e);
                            }
                        });
            }
        } catch (IOException e) {
            log.warn("删除场景草稿目录失败: sessionId={}", sessionId, e);
        }
    }

    private Path sessionDir(Long sessionId) {
        return draftsRoot.resolve(String.valueOf(sessionId));
    }

    private Path draftPath(Long sessionId) {
        return sessionDir(sessionId).resolve(DRAFT_FILE_NAME);
    }
}

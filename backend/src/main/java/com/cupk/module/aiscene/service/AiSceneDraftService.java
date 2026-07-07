package com.cupk.module.aiscene.service;

import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.module.aiscene.dto.AiSceneForkInfo;
import com.cupk.module.aiscene.util.AiSceneContentHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import java.util.Optional;

@Slf4j
@Service
public class AiSceneDraftService {

    private static final String DRAFT_FILE_NAME = "draft.scene.js";
    private static final String FORK_INFO_FILE_NAME = "fork-info.json";

    private final Path draftsRoot;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AiSceneDraftService(@Value("${file.upload-path:uploads}") String uploadPath) {
        Path uploadRoot = Paths.get(uploadPath).toAbsolutePath().normalize();
        this.draftsRoot = uploadRoot.resolve("scene-drafts");
    }

    public void initDraft(Long sessionId) {
        try {
            ClassPathResource template = new ClassPathResource("aiscene/scene-draft-template.js");
            String content = new String(template.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            content = AiSceneContentHelper.rewriteMetaForNewSession(content);
            writeInitialDraft(sessionId, content);
            log.info("初始化场景草稿: sessionId={}", sessionId);
        } catch (IOException e) {
            log.error("初始化场景草稿失败: sessionId={}", sessionId, e);
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "初始化场景草稿失败");
        }
    }

    public void initDraft(Long sessionId, String initialContent) {
        initDraftFromBase(sessionId, initialContent);
    }

    public void initDraftFromBase(Long sessionId, String initialContent) {
        if (initialContent == null || initialContent.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "底板场景内容不能为空");
        }
        writeDraft(sessionId, initialContent);
        log.info("从底板初始化场景草稿: sessionId={}, size={}", sessionId, initialContent.length());
    }

    public void saveForkInfo(Long sessionId, AiSceneForkInfo forkInfo) {
        try {
            Files.createDirectories(sessionDir(sessionId));
            String json = objectMapper.writeValueAsString(forkInfo);
            Files.writeString(forkInfoPath(sessionId), json, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            log.warn("保存 fork 信息失败: sessionId={}", sessionId, e);
        }
    }

    public Optional<AiSceneForkInfo> readForkInfo(Long sessionId) {
        Path path = forkInfoPath(sessionId);
        if (!Files.exists(path)) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(Files.readString(path, StandardCharsets.UTF_8), AiSceneForkInfo.class));
        } catch (IOException e) {
            log.warn("读取 fork 信息失败: sessionId={}", sessionId, e);
            return Optional.empty();
        }
    }

    public int patchDraft(Long sessionId, String oldText, String newText) {
        if (oldText == null || oldText.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "old_text 不能为空");
        }
        if (newText == null) {
            newText = "";
        }

        String content = readDraft(sessionId);
        int firstIndex = content.indexOf(oldText);
        if (firstIndex == -1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "未找到要替换的文本，请检查 old_text 是否与草稿完全一致（含空格与换行）");
        }
        int lastIndex = content.lastIndexOf(oldText);
        if (firstIndex != lastIndex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST,
                    "old_text 在草稿中出现多次，请提供更长的唯一上下文");
        }

        String patched = content.substring(0, firstIndex) + newText + content.substring(firstIndex + oldText.length());
        writeDraft(sessionId, patched);
        return patched.length();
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

    private void writeInitialDraft(Long sessionId, String content) {
        try {
            Files.createDirectories(sessionDir(sessionId));
            Path draftPath = draftPath(sessionId);
            if (Files.exists(draftPath)) {
                return;
            }
            Files.writeString(draftPath, content, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            log.error("初始化场景草稿失败: sessionId={}", sessionId, e);
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED, "初始化场景草稿失败");
        }
    }

    private Path sessionDir(Long sessionId) {
        return draftsRoot.resolve(String.valueOf(sessionId));
    }

    private Path draftPath(Long sessionId) {
        return sessionDir(sessionId).resolve(DRAFT_FILE_NAME);
    }

    private Path forkInfoPath(Long sessionId) {
        return sessionDir(sessionId).resolve(FORK_INFO_FILE_NAME);
    }
}

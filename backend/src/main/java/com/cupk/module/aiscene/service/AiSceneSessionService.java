package com.cupk.module.aiscene.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.module.aiscene.dto.AiSceneDraftInfo;
import com.cupk.module.aiscene.dto.AiSceneSessionDetailVO;
import com.cupk.module.aiscene.entity.AiSceneMessage;
import com.cupk.module.aiscene.entity.AiSceneSession;
import com.cupk.module.aiscene.mapper.AiSceneMessageMapper;
import com.cupk.module.aiscene.mapper.AiSceneSessionMapper;
import com.cupk.module.scene.entity.SceneFile;
import com.cupk.module.scene.service.SceneFileService;
import com.cupk.module.scene.util.SceneMetaParser;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AiSceneSessionService {

    private final AiSceneSessionMapper sessionMapper;
    private final AiSceneMessageMapper messageMapper;
    private final AiSceneDraftService draftService;
    private final SceneFileService sceneFileService;

    @Transactional
    public AiSceneSession createSession(Integer userId, String title) {
        AiSceneSession session = new AiSceneSession();
        session.setUserId(userId);
        session.setTitle(StringUtils.hasText(title)
                ? title.trim()
                : "场景创作 " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        session.setStatus(0);
        session.setDraftVersion(1);
        session.setIsDeleted(0);
        session.setCreateTime(LocalDateTime.now());
        session.setUpdateTime(LocalDateTime.now());
        sessionMapper.insert(session);

        draftService.initDraft(session.getId());
        return session;
    }

    public List<AiSceneSession> listSessions(Integer userId) {
        return sessionMapper.selectList(new LambdaQueryWrapper<AiSceneSession>()
                .eq(AiSceneSession::getUserId, userId)
                .eq(AiSceneSession::getIsDeleted, 0)
                .orderByDesc(AiSceneSession::getUpdateTime));
    }

    public AiSceneSessionDetailVO getSessionDetail(Long sessionId, Integer userId) {
        AiSceneSession session = requireSession(sessionId, userId);
        List<AiSceneMessage> messages = listMessages(sessionId);
        return AiSceneSessionDetailVO.builder()
                .session(session)
                .messages(messages)
                .draft(buildDraftInfo(session))
                .build();
    }

    public AiSceneSession requireSession(Long sessionId, Integer userId) {
        AiSceneSession session = sessionMapper.selectById(sessionId);
        if (session == null || Integer.valueOf(1).equals(session.getIsDeleted())) {
            throw new BusinessException(ErrorCode.AI_SCENE_SESSION_NOT_FOUND);
        }
        if (!session.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return session;
    }

    public AiSceneSession requireEditableSession(Long sessionId, Integer userId) {
        AiSceneSession session = requireSession(sessionId, userId);
        if (Integer.valueOf(1).equals(session.getStatus())) {
            throw new BusinessException(ErrorCode.AI_SCENE_ALREADY_PUBLISHED);
        }
        return session;
    }

    public List<AiSceneMessage> listMessages(Long sessionId) {
        return messageMapper.selectList(new LambdaQueryWrapper<AiSceneMessage>()
                .eq(AiSceneMessage::getSessionId, sessionId)
                .eq(AiSceneMessage::getIsDeleted, 0)
                .orderByAsc(AiSceneMessage::getCreateTime));
    }

    @Transactional
    public void deleteSession(Long sessionId, Integer userId) {
        requireSession(sessionId, userId);
        AiSceneSession session = new AiSceneSession();
        session.setId(sessionId);
        session.setIsDeleted(1);
        session.setUpdateTime(LocalDateTime.now());
        sessionMapper.updateById(session);

        messageMapper.update(null, new LambdaUpdateWrapper<AiSceneMessage>()
                .eq(AiSceneMessage::getSessionId, sessionId)
                .set(AiSceneMessage::getIsDeleted, 1));

        draftService.deleteDraft(sessionId);
    }

    @Transactional
    public SceneFile publish(Long sessionId, Integer userId) {
        AiSceneSession session = requireEditableSession(sessionId, userId);
        String content = draftService.readDraft(sessionId);
        validateDraft(content);

        String fileName = resolvePublishFileName(content, session.getTitle());
        SceneFile published = sceneFileService.uploadSceneFile(fileName, content.getBytes());

        session.setStatus(1);
        session.setPublishedSceneFileId(published.getId());
        session.setUpdateTime(LocalDateTime.now());
        sessionMapper.updateById(session);

        return published;
    }

    public void touchSession(Long sessionId) {
        AiSceneSession session = new AiSceneSession();
        session.setId(sessionId);
        session.setUpdateTime(LocalDateTime.now());
        sessionMapper.updateById(session);
    }

    public void incrementDraftVersion(Long sessionId) {
        AiSceneSession current = sessionMapper.selectById(sessionId);
        if (current == null) {
            return;
        }
        AiSceneSession session = new AiSceneSession();
        session.setId(sessionId);
        session.setDraftVersion((current.getDraftVersion() == null ? 1 : current.getDraftVersion()) + 1);
        session.setUpdateTime(LocalDateTime.now());
        sessionMapper.updateById(session);
    }

    public AiSceneDraftInfo buildDraftInfo(AiSceneSession session) {
        Long sessionId = session.getId();
        return AiSceneDraftInfo.builder()
                .version(session.getDraftVersion())
                .fileName("draft.scene.js")
                .hasContent(draftService.hasDraft(sessionId))
                .fileSize(draftService.draftSize(sessionId))
                .build();
    }

    private void validateDraft(String content) {
        if (!content.contains("createScene") && !content.matches("(?s).*create\\w*Scene.*")) {
            throw new BusinessException(ErrorCode.AI_SCENE_INVALID_DRAFT, "草稿缺少 createScene 入口函数");
        }
        JsonNode meta = SceneMetaParser.parseMeta(content);
        if (meta == null) {
            throw new BusinessException(ErrorCode.AI_SCENE_INVALID_DRAFT, "草稿缺少 export const meta");
        }
    }

    private String resolvePublishFileName(String content, String fallbackTitle) {
        JsonNode meta = SceneMetaParser.parseMeta(content);
        if (meta != null) {
            String sceneId = SceneMetaParser.extractSceneId(meta);
            if (StringUtils.hasText(sceneId)) {
                return sceneId + ".scene.js";
            }
        }
        String slug = fallbackTitle == null ? "ai-scene" : fallbackTitle.replaceAll("\\s+", "-");
        return slug + ".scene.js";
    }
}

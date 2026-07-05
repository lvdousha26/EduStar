package com.cupk.module.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.module.ai.entity.AiChatMessage;
import com.cupk.module.ai.entity.AiChatSession;
import com.cupk.module.ai.mapper.AiChatMessageMapper;
import com.cupk.module.ai.mapper.AiChatSessionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AiSessionService {

    private final AiChatSessionMapper sessionMapper;
    private final AiChatMessageMapper messageMapper;

    public AiChatSession createSession(Integer userId) {
        AiChatSession session = new AiChatSession();
        session.setUserId(userId);
        session.setTitle("聊天 " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        sessionMapper.insert(session);
        return session;
    }

    public List<AiChatSession> getSessions(Integer userId) {
        return sessionMapper.selectList(new LambdaQueryWrapper<AiChatSession>()
                .eq(AiChatSession::getUserId, userId)
                .eq(AiChatSession::getIsDeleted, 0)
                .orderByDesc(AiChatSession::getUpdateTime));
    }

    public AiChatSession getSessionDetail(Integer sessionId, Integer userId) {
        AiChatSession session = sessionMapper.selectById(sessionId);
        if (session == null || session.getIsDeleted() == 1) {
            throw new BusinessException(ErrorCode.SESSION_NOT_FOUND);
        }
        if (!session.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return session;
    }

    public List<AiChatMessage> getMessages(Integer sessionId) {
        return messageMapper.selectList(new LambdaQueryWrapper<AiChatMessage>()
                .eq(AiChatMessage::getSessionId, sessionId)
                .eq(AiChatMessage::getIsDeleted, 0)
                .orderByAsc(AiChatMessage::getCreateTime));
    }

    public void updateTitle(Integer sessionId, String title) {
        AiChatSession session = new AiChatSession();
        session.setId(sessionId);
        session.setTitle(title);
        session.setUpdateTime(LocalDateTime.now());
        sessionMapper.updateById(session);
    }

    @Transactional
    public void deleteSession(Integer sessionId, Integer userId) {
        AiChatSession session = getSessionDetail(sessionId, userId);
        session.setIsDeleted(1);
        session.setUpdateTime(LocalDateTime.now());
        sessionMapper.updateById(session);
        messageMapper.update(null, new LambdaUpdateWrapper<AiChatMessage>()
                .eq(AiChatMessage::getSessionId, sessionId)
                .set(AiChatMessage::getIsDeleted, 1));
    }

    @Transactional
    public void clearMessages(Integer sessionId, Integer userId) {
        getSessionDetail(sessionId, userId);
        messageMapper.update(null, new LambdaUpdateWrapper<AiChatMessage>()
                .eq(AiChatMessage::getSessionId, sessionId)
                .set(AiChatMessage::getIsDeleted, 1));
        AiChatSession session = new AiChatSession();
        session.setId(sessionId);
        session.setUpdateTime(LocalDateTime.now());
        sessionMapper.updateById(session);
    }

    @Transactional
    public void deleteMessage(Integer messageId, Integer userId) {
        AiChatMessage message = messageMapper.selectById(messageId);
        if (message == null || message.getIsDeleted() == 1) {
            throw new BusinessException(ErrorCode.SESSION_NOT_FOUND);
        }
        getSessionDetail(message.getSessionId(), userId);
        message.setIsDeleted(1);
        messageMapper.updateById(message);
    }
}

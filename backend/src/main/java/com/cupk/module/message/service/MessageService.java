package com.cupk.module.message.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.common.infrastructure.PageResult;
import com.cupk.module.message.dto.ContactResponse;
import com.cupk.module.message.dto.MessageResponse;
import com.cupk.module.message.dto.SendMessageRequest;
import com.cupk.module.message.dto.UnreadCountResponse;
import com.cupk.module.message.entity.PrivateMessage;
import com.cupk.module.message.mapper.PrivateMessageMapper;
import com.cupk.module.user.entity.User;
import com.cupk.module.user.service.UserService;
import com.cupk.security.CurrentUserInfo;
import com.cupk.security.CurrentUserInfoHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 私信业务服务
 *
 * @author edu-star
 * @since 1.0
 */
@Service
public class MessageService {

    private final PrivateMessageMapper privateMessageMapper;
    private final UserService userService;

    public MessageService(PrivateMessageMapper privateMessageMapper, UserService userService) {
        this.privateMessageMapper = privateMessageMapper;
        this.userService = userService;
    }

    /**
     * 发送消息
     */
    public MessageResponse send(SendMessageRequest request) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();

        if (!StringUtils.hasText(request.getContent())) {
            throw new BusinessException(ErrorCode.MESSAGE_CONTENT_EMPTY);
        }

        // 校验接收者存在
        User receiver = userService.getById(request.getReceiverId());
        if (receiver == null) {
            throw new BusinessException(ErrorCode.MESSAGE_RECEIVER_NOT_FOUND);
        }

        User sender = userService.getById(currentUser.getUserId());

        PrivateMessage message = new PrivateMessage();
        message.setSenderId(currentUser.getUserId());
        message.setReceiverId(request.getReceiverId());
        message.setContent(request.getContent());
        message.setIsRead(0);
        message.setCreateTime(LocalDateTime.now());

        privateMessageMapper.insert(message);

        return MessageResponse.builder()
                .id(message.getId())
                .senderId(currentUser.getUserId())
                .senderName(sender.getRealName())
                .senderAvatar(sender.getAvatarUrl())
                .receiverId(request.getReceiverId())
                .content(request.getContent())
                .isRead(0)
                .createTime(message.getCreateTime())
                .build();
    }

    /**
     * 获取联系人列表（含最后一条消息和未读数）
     */
    public List<ContactResponse> getContacts() {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        Integer userId = currentUser.getUserId();

        List<Integer> contactIds = privateMessageMapper.selectContactIds(userId);

        return contactIds.stream()
                .map(contactId -> buildContactResponse(userId, contactId))
                .collect(Collectors.toList());
    }

    /**
     * 获取与某联系人的消息历史（分页，按时间升序）
     */
    public PageResult<MessageResponse> getMessages(Integer contactId, int pageNo, int pageSize) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        Integer userId = currentUser.getUserId();

        LambdaQueryWrapper<PrivateMessage> wrapper = new LambdaQueryWrapper<>();
        wrapper.and(w -> w
                .eq(PrivateMessage::getSenderId, userId).eq(PrivateMessage::getReceiverId, contactId)
                .or(q -> q.eq(PrivateMessage::getSenderId, contactId).eq(PrivateMessage::getReceiverId, userId))
        );
        wrapper.orderByAsc(PrivateMessage::getCreateTime);

        Page<PrivateMessage> page = new Page<>(pageNo, pageSize);
        Page<PrivateMessage> result = privateMessageMapper.selectPage(page, wrapper);

        List<MessageResponse> records = result.getRecords().stream()
                .map(this::toMessageResponse)
                .collect(Collectors.toList());

        PageResult<MessageResponse> pageResult = new PageResult<>();
        pageResult.setRecords(records);
        pageResult.setTotal(result.getTotal());
        pageResult.setPageNo((int) result.getCurrent());
        pageResult.setPageSize((int) result.getSize());
        pageResult.setPages((int) result.getPages());
        return pageResult;
    }

    /**
     * 标记某联系人的所有未读消息为已读
     */
    public void markAsRead(Integer contactId) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        Integer userId = currentUser.getUserId();

        LambdaQueryWrapper<PrivateMessage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PrivateMessage::getSenderId, contactId)
                .eq(PrivateMessage::getReceiverId, userId)
                .eq(PrivateMessage::getIsRead, 0);

        List<PrivateMessage> unreadMessages = privateMessageMapper.selectList(wrapper);
        for (PrivateMessage msg : unreadMessages) {
            msg.setIsRead(1);
            privateMessageMapper.updateById(msg);
        }
    }

    /**
     * 获取总未读消息数
     */
    public UnreadCountResponse getUnreadCount() {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        int total = privateMessageMapper.countTotalUnread(currentUser.getUserId());
        return new UnreadCountResponse(total);
    }

    /**
     * 构建联系人响应
     */
    private ContactResponse buildContactResponse(Integer userId, Integer contactId) {
        User contact = userService.getById(contactId);
        PrivateMessage lastMsg = privateMessageMapper.selectLastMessage(userId, contactId);
        int unreadCount = privateMessageMapper.countUnreadByContact(userId, contactId);

        return ContactResponse.builder()
                .userId(contact.getId())
                .userName(contact.getUsername())
                .realName(contact.getRealName())
                .avatarUrl(contact.getAvatarUrl())
                .lastMessage(lastMsg != null ? lastMsg.getContent() : null)
                .lastMessageTime(lastMsg != null ? lastMsg.getCreateTime() : null)
                .unreadCount(unreadCount)
                .build();
    }

    /**
     * 将实体转为响应DTO
     */
    private MessageResponse toMessageResponse(PrivateMessage msg) {
        User sender = userService.getById(msg.getSenderId());
        return MessageResponse.builder()
                .id(msg.getId())
                .senderId(msg.getSenderId())
                .senderName(sender != null ? sender.getRealName() : null)
                .senderAvatar(sender != null ? sender.getAvatarUrl() : null)
                .receiverId(msg.getReceiverId())
                .content(msg.getContent())
                .isRead(msg.getIsRead())
                .createTime(msg.getCreateTime())
                .build();
    }
}

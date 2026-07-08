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
import com.cupk.module.user.mapper.UserMapper;
import com.cupk.module.user.service.UserService;
import com.cupk.security.CurrentUserInfo;
import com.cupk.security.CurrentUserInfoHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 私信业务服务
 *
 * @author edu-star
 * @since 1.0
 */
@Service
@RequiredArgsConstructor
public class MessageService {

    private final PrivateMessageMapper privateMessageMapper;
    private final UserService userService;
    private final UserMapper userMapper;
    private final JdbcTemplate jdbcTemplate;

    /**
     * 发送消息
     */
    public MessageResponse send(SendMessageRequest request) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();

        if (!StringUtils.hasText(request.getContent())) {
            throw new BusinessException(ErrorCode.MESSAGE_CONTENT_EMPTY);
        }

        // 校验接收者存在（getById 找不到时会抛出 USER_NOT_FOUND）
        userService.getById(request.getReceiverId());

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
        if (contactIds.isEmpty()) return Collections.emptyList();

        // 批量加载联系人信息
        Map<Integer, User> contactMap = userMapper.selectBatchIds(contactIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        return contactIds.stream()
                .map(contactId -> buildContactResponse(userId, contactId, contactMap))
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

        // 批量加载发送者信息（避免 N+1）
        List<PrivateMessage> msgList = result.getRecords();
        Set<Integer> senderIds = msgList.stream()
                .map(PrivateMessage::getSenderId)
                .collect(Collectors.toSet());
        Map<Integer, User> senderMap = senderIds.isEmpty() ? Collections.emptyMap()
                : userMapper.selectBatchIds(senderIds).stream()
                        .collect(Collectors.toMap(User::getId, Function.identity()));

        List<MessageResponse> records = msgList.stream()
                .map(msg -> toMessageResponse(msg, senderMap))
                .collect(Collectors.toList());

        return new PageResult<>(records, result.getTotal(), (int) result.getCurrent(), (int) result.getSize(), (int) result.getPages());
    }

    /**
     * 标记某联系人的所有未读消息为已读
     */
    public void markAsRead(Integer contactId) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        privateMessageMapper.updateReadByContact(currentUser.getUserId(), contactId);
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
     * 搜索用户（通过姓名或用户名模糊搜索，排除自己）
     */
    public List<Map<String, Object>> searchUsers(String keyword) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();

        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.and(w -> w
                .like(User::getRealName, keyword)
                .or()
                .like(User::getUsername, keyword)
        );
        wrapper.ne(User::getId, currentUser.getUserId());
        wrapper.last("LIMIT 20");

        List<User> users = userMapper.selectList(wrapper);

        return users.stream().map(user -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("userId", user.getId());
            map.put("userName", user.getUsername());
            map.put("realName", user.getRealName());
            map.put("avatarUrl", user.getAvatarUrl());
            return map;
        }).collect(Collectors.toList());
    }

    /**
     * 搜索学生（仅 STUDENT 角色），供管理端使用
     */
    public List<Map<String, Object>> searchStudents(String keyword) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();

        String sql = """
                SELECT u.id, u.username, u.real_name, u.avatar_url, u.major
                FROM user u
                INNER JOIN user_role ur ON u.id = ur.user_id
                INNER JOIN sys_role sr ON ur.role_id = sr.id
                WHERE sr.role_name = 'STUDENT'
                  AND (u.real_name LIKE ? OR u.username LIKE ?)
                  AND u.id != ?
                LIMIT 20
                """;

        String likeKeyword = "%" + keyword + "%";
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                sql, likeKeyword, likeKeyword, currentUser.getUserId());

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("userId", row.get("id"));
            map.put("userName", row.get("username"));
            map.put("realName", row.get("real_name"));
            map.put("avatarUrl", row.get("avatar_url"));
            map.put("major", row.get("major"));
            result.add(map);
        }
        return result;
    }

    /**
     * 构建联系人响应
     */
    private ContactResponse buildContactResponse(Integer userId, Integer contactId, Map<Integer, User> contactMap) {
        User contact = contactMap.get(contactId);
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
    private MessageResponse toMessageResponse(PrivateMessage msg, Map<Integer, User> senderMap) {
        User sender = senderMap.get(msg.getSenderId());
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

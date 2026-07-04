package com.cupk.module.message.controller;

import com.cupk.common.infrastructure.PageResult;
import com.cupk.common.infrastructure.Result;
import com.cupk.module.message.dto.*;
import com.cupk.module.message.service.MessageService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 私信接口控制器
 *
 * @author edu-star
 * @since 1.0
 */
@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    /**
     * 获取联系人列表
     */
    @GetMapping("/contacts")
    public Result<List<ContactResponse>> getContacts() {
        List<ContactResponse> contacts = messageService.getContacts();
        return Result.success(contacts);
    }

    /**
     * 获取未读消息总数
     */
    @GetMapping({"/unread-count", "/unread"})
    public Result<UnreadCountResponse> getUnreadCount() {
        UnreadCountResponse result = messageService.getUnreadCount();
        return Result.success(result);
    }

    /**
     * 搜索用户（通过姓名或用户名模糊搜索）
     */
    @GetMapping("/search")
    public Result<List<Map<String, Object>>> searchUsers(@RequestParam String keyword) {
        List<Map<String, Object>> users = messageService.searchUsers(keyword);
        return Result.success(users);
    }

    /**
     * 获取与某联系人的消息历史
     */
    @GetMapping("/{contactId}")
    public Result<PageResult<MessageResponse>> getMessages(
            @PathVariable Integer contactId,
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "20") int pageSize) {
        PageResult<MessageResponse> page = messageService.getMessages(contactId, pageNo, pageSize);
        return Result.page(page);
    }

    /**
     * 发送消息
     */
    @PostMapping("/send")
    public Result<MessageResponse> send(@RequestBody SendMessageRequest request) {
        MessageResponse message = messageService.send(request);
        return Result.success("发送成功", message);
    }

    /**
     * 标记某联系人的消息为已读
     */
    @PutMapping("/read/{contactId}")
    public Result<Void> markAsRead(@PathVariable Integer contactId) {
        messageService.markAsRead(contactId);
        return Result.success();
    }
}

package com.cupk.module.message.controller;

import com.cupk.common.infrastructure.PageResult;
import com.cupk.common.infrastructure.Result;
import com.cupk.module.message.dto.ContactResponse;
import com.cupk.module.message.dto.MessageResponse;
import com.cupk.module.message.dto.SendMessageRequest;
import com.cupk.module.message.dto.UnreadCountResponse;
import com.cupk.module.message.service.MessageService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 管理端私信接口控制器
 * <p>
 * 教师通过此控制器浏览学生列表、查看聊天记录、发送消息。
 * 核心发送/接收逻辑复用 {@link MessageService}。
 *
 * @author edu-star
 * @since 1.1
 */
@RestController
@RequestMapping("/api/admin/messages")
public class AdminMessageController {

    private final MessageService messageService;

    public AdminMessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    /**
     * 获取教师联系人列表（曾对话过的学生）
     */
    @GetMapping("/contacts")
    public Result<List<ContactResponse>> getContacts() {
        List<ContactResponse> contacts = messageService.getContacts();
        return Result.success(contacts);
    }

    /**
     * 获取未读消息总数
     */
    @GetMapping("/unread-count")
    public Result<UnreadCountResponse> getUnreadCount() {
        UnreadCountResponse result = messageService.getUnreadCount();
        return Result.success(result);
    }

    /**
     * 搜索学生（仅 STUDENT 角色，通过姓名或用户名模糊搜索）
     */
    @GetMapping("/search")
    public Result<List<Map<String, Object>>> searchStudents(@RequestParam String keyword) {
        List<Map<String, Object>> students = messageService.searchStudents(keyword);
        return Result.success(students);
    }

    /**
     * 获取与某学生的消息历史
     */
    @GetMapping("/{studentId}")
    public Result<PageResult<MessageResponse>> getMessages(
            @PathVariable Integer studentId,
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "20") int pageSize) {
        PageResult<MessageResponse> page = messageService.getMessages(studentId, pageNo, pageSize);
        return Result.page(page);
    }

    /**
     * 教师向学生发送消息
     */
    @PostMapping("/send")
    public Result<MessageResponse> send(@RequestBody SendMessageRequest request) {
        MessageResponse message = messageService.send(request);
        return Result.success("发送成功", message);
    }

    /**
     * 标记某学生的消息为已读
     */
    @PutMapping("/read/{studentId}")
    public Result<Void> markAsRead(@PathVariable Integer studentId) {
        messageService.markAsRead(studentId);
        return Result.success();
    }
}

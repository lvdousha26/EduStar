package com.cupk.module.announcement.controller;

import com.cupk.common.infrastructure.PageResult;
import com.cupk.common.infrastructure.Result;
import com.cupk.module.announcement.dto.AnnouncementDTO;
import com.cupk.module.announcement.dto.AnnouncementQueryDTO;
import com.cupk.module.announcement.entity.Announcement;
import com.cupk.module.announcement.service.AnnouncementService;
import com.cupk.module.classes.entity.UserClass;
import com.cupk.module.classes.mapper.UserClassMapper;
import com.cupk.security.CurrentUserInfo;
import com.cupk.security.CurrentUserInfoHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 公告接口控制器
 * <p>
 * 学生端接口（需登录）：{@code /api/announcements}
 * <br>管理端接口（需 ADMIN/TEACHER）：{@code /api/admin/announcements}
 *
 * @author edu-star
 * @since 1.0
 */
@RestController
@RequestMapping
public class AnnouncementController {

    private final AnnouncementService announcementService;
    private final UserClassMapper userClassMapper;

    private Integer getStudentClassId() {
        CurrentUserInfo user = CurrentUserInfoHolder.get();
        if (user == null) return null;
        List<UserClass> classes = userClassMapper.findByUserId(user.getUserId());
        return (classes != null && !classes.isEmpty()) ? classes.get(0).getClassId() : null;
    }

    public AnnouncementController(AnnouncementService announcementService,
                                   UserClassMapper userClassMapper) {
        this.announcementService = announcementService;
        this.userClassMapper = userClassMapper;
    }

    // ==================== 学生端接口 ====================

    /**
     * 学生端分页查询公告
     * <p>
     * 仅返回已发布且当前学生可见的公告（全校 + 本班）。
     */
    @GetMapping("/api/announcements")
    public Result<PageResult<Announcement>> listForStudent(
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "10") int pageSize) {
        Integer studentClassId = getStudentClassId();
        PageResult<Announcement> page = announcementService.pageForStudent(pageNo, pageSize, studentClassId);
        return Result.page(page);
    }

    /**
     * 查询公告详情
     */
    @GetMapping("/api/announcements/{id}")
    public Result<Announcement> detail(@PathVariable Integer id) {
        Announcement announcement = announcementService.getById(id);
        return Result.success(announcement);
    }

    // ==================== 管理端接口 ====================

    /**
     * 管理端分页查询公告（支持筛选）
     */
    @GetMapping("/api/admin/announcements")
    public Result<PageResult<Announcement>> listForAdmin(AnnouncementQueryDTO query) {
        PageResult<Announcement> page = announcementService.pageForAdmin(query);
        return Result.page(page);
    }

    /**
     * 创建公告
     */
    @PostMapping("/api/admin/announcements")
    public Result<Announcement> create(@RequestBody AnnouncementDTO dto) {
        Announcement announcement = announcementService.create(dto);
        return Result.success("公告创建成功", announcement);
    }

    /**
     * 编辑公告
     */
    @PutMapping("/api/admin/announcements/{id}")
    public Result<Announcement> update(@PathVariable Integer id, @RequestBody AnnouncementDTO dto) {
        Announcement announcement = announcementService.update(id, dto);
        return Result.success("公告更新成功", announcement);
    }

    /**
     * 删除公告
     */
    @DeleteMapping("/api/admin/announcements/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        announcementService.delete(id);
        return Result.success("公告删除成功");
    }

    /**
     * 发布/下架公告
     */
    @PutMapping("/api/admin/announcements/{id}/publish")
    public Result<Announcement> togglePublish(@PathVariable Integer id,
                                               @RequestParam Integer status) {
        Announcement announcement = announcementService.togglePublish(id, status);
        String message = status == 1 ? "公告已发布" : "公告已下架";
        return Result.success(message, announcement);
    }
}

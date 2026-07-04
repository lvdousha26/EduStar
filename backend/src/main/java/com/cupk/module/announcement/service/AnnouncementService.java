package com.cupk.module.announcement.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.common.infrastructure.PageResult;
import com.cupk.module.announcement.dto.AnnouncementDTO;
import com.cupk.module.announcement.dto.AnnouncementQueryDTO;
import com.cupk.module.announcement.entity.Announcement;
import com.cupk.module.announcement.mapper.AnnouncementMapper;
import com.cupk.security.CurrentUserInfo;
import com.cupk.security.CurrentUserInfoHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * 公告业务服务
 *
 * @author edu-star
 * @since 1.0
 */
@Service
public class AnnouncementService {

    private final AnnouncementMapper announcementMapper;

    public AnnouncementService(AnnouncementMapper announcementMapper) {
        this.announcementMapper = announcementMapper;
    }

    /**
     * 学生端分页查询公告（仅返回已发布且对学生可见的公告）
     */
    public PageResult<Announcement> pageForStudent(int pageNo, int pageSize, Integer studentClassId) {
        LambdaQueryWrapper<Announcement> wrapper = new LambdaQueryWrapper<>();
        // 仅已发布
        wrapper.eq(Announcement::getStatus, 1);
        // 可见范围：全校公告 或 本班公告
        if (studentClassId != null) {
            wrapper.and(w -> w.eq(Announcement::getScope, "ALL")
                    .or(q -> q.eq(Announcement::getScope, "CLASS")
                            .eq(Announcement::getClassId, studentClassId)));
        } else {
            // 未加入班级的学生只能看到全校公告
            wrapper.eq(Announcement::getScope, "ALL");
        }
        wrapper.orderByDesc(Announcement::getCreateTime);

        Page<Announcement> page = new Page<>(pageNo, pageSize);
        Page<Announcement> result = announcementMapper.selectPage(page, wrapper);
        return PageResult.from(result);
    }

    /**
     * 管理端分页查询公告（支持筛选）
     */
    public PageResult<Announcement> pageForAdmin(AnnouncementQueryDTO query) {
        int pageNo = query.getPageNo() != null ? query.getPageNo() : 1;
        int pageSize = query.getPageSize() != null ? query.getPageSize() : 10;

        LambdaQueryWrapper<Announcement> wrapper = new LambdaQueryWrapper<>();
        // 标题模糊搜索
        if (StringUtils.hasText(query.getTitle())) {
            wrapper.like(Announcement::getTitle, query.getTitle());
        }
        // 范围筛选
        if (StringUtils.hasText(query.getScope())) {
            wrapper.eq(Announcement::getScope, query.getScope());
        }
        // 状态筛选
        if (query.getStatus() != null) {
            wrapper.eq(Announcement::getStatus, query.getStatus());
        }
        wrapper.orderByDesc(Announcement::getCreateTime);

        Page<Announcement> page = new Page<>(pageNo, pageSize);
        Page<Announcement> result = announcementMapper.selectPage(page, wrapper);
        return PageResult.from(result);
    }

    /**
     * 查询公告详情
     */
    public Announcement getById(Integer id) {
        Announcement announcement = announcementMapper.selectById(id);
        if (announcement == null) {
            throw new BusinessException(ErrorCode.ANNOUNCEMENT_NOT_FOUND);
        }
        return announcement;
    }

    /**
     * 创建公告
     */
    public Announcement create(AnnouncementDTO dto) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();

        Announcement announcement = new Announcement();
        announcement.setTitle(dto.getTitle());
        announcement.setContent(dto.getContent());
        announcement.setPublisherId(currentUser.getUserId());
        announcement.setScope(dto.getScope() != null ? dto.getScope() : "ALL");
        announcement.setClassId("CLASS".equals(dto.getScope()) ? dto.getClassId() : null);
        announcement.setStatus(dto.getStatus() != null ? dto.getStatus() : 0);
        announcement.setCreateTime(LocalDateTime.now());
        announcement.setUpdateTime(LocalDateTime.now());

        announcementMapper.insert(announcement);
        return announcement;
    }

    /**
     * 更新公告
     */
    public Announcement update(Integer id, AnnouncementDTO dto) {
        Announcement announcement = getById(id);
        checkPermission(announcement);

        announcement.setTitle(dto.getTitle());
        announcement.setContent(dto.getContent());
        String effectiveScope = dto.getScope() != null ? dto.getScope() : announcement.getScope();
        announcement.setScope(effectiveScope);
        announcement.setClassId("CLASS".equals(effectiveScope) ? dto.getClassId() : null);
        if (dto.getStatus() != null) {
            announcement.setStatus(dto.getStatus());
        }
        announcement.setUpdateTime(LocalDateTime.now());

        announcementMapper.updateById(announcement);
        return announcement;
    }

    /**
     * 删除公告
     */
    public void delete(Integer id) {
        Announcement announcement = getById(id);
        checkPermission(announcement);
        announcementMapper.deleteById(id);
    }

    /**
     * 发布/下架公告
     */
    public Announcement togglePublish(Integer id, Integer status) {
        Announcement announcement = getById(id);
        checkPermission(announcement);
        announcement.setStatus(status);
        announcement.setUpdateTime(LocalDateTime.now());
        announcementMapper.updateById(announcement);
        return announcement;
    }

    /**
     * 校验当前用户是否有权限修改公告（仅允许发布者本人修改）
     */
    private void checkPermission(Announcement announcement) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        if (!announcement.getPublisherId().equals(currentUser.getUserId())) {
            throw new BusinessException(ErrorCode.ANNOUNCEMENT_NO_PERMISSION);
        }
    }
}

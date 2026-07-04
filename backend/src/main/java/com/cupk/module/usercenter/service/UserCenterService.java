package com.cupk.module.usercenter.service;

import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.common.infrastructure.UserStatus;
import com.cupk.module.file.entity.FileMetadata;
import com.cupk.module.file.service.FileMetadataService;
import com.cupk.module.role.entity.SysRole;
import com.cupk.module.role.service.RoleService;
import com.cupk.module.user.entity.User;
import com.cupk.module.user.service.UserService;
import com.cupk.module.usercenter.dto.AvatarUpdateRequest;
import com.cupk.module.usercenter.dto.ChangePasswordRequest;
import com.cupk.module.usercenter.dto.CoverImageUpdateRequest;
import com.cupk.module.usercenter.dto.ProfileResponse;
import com.cupk.module.usercenter.dto.UpdateProfileRequest;
import com.cupk.security.CurrentUserInfo;
import com.cupk.security.CurrentUserInfoHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

/**
 * 个人中心业务服务
 * <p>
 * 提供个人资料查询与修改、密码修改、头像/背景图更新、角色查询、班级查询等功能。
 * 对应接口文档 v1.0 第 3 章。
 *
 * @author edu-star
 * @since 1.0
 */
@Service
public class UserCenterService {

    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final UserService userService;
    private final RoleService roleService;
    private final PasswordEncoder passwordEncoder;
    private final FileMetadataService fileMetadataService;

    public UserCenterService(UserService userService,
                             RoleService roleService,
                             PasswordEncoder passwordEncoder,
                             FileMetadataService fileMetadataService) {
        this.userService = userService;
        this.roleService = roleService;
        this.passwordEncoder = passwordEncoder;
        this.fileMetadataService = fileMetadataService;
    }

    /**
     * 查询当前登录用户个人资料
     */
    public ProfileResponse getProfile() {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        User user = userService.getById(currentUser.getUserId());

        ProfileResponse response = new ProfileResponse();
        response.setUserId(user.getId());
        response.setUsername(user.getUsername());
        response.setRealName(user.getRealName());
        response.setEmail(user.getEmail());
        response.setPhone(user.getPhone());
        response.setMajor(user.getMajor());
        response.setSubject(user.getSubject());
        response.setAvatarUrl(user.getAvatarUrl());
        response.setCoverImageUrl(user.getCoverImage());
        response.setSignature(user.getSignature());
        response.setStatus(user.getStatus());
        response.setStatusName(UserStatus.labelOf(user.getStatus()));

        // 角色信息
        SysRole role = roleService.getRoleByUserId(user.getId());
        if (role != null) {
            ProfileResponse.RoleInfo roleInfo = new ProfileResponse.RoleInfo();
            roleInfo.setRoleCode(role.getRoleName());
            roleInfo.setRoleName(RoleService.getRoleDisplayName(role.getRoleName()));
            response.setRoles(List.of(roleInfo));
        } else {
            response.setRoles(Collections.emptyList());
        }

        // 班级信息（班级模块尚未实现，返回 null）
        response.setClassInfo(null);

        // 学习统计（闯关/作业/论坛模块尚未实现，返回默认值）
        ProfileResponse.LearningStats stats = new ProfileResponse.LearningStats();
        stats.setTotalCoins(0);
        stats.setContinuousDays(0);
        stats.setMaxContinuousDays(0);
        stats.setPassedLevels(0);
        stats.setCompletedHomeworks(0);
        stats.setAiUnlocked(false);
        stats.setForumPosts(0);
        response.setLearningStats(stats);

        response.setCreatedTime(formatDateTime(user.getCreateTime()));
        response.setLastLoginTime(formatDateTime(user.getLastLoginTime()));
        return response;
    }

    /**
     * 修改当前登录用户个人资料
     */
    @Transactional
    public void updateProfile(UpdateProfileRequest request) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        User user = userService.getById(currentUser.getUserId());
        user.setRealName(request.getRealName());
        user.setPhone(request.getPhone());
        user.setMajor(request.getMajor());
        user.setSignature(request.getSignature());
        userService.updateById(user);
    }

    /**
     * 修改登录密码
     */
    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        User user = userService.getById(currentUser.getUserId());

        // 校验原密码
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.WRONG_OLD_PASSWORD);
        }

        // 校验两次新密码一致
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "两次输入的密码不一致");
        }

        // 新密码不能与原密码相同
        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "新密码不能与原密码相同");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userService.updateById(user);
    }

    /**
     * 修改个人头像
     *
     * @return 更新后的头像文件 ID 和 URL
     */
    @Transactional
    public ProfileResponse.AvatarResult updateAvatar(AvatarUpdateRequest request) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        User user = userService.getById(currentUser.getUserId());

        FileMetadata fileMeta = fileMetadataService.getById(request.getAvatarFileId());
        if (fileMeta == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "头像文件不存在");
        }

        user.setAvatarUrl(fileMeta.getUrl());
        userService.updateById(user);

        ProfileResponse.AvatarResult result = new ProfileResponse.AvatarResult();
        result.setAvatarFileId(request.getAvatarFileId());
        result.setAvatarUrl(fileMeta.getUrl());
        return result;
    }

    /**
     * 修改个人背景图
     *
     * @return 更新后的背景图文件 ID 和 URL
     */
    @Transactional
    public ProfileResponse.CoverImageResult updateCoverImage(CoverImageUpdateRequest request) {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        User user = userService.getById(currentUser.getUserId());

        FileMetadata fileMeta = fileMetadataService.getById(request.getCoverFileId());
        if (fileMeta == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "背景图文件不存在");
        }

        user.setCoverImage(fileMeta.getUrl());
        userService.updateById(user);

        ProfileResponse.CoverImageResult result = new ProfileResponse.CoverImageResult();
        result.setCoverFileId(request.getCoverFileId());
        result.setCoverImageUrl(fileMeta.getUrl());
        return result;
    }

    /**
     * 查询当前用户角色信息
     */
    public List<ProfileResponse.RoleInfo> getRoles() {
        CurrentUserInfo currentUser = CurrentUserInfoHolder.get();
        User user = userService.getById(currentUser.getUserId());
        SysRole role = roleService.getRoleByUserId(user.getId());
        if (role == null) {
            return Collections.emptyList();
        }
        ProfileResponse.RoleInfo roleInfo = new ProfileResponse.RoleInfo();
        roleInfo.setRoleCode(role.getRoleName());
        roleInfo.setRoleName(RoleService.getRoleDisplayName(role.getRoleName()));
        return List.of(roleInfo);
    }

    /**
     * 查询当前学生所属班级信息
     * <p>
     * 班级模块尚未实现，当前始终返回 null。
     */
    public ProfileResponse.ClassInfo getClassInfo() {
        // 班级模块尚未实现，返回 null
        return null;
    }

    private String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? null : dateTime.format(DATETIME_FORMATTER);
    }
}

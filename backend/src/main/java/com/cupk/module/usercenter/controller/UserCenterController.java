package com.cupk.module.usercenter.controller;

import com.cupk.common.infrastructure.Result;
import com.cupk.module.usercenter.dto.AvatarUpdateRequest;
import com.cupk.module.usercenter.dto.ChangePasswordRequest;
import com.cupk.module.usercenter.dto.CoverImageUpdateRequest;
import com.cupk.module.usercenter.dto.ProfileResponse;
import com.cupk.module.usercenter.dto.UpdateProfileRequest;
import com.cupk.module.usercenter.service.UserCenterService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 个人中心接口控制器
 * <p>
 * 提供个人资料查询与修改、密码修改、头像/背景图更新、角色查询、班级查询等功能。
 * 对应接口文档 v1.0 第 3 章。
 *
 * @author edu-star
 * @since 1.0
 */
@RestController
@RequestMapping("/api/user-center")
public class UserCenterController {

    private final UserCenterService userCenterService;

    public UserCenterController(UserCenterService userCenterService) {
        this.userCenterService = userCenterService;
    }

    /**
     * 查询个人资料
     */
    @GetMapping("/profile")
    public Result<ProfileResponse> getProfile() {
        return Result.success(userCenterService.getProfile());
    }

    /**
     * 修改个人资料
     */
    @PutMapping("/profile")
    public Result<Void> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        userCenterService.updateProfile(request);
        return Result.success("修改成功");
    }

    /**
     * 修改登录密码
     */
    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userCenterService.changePassword(request);
        return Result.success("密码修改成功，请重新登录");
    }

    /**
     * 修改个人头像
     */
    @PutMapping("/avatar")
    public Result<ProfileResponse.AvatarResult> updateAvatar(@Valid @RequestBody AvatarUpdateRequest request) {
        ProfileResponse.AvatarResult result = userCenterService.updateAvatar(request);
        return Result.success("头像修改成功", result);
    }

    /**
     * 修改个人背景图
     */
    @PutMapping("/cover-image")
    public Result<ProfileResponse.CoverImageResult> updateCoverImage(@Valid @RequestBody CoverImageUpdateRequest request) {
        ProfileResponse.CoverImageResult result = userCenterService.updateCoverImage(request);
        return Result.success("背景图修改成功", result);
    }

    /**
     * 查询当前用户角色信息
     */
    @GetMapping("/roles")
    public Result<List<ProfileResponse.RoleInfo>> getRoles() {
        return Result.success(userCenterService.getRoles());
    }

    /**
     * 重置头像为默认
     */
    @DeleteMapping("/avatar")
    public Result<Void> resetAvatar() {
        userCenterService.resetAvatar();
        return Result.success("已恢复默认头像");
    }

    /**
     * 重置背景图为默认
     */
    @DeleteMapping("/cover-image")
    public Result<Void> resetCoverImage() {
        userCenterService.resetCoverImage();
        return Result.success("已恢复默认背景");
    }

    /**
     * 查询当前学生所属班级信息
     */
    @GetMapping("/class")
    public Result<ProfileResponse.ClassInfo> getClassInfo() {
        return Result.success(userCenterService.getClassInfo());
    }
}

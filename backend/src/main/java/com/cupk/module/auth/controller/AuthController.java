package com.cupk.module.auth.controller;

import com.cupk.common.infrastructure.Result;
import com.cupk.module.auth.dto.TeacherLoginRequest;
import com.cupk.module.auth.dto.CurrentUserResponse;
import com.cupk.module.auth.dto.EmailRequest;
import com.cupk.module.auth.dto.EmailResponse;
import com.cupk.module.auth.dto.LoginResponse;
import com.cupk.module.auth.dto.LogoutRequest;
import com.cupk.module.auth.dto.PermissionsResponse;
import com.cupk.module.auth.dto.RefreshTokenRequest;
import com.cupk.module.auth.dto.StudentLoginRequest;
import com.cupk.module.auth.dto.StudentRegisterRequest;
import com.cupk.module.auth.dto.StudentRegisterResponse;
import com.cupk.module.auth.dto.TeacherRegisterRequest;
import com.cupk.module.auth.dto.TeacherRegisterResponse;
import com.cupk.module.auth.dto.TokenRefreshResponse;
import com.cupk.module.auth.captcha.CaptchaManager;
import com.cupk.module.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final CaptchaManager captchaManager;

    public AuthController(AuthService authService, CaptchaManager captchaManager) {
        this.authService = authService;
        this.captchaManager = captchaManager;
    }

    @GetMapping("/captcha")
    public Result<CaptchaManager.CaptchaResponse> getCaptcha() {
        return Result.success(captchaManager.generate());
    }

    @PostMapping("/send-verify-code")
    public Result<EmailResponse> sendEmailVerificationCode(@Valid @RequestBody EmailRequest emailRequest) {
        EmailResponse emailResponse = authService.generateAndStoreCode(emailRequest);
        return Result.success("验证码已发送", emailResponse);
    }

    @PostMapping("/student/register")
    public Result<StudentRegisterResponse> studentRegister(@Valid @RequestBody StudentRegisterRequest request) {
        StudentRegisterResponse response = authService.registerStudent(request);
        return Result.success("注册成功，请登录", response);
    }

    @PostMapping("/teacher/register")
    public Result<TeacherRegisterResponse> teacherRegister(@Valid @RequestBody TeacherRegisterRequest request) {
        TeacherRegisterResponse response = authService.registerTeacher(request);
        return Result.success("注册成功，请登录", response);
    }

    @PostMapping("/student/login")
    public Result<LoginResponse> studentLogin(@Valid @RequestBody StudentLoginRequest request) {
        LoginResponse response = authService.studentLogin(request);
        return Result.success("登录成功", response);
    }

    @PostMapping("/teacher/login")
    public Result<LoginResponse> teacherLogin(@Valid @RequestBody TeacherLoginRequest request) {
        LoginResponse response = authService.teacherLogin(request);
        return Result.success("登录成功", response);
    }

    @GetMapping("/me")
    public Result<CurrentUserResponse> getCurrentUser() {
        return Result.success(authService.getCurrentUser());
    }

    @PostMapping("/logout")
    public Result<Void> logout(@RequestBody(required = false) LogoutRequest request) {
        authService.logout();
        return Result.success("退出成功", null);
    }

    @PostMapping("/refresh")
    public Result<TokenRefreshResponse> refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
        TokenRefreshResponse response = authService.refreshToken(request.getRefreshToken());
        return Result.success("刷新成功", response);
    }

    @GetMapping("/permissions")
    public Result<PermissionsResponse> getPermissions() {
        return Result.success(authService.getPermissions());
    }
}

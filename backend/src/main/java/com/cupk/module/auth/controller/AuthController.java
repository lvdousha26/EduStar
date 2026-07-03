package com.cupk.module.auth.controller;

import com.cupk.common.infrastructure.Result;
import com.cupk.module.auth.dto.EmailRequest;
import com.cupk.module.auth.dto.EmailResponse;
import com.cupk.module.auth.dto.StudentRegisterRequest;
import com.cupk.module.auth.dto.StudentRegisterResponse;
import com.cupk.module.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * 请求邮箱验证码接口
     * @param emailRequest
     * @return
     */
    @PostMapping("/send-verify-code")
    public Result<EmailResponse> sendEmailVerificationCode(@Valid @RequestBody EmailRequest emailRequest) {
        EmailResponse emailResponse = authService.generateAndStoreCode(emailRequest);
        return Result.success(emailResponse);
    }

    /**
     * 学生注册接口
     * @param studentRegisterRequest
     * @return
     */
    @PostMapping("/student/register")
    public Result<StudentRegisterResponse> studentRegister(@Valid @RequestBody StudentRegisterRequest studentRegisterRequest) {
        StudentRegisterResponse studentRegisterResponse = authService.registerStudent(studentRegisterRequest);
        return Result.success(studentRegisterResponse);
    }
}

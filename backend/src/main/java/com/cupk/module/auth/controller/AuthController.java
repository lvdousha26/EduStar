package com.cupk.module.auth.controller;

import com.cupk.common.Result;
import com.cupk.module.auth.dto.EmailRequest;
import com.cupk.module.auth.dto.EmailResponse;
import com.cupk.module.auth.service.AuthService;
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

    //邮箱验证接口
    @PostMapping("/send-verify-code")
    public Result<EmailResponse> sendEmailVerificationCode(@RequestBody EmailRequest emailRequest) {
        EmailResponse emailResponse = authService.generateAndStoreCode(emailRequest);
        return Result.success(emailResponse);
    }

}

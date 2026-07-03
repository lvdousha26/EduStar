package com.cupk.module.auth.service;

import com.cupk.common.exception.BusinessException;
import com.cupk.common.module.EmailClient;
import com.cupk.common.module.EmailVerifyCodeManager;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.common.infrastructure.UserStatus;
import com.cupk.module.auth.dto.EmailRequest;
import com.cupk.module.auth.dto.EmailResponse;
import com.cupk.module.auth.dto.StudentRegisterRequest;
import com.cupk.module.auth.dto.StudentRegisterResponse;
import com.cupk.module.auth.enums.EmailVerifyPurpose;
import com.cupk.module.user.entity.User;
import com.cupk.module.user.service.UserService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class AuthService {

    private final EmailClient emailClient;
    private final EmailVerifyCodeManager emailVerifyCodeManager;
    private final UserService userService;

    public AuthService(EmailClient emailClient, EmailVerifyCodeManager emailVerifyCodeManager, UserService userService) {
        this.emailClient = emailClient;
        this.emailVerifyCodeManager = emailVerifyCodeManager;
        this.userService = userService;
    }

    public EmailResponse generateAndStoreCode(EmailRequest emailRequest) {
        if (userService.existsByEmail(emailRequest.getEmail())) {
            throw new BusinessException(ErrorCode.EMAIL_ALREADY_REGISTERED);
        }
        String code = emailVerifyCodeManager.createCode(emailRequest.getEmail(), emailRequest.getPurpose());
        emailClient.sendEmail(code, emailRequest);
        EmailResponse emailResponse = new EmailResponse();
        emailResponse.setEmail(emailRequest.getEmail());
        emailResponse.setExpireMinutes(emailVerifyCodeManager.getExpireMinutes());
        emailResponse.setRetryAfterSeconds(emailVerifyCodeManager.getRetryAfterSeconds());
        return emailResponse;
    }

    public StudentRegisterResponse registerStudent(StudentRegisterRequest studentRegisterRequest) {
        String email = studentRegisterRequest.getEmail();
        if (userService.existsByEmail(email)) {
            throw new BusinessException(ErrorCode.EMAIL_ALREADY_REGISTERED);
        }
        String verifyCode = studentRegisterRequest.getVerifyCode();
        emailVerifyCodeManager.verifyAndRemove(email, EmailVerifyPurpose.REGISTER, verifyCode);
        String major = studentRegisterRequest.getMajor();
        String password = studentRegisterRequest.getPassword();
        String confirmPassword = studentRegisterRequest.getConfirmPassword();
        if (!password.equals(confirmPassword)) {
            throw new BusinessException(ErrorCode.PASSWORD_NOT_CONFIRMED);
        }
        String realName = studentRegisterRequest.getRealName();
        User user = new User();
        //暂定昵称邮箱
        user.setUsername(email);
        user.setEmail(email);
        user.setPassword(password);
        user.setRealName(realName);
        user.setStatus(UserStatus.ACTIVE.getCode());
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userService.save(user);
        return new StudentRegisterResponse(user.getId(), user.getUsername(), user.getRealName());
    }
}

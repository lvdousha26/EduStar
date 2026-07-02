package com.cupk.module.auth.service;

import com.cupk.common.EmailClient;
import com.cupk.common.EmailVerifyCodeManager;
import com.cupk.module.auth.dto.EmailRequest;
import com.cupk.module.auth.dto.EmailResponse;
import com.cupk.module.auth.dto.StudentRegisterRequest;
import com.cupk.module.auth.dto.StudentRegisterResponse;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final EmailClient emailClient;
    private final EmailVerifyCodeManager emailVerifyCodeManager;

    public AuthService(EmailClient emailClient, EmailVerifyCodeManager emailVerifyCodeManager) {
        this.emailClient = emailClient;
        this.emailVerifyCodeManager = emailVerifyCodeManager;
    }

    public EmailResponse generateAndStoreCode(EmailRequest emailRequest) {
        String code = emailClient.sendEmail(emailRequest);
        emailVerifyCodeManager.createCode(emailRequest.getEmail(), code, emailRequest.getPurpose());
        EmailResponse emailResponse = new EmailResponse();
        emailResponse.setEmail(emailRequest.getEmail());
        emailResponse.setExpireMinutes(emailVerifyCodeManager.getExpireMinutes());
        emailResponse.setRetryAfterSeconds(emailVerifyCodeManager.getRetryAfterSeconds());
        return emailResponse;
    }

    public StudentRegisterResponse registerStudent(StudentRegisterRequest studentRegisterRequest) {
        throw new UnsupportedOperationException();
    }
}

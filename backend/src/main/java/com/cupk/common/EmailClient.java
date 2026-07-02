package com.cupk.common;

import com.cupk.module.auth.dto.EmailRequest;
import org.springframework.stereotype.Component;

@Component
public class EmailClient {
    public String sendEmail(EmailRequest emailRequest) {
        String verificationCode = SecureRandomCodeGenerator.generate();
        System.out.println(verificationCode);
        return verificationCode;
    }
}

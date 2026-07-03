package com.cupk.common.module;

import com.cupk.module.auth.dto.EmailRequest;
import org.springframework.stereotype.Component;

@Component
public class EmailClient {
    public void sendEmail(String code, EmailRequest emailRequest) {
        System.out.println("Sending email to " + emailRequest.getEmail());
        System.out.println("Verify code: " + code);
    }
}

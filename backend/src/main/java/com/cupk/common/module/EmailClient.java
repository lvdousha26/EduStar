package com.cupk.common.module;

import com.cupk.module.auth.dto.EmailRequest;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class EmailClient {

    private final JavaMailSender mailSender;

    public EmailClient(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendEmail(String code, EmailRequest emailRequest) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(emailRequest.getEmail());
        message.setSubject("EduStar 验证码");
        message.setText("您的验证码为：" + code + "，有效期5分钟，请勿泄露。");
        mailSender.send(message);
    }
}

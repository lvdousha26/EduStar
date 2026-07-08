package com.cupk.common.module;

import com.cupk.module.auth.dto.EmailRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
public class EmailClient {

    private final JavaMailSender mailSender;
    private final String mailFrom;

    public EmailClient(JavaMailSender mailSender,
                       @Value("${spring.mail.username}") String mailFrom) {
        this.mailSender = mailSender;
        this.mailFrom = mailFrom;
    }

    @Async
    public void sendEmail(String code, EmailRequest emailRequest) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("EduStar <" + mailFrom + ">");
        message.setTo(emailRequest.getEmail());
        message.setSubject("EduStar 验证码");
        message.setText("您的验证码为：" + code + "，有效期5分钟，请勿泄露。");
        mailSender.send(message);
    }
}

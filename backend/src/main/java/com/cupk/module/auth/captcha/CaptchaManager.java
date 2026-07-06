package com.cupk.module.auth.captcha;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;

@Component
public class CaptchaManager {

    private static final String CAPTCHA_PREFIX = "edu-star:captcha:";
    private static final Duration TTL = Duration.ofMinutes(5);

    private final StringRedisTemplate redisTemplate;

    public CaptchaManager(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public CaptchaResponse generate() {
        CaptchaUtils.CaptchaResult result = CaptchaUtils.generate();
        String key = UUID.randomUUID().toString().replace("-", "");
        redisTemplate.opsForValue().set(CAPTCHA_PREFIX + key, result.code().toLowerCase(), TTL);
        return new CaptchaResponse(key, result.imageBase64());
    }

    public boolean verify(String key, String code) {
        if (key == null || code == null) return false;
        String stored = redisTemplate.opsForValue().get(CAPTCHA_PREFIX + key);
        if (stored == null) return false;
        redisTemplate.delete(CAPTCHA_PREFIX + key);
        return stored.equals(code.trim().toLowerCase());
    }

    public record CaptchaResponse(String captchaKey, String captchaImage) {}
}

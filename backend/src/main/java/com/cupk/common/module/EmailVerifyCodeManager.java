package com.cupk.common.module;

import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.module.auth.enums.EmailVerifyPurpose;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Locale;

/**
 * 基于 Redis 的邮箱验证码管理器。
 * <p>
 * 负责验证码的生成、存储、校验与发送频率限制。
 */
@Component
public class EmailVerifyCodeManager {

    private static final String CODE_KEY_PREFIX = "edu-star:email-verify:code:";
    private static final String COOLDOWN_KEY_PREFIX = "edu-star:email-verify:cooldown:";

    private final StringRedisTemplate redisTemplate;
    @Getter
    private final Duration codeTtl;
    @Getter
    private final Duration cooldownTtl;
    @Getter
    private final long expireMinutes;
    @Getter
    private final long retryAfterSeconds;

    public EmailVerifyCodeManager(StringRedisTemplate redisTemplate,
                                  @Value("${app.verify-code.expire-minutes:5}") long expireMinutes,
                                  @Value("${app.verify-code.retry-after-seconds:60}") long retryAfterSeconds) {
        this.redisTemplate = redisTemplate;
        this.codeTtl = Duration.ofMinutes(expireMinutes);
        this.cooldownTtl = Duration.ofSeconds(retryAfterSeconds);
        this.expireMinutes = expireMinutes;
        this.retryAfterSeconds = retryAfterSeconds;
    }

    /**
     * 生成验证码并写入 Redis，同时设置发送冷却时间。
     *
     * @return 新生成的 6 位数字验证码
     */
    public String createCode(String email, EmailVerifyPurpose purpose) {
        String code = SecureRandomCodeGenerator.generateNumeric();
        String normalizedEmail = normalizeEmail(email);
        assertNotInCooldown(normalizedEmail, purpose);

        redisTemplate.opsForValue().set(codeKey(normalizedEmail, purpose), code, codeTtl);
        redisTemplate.opsForValue().set(cooldownKey(normalizedEmail, purpose), "1", cooldownTtl);
        return code;
    }

    /**
     * 校验验证码是否正确且未过期，校验成功后删除验证码（一次性使用）。
     */
    public void verifyAndRemove(String email, EmailVerifyPurpose purpose, String code) {
        String normalizedEmail = normalizeEmail(email);
        String codeKey = codeKey(normalizedEmail, purpose);
        String storedCode = redisTemplate.opsForValue().get(codeKey);
        if (storedCode == null || !storedCode.equals(code)) {
            throw new BusinessException(ErrorCode.VERIFY_CODE_INVALID);
        }
        redisTemplate.delete(codeKey);
    }

    /**
     * 仅校验验证码是否正确且未过期，不删除验证码。
     */
    public boolean matches(String email, EmailVerifyPurpose purpose, String code) {
        String normalizedEmail = normalizeEmail(email);
        String storedCode = redisTemplate.opsForValue().get(codeKey(normalizedEmail, purpose));
        return storedCode != null && storedCode.equals(code);
    }

    /**
     * 获取当前邮箱距离可再次发送验证码的剩余秒数，0 表示可以立即发送。
     */
    public long getCooldownRemainingSeconds(String email, EmailVerifyPurpose purpose) {
        String normalizedEmail = normalizeEmail(email);
        long ttl = redisTemplate.getExpire(cooldownKey(normalizedEmail, purpose));
        if (ttl <= 0) {
            return 0;
        }
        return ttl;
    }

    private void assertNotInCooldown(String email, EmailVerifyPurpose purpose) {
        if (getCooldownRemainingSeconds(email, purpose) > 0) {
            throw new BusinessException(ErrorCode.VERIFY_CODE_SEND_TOO_FREQUENT);
        }
    }

    private static String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "邮箱不能为空");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String codeKey(String email, EmailVerifyPurpose purpose) {
        return CODE_KEY_PREFIX + purpose.name() + ":" + email;
    }

    private static String cooldownKey(String email, EmailVerifyPurpose purpose) {
        return COOLDOWN_KEY_PREFIX + purpose.name() + ":" + email;
    }
}

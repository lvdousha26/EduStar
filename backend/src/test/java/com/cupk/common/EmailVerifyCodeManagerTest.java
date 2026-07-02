package com.cupk.common;

import com.cupk.module.auth.enums.EmailVerifyPurpose;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * EmailVerifyCodeManager 集成测试（依赖本地 Redis）。
 */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.verify-code.expire-minutes=5",
        "app.verify-code.retry-after-seconds=60"
})
@DisplayName("邮箱验证码管理器测试")
class EmailVerifyCodeManagerTest {

    private static final String TEST_EMAIL = "verify-code-test@example.com";
    private static final String TEST_CODE = "123456";

    @Autowired
    private EmailVerifyCodeManager emailVerifyCodeManager;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @BeforeEach
    void cleanRedisKeys() {
        Set<String> keys = redisTemplate.keys("edu-star:email-verify:*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }

    @Test
    @DisplayName("createCode 写入验证码并设置发送冷却")
    void createCode_shouldStoreCodeAndCooldownWhenNotLimited() {
        assertThat(emailVerifyCodeManager.getCooldownRemainingSeconds(TEST_EMAIL, EmailVerifyPurpose.REGISTER))
                .isZero();

        emailVerifyCodeManager.createCode(TEST_EMAIL, TEST_CODE, EmailVerifyPurpose.REGISTER);

        assertThat(emailVerifyCodeManager.matches(TEST_EMAIL, EmailVerifyPurpose.REGISTER, TEST_CODE))
                .isTrue();
        assertThat(emailVerifyCodeManager.getCooldownRemainingSeconds(TEST_EMAIL, EmailVerifyPurpose.REGISTER))
                .isGreaterThan(0);
    }

    @Test
    @DisplayName("createCode 冷却期内拒绝重复发送")
    void createCode_shouldRejectWhenInCooldown() {
        emailVerifyCodeManager.createCode(TEST_EMAIL, TEST_CODE, EmailVerifyPurpose.REGISTER);

        assertThatThrownBy(() -> emailVerifyCodeManager.createCode(TEST_EMAIL, "654321", EmailVerifyPurpose.REGISTER))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getCode())
                .isEqualTo(ErrorCode.VERIFY_CODE_SEND_TOO_FREQUENT.getCode());
    }

    @Test
    @DisplayName("createCode 邮箱为空时抛出参数错误")
    void createCode_shouldRejectBlankEmail() {
        assertThatThrownBy(() -> emailVerifyCodeManager.createCode("  ", TEST_CODE, EmailVerifyPurpose.REGISTER))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getCode())
                .isEqualTo(ErrorCode.BAD_REQUEST.getCode());
    }

    @Test
    @DisplayName("createCode 会规范化邮箱大小写与首尾空格")
    void createCode_shouldNormalizeEmail() {
        emailVerifyCodeManager.createCode("  User@Example.COM  ", TEST_CODE, EmailVerifyPurpose.REGISTER);

        assertThat(emailVerifyCodeManager.matches("user@example.com", EmailVerifyPurpose.REGISTER, TEST_CODE))
                .isTrue();
        assertThat(emailVerifyCodeManager.getCooldownRemainingSeconds("USER@EXAMPLE.COM", EmailVerifyPurpose.REGISTER))
                .isGreaterThan(0);
    }

    @Test
    @DisplayName("matches 验证码正确时返回 true")
    void matches_shouldReturnTrueWhenCodeMatches() {
        emailVerifyCodeManager.createCode(TEST_EMAIL, TEST_CODE, EmailVerifyPurpose.RESET_PASSWORD);

        assertThat(emailVerifyCodeManager.matches(TEST_EMAIL, EmailVerifyPurpose.RESET_PASSWORD, TEST_CODE))
                .isTrue();
    }

    @Test
    @DisplayName("matches 验证码错误时返回 false 且不删除验证码")
    void matches_shouldReturnFalseWhenCodeMismatch() {
        emailVerifyCodeManager.createCode(TEST_EMAIL, TEST_CODE, EmailVerifyPurpose.RESET_PASSWORD);

        assertThat(emailVerifyCodeManager.matches(TEST_EMAIL, EmailVerifyPurpose.RESET_PASSWORD, "000000"))
                .isFalse();
        assertThat(emailVerifyCodeManager.matches(TEST_EMAIL, EmailVerifyPurpose.RESET_PASSWORD, TEST_CODE))
                .isTrue();
    }

    @Test
    @DisplayName("verifyAndRemove 校验成功后删除验证码")
    void verifyAndRemove_shouldDeleteCodeWhenMatched() {
        emailVerifyCodeManager.createCode(TEST_EMAIL, TEST_CODE, EmailVerifyPurpose.TEACHER_REGISTER);

        emailVerifyCodeManager.verifyAndRemove(TEST_EMAIL, EmailVerifyPurpose.TEACHER_REGISTER, TEST_CODE);

        assertThat(emailVerifyCodeManager.matches(TEST_EMAIL, EmailVerifyPurpose.TEACHER_REGISTER, TEST_CODE))
                .isFalse();
    }

    @Test
    @DisplayName("verifyAndRemove 验证码错误时抛出业务异常")
    void verifyAndRemove_shouldRejectWhenCodeInvalid() {
        emailVerifyCodeManager.createCode(TEST_EMAIL, TEST_CODE, EmailVerifyPurpose.REGISTER);

        assertThatThrownBy(() -> emailVerifyCodeManager.verifyAndRemove(TEST_EMAIL, EmailVerifyPurpose.REGISTER, "000000"))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getCode())
                .isEqualTo(ErrorCode.VERIFY_CODE_INVALID.getCode());
    }

    @Test
    @DisplayName("不同验证码用途彼此隔离")
    void shouldIsolateCodesByPurpose() {
        emailVerifyCodeManager.createCode(TEST_EMAIL, "111111", EmailVerifyPurpose.REGISTER);
        emailVerifyCodeManager.createCode(TEST_EMAIL, "222222", EmailVerifyPurpose.RESET_PASSWORD);

        assertThat(emailVerifyCodeManager.matches(TEST_EMAIL, EmailVerifyPurpose.REGISTER, "111111"))
                .isTrue();
        assertThat(emailVerifyCodeManager.matches(TEST_EMAIL, EmailVerifyPurpose.RESET_PASSWORD, "222222"))
                .isTrue();
        assertThat(emailVerifyCodeManager.matches(TEST_EMAIL, EmailVerifyPurpose.REGISTER, "222222"))
                .isFalse();
    }
}

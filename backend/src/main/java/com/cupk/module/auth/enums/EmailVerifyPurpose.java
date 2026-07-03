package com.cupk.module.auth.enums;

import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;

/**
 * 邮箱验证码用途，与接口文档 §2.3 保持一致。
 */
public enum EmailVerifyPurpose {

    REGISTER,
    TEACHER_REGISTER,
    RESET_PASSWORD;

    public static EmailVerifyPurpose fromValue(String value) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "验证码用途不能为空");
        }
        try {
            return EmailVerifyPurpose.valueOf(value.trim());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "验证码用途不合法");
        }
    }
}

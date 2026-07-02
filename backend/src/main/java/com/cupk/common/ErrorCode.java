package com.cupk.common;

import lombok.Getter;

/**
 * 统一错误码枚举
 * <p>
 * 涵盖计算机智慧教育平台所有业务模块的错误码定义，
 * 与接口文档 v1.0 第 1.7 节保持一致。
 *
 * @author edu-star
 * @since 1.0
 */
@Getter
public enum ErrorCode {

    /** 成功 */
    SUCCESS(200, "操作成功"),

    /** JWT缺失 */
    UNAUTHORIZED(401, "用户未登录"),

    /** JWT过期 */
    TOKEN_EXPIRED(401, "用户令牌已过期"),

    /** 请求参数错误 */
    BAD_REQUEST(400, "请求参数错误"),

    /** 验证码错误或过期 */
    VERIFY_CODE_INVALID(10007, "验证码错误或过期"),

    /** 验证码发送过于频繁 */
    VERIFY_CODE_SEND_TOO_FREQUENT(400, "请稍后再试");

    /** 错误码 */
    private final int code;

    /** 错误信息 */
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}

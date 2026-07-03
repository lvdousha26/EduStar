package com.cupk.common.infrastructure;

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

    /** 请求参数错误 */
    BAD_REQUEST(400, "请求参数错误"),

    /** 验证码发送过于频繁 */
    VERIFY_CODE_SEND_TOO_FREQUENT(400, "请稍后再试"),

    /** JWT缺失 */
    UNAUTHORIZED(401, "用户未登录"),

    /** JWT过期 */
    TOKEN_EXPIRED(401, "用户令牌已过期"),

    FORBIDDEN(403, "用户无权限访问"),

    /** 验证码错误或过期 */
    VERIFY_CODE_INVALID(10007, "验证码错误或过期"),

    /** 两次密码输入不一致 */
    PASSWORD_NOT_CONFIRMED(10008, "两次密码不一致"),

    /** 服务器内部错误 */
    SERVER_INTERNAL_ERROR(501, "服务器内部出错"),

    /** 邮箱尝试重复注册 */
    EMAIL_ALREADY_REGISTERED(10006, "邮箱已注册");

    /** 错误码 */
    private final int code;

    /** 错误信息 */
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}

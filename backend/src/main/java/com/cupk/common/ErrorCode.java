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

    /** 用户名或密码错误 */
    BAD_CREDENTIALS(10001, "用户名或密码错误"),
    /** 账号已被禁用 */
    ACCOUNT_DISABLED(10002, "账号已被禁用"),

    /** 公告不存在 */
    ANNOUNCEMENT_NOT_FOUND(80001, "公告不存在"),
    /** 无权限修改此公告 */
    ANNOUNCEMENT_NO_PERMISSION(80002, "无权限修改此公告");

    /** 错误码 */
    private final int code;

    /** 错误信息 */
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}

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

    // ==================== AI 助手模块 ====================

    /** AI功能未解锁 */
    AI_NOT_UNLOCKED(403, "请先解锁AI功能"),

    /** AI服务异常 */
    AI_SERVICE_ERROR(503, "AI服务暂时不可用"),

    /** AI功能已解锁 */
    AI_ALREADY_UNLOCKED(400, "已解锁，无需重复购买"),

    /** AI会话不存在 */
    SESSION_NOT_FOUND(404, "会话不存在"),

    /** 订单不存在 */
    ORDER_NOT_FOUND(404, "订单不存在"),

    /** 文件上传失败 */
    FILE_UPLOAD_FAILED(500, "文件上传失败"),

    /** 文件类型不允许 */
    FILE_TYPE_NOT_ALLOWED(400, "文件类型不允许"),

    /** 参数校验失败 */
    PARAM_ERROR(400, "参数校验失败");

    /** 错误码 */
    private final int code;

    /** 错误信息 */
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}

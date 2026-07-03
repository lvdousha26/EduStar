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

    // ==================== 通用 ====================
    BAD_REQUEST(400, "请求参数错误"),
    FORBIDDEN(403, "无权限"),
    NOT_FOUND(404, "资源不存在"),
    INTERNAL_ERROR(500, "服务器内部错误"),

    // ==================== Banner 管理 (30001-30009) ====================
    BANNER_NOT_FOUND(30001, "Banner不存在"),
    BANNER_IMAGE_UPLOAD_FAILED(30002, "Banner图片上传失败"),

    // ==================== 文件相关 (60001-60009) ====================
    FILE_TOO_LARGE(60001, "文件大小超出限制"),
    FILE_TYPE_NOT_ALLOWED(60002, "文件类型不允许"),
    FILE_UPLOAD_FAILED(60003, "文件上传失败");

    /** 错误码 */
    private final int code;

    /** 错误信息 */
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}

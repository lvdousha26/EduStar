package com.cupk.common;

import lombok.Getter;

@Getter
public enum ErrorCode {

    // 通用错误
    SUCCESS(200, "success"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未授权"),
    FORBIDDEN(403, "无权限"),
    NOT_FOUND(404, "资源不存在"),
    INTERNAL_ERROR(500, "服务器内部错误"),

    // Banner 相关错误 30001-30009
    BANNER_NOT_FOUND(30001, "Banner不存在"),
    BANNER_IMAGE_UPLOAD_FAILED(30002, "Banner图片上传失败"),

    // 文件相关
    FILE_TOO_LARGE(60001, "文件大小超出限制"),
    FILE_TYPE_NOT_ALLOWED(60002, "文件类型不允许"),
    FILE_UPLOAD_FAILED(60003, "文件上传失败");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}

package com.cupk.common;

import lombok.Getter;

/**
 * 业务异常类
 * <p>
 * 用于在业务逻辑中抛出可被全局异常处理器捕获的异常，
 * 携带 {@link ErrorCode} 错误码和提示信息。
 *
 * @author edu-star
 * @since 1.0
 */
@Getter
public class BusinessException extends RuntimeException {

    /** 业务错误码 */
    private final int code;

    /**
     * 通过 ErrorCode 枚举创建异常（推荐）
     *
     * @param errorCode 错误码枚举
     */
    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }

    /**
     * 通过 ErrorCode 枚举 + 自定义消息创建异常
     *
     * @param errorCode 错误码枚举
     * @param message   自定义消息（覆盖枚举中的默认消息）
     */
    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.code = errorCode.getCode();
    }

    /**
     * 通过原始 code + message 创建异常（兼容旧用法）
     *
     * @param code    错误码
     * @param message 错误信息
     */
    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }
}

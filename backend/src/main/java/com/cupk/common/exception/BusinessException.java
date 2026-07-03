package com.cupk.common.exception;

import com.cupk.common.infrastructure.ErrorCode;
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
    private final ErrorCode errorCode;

    /**
     * 通过 ErrorCode 枚举创建异常（推荐）
     *
     * @param errorCode 错误码枚举
     */
    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    /**
     * 通过 ErrorCode 枚举 + 自定义消息创建异常
     *
     * @param errorCode 错误码枚举
     * @param message   自定义消息（覆盖枚举中的默认消息）
     */
    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
}

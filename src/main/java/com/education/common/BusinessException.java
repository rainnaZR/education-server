package com.education.common;

import lombok.Getter;

/**
 * 可预期的业务异常，携带错误码与对用户可见的错误文案，由全局异常处理器统一转为 Result。
 */
@Getter
public class BusinessException extends RuntimeException {

    private final int code;

    /**
     * 使用预定义错误码构造业务异常。
     *
     * @param errorCode 错误码枚举
     */
    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }

    /**
     * 使用自定义错误码与文案构造业务异常。
     *
     * @param code    错误码
     * @param message 错误文案
     */
    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }
}

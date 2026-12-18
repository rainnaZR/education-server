package com.education.common;

import lombok.Getter;

/**
 * 统一接口响应结构：{ code, data, message }，code = 0 表示成功。
 *
 * @param <T> 业务数据类型
 */
@Getter
public class Result<T> {

    private final int code;
    private final T data;
    private final String message;

    /**
     * 私有构造，外部通过 success / failure 工厂方法创建。
     *
     * @param code    响应码
     * @param data    响应数据
     * @param message 响应提示
     */
    private Result(int code, T data, String message) {
        this.code = code;
        this.data = data;
        this.message = message;
    }

    /**
     * 构造带数据的成功响应。
     *
     * @param data 业务数据
     * @param <T>  业务数据类型
     * @return code 为 0 的成功响应
     */
    public static <T> Result<T> success(T data) {
        return new Result<>(ErrorCode.SUCCESS.getCode(), data, ErrorCode.SUCCESS.getMessage());
    }

    /**
     * 构造无数据的成功响应。
     *
     * @param <T> 业务数据类型
     * @return code 为 0 的成功响应
     */
    public static <T> Result<T> success() {
        return success(null);
    }

    /**
     * 构造失败响应。
     *
     * @param code    错误码
     * @param message 错误提示
     * @param <T>     业务数据类型
     * @return 失败响应
     */
    public static <T> Result<T> failure(int code, String message) {
        return new Result<>(code, null, message);
    }
}

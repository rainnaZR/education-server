package com.education.common;

import lombok.Getter;

/**
 * 统一错误码定义：0 表示成功，其余为业务或 HTTP 语义错误码。
 */
@Getter
public enum ErrorCode {

    SUCCESS(0, "success"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无权限访问"),
    LOGIN_FAILED(1001, "账号或密码错误"),
    UNIT_NOT_FOUND(2001, "单元不存在"),
    UNIT_NO_DUPLICATE(2002, "该学期下单元序号已存在"),
    UNIT_HAS_VOCABULARIES(2003, "该单元下存在单词，请先删除单词"),
    VOCABULARY_NOT_FOUND(2010, "单词不存在"),
    VOCABULARY_WORD_DUPLICATE(2011, "该单元下单词已存在"),
    IMPORT_FILE_EMPTY(2020, "导入文件为空"),
    IMPORT_FILE_INVALID(2021, "导入文件格式不正确，请使用模板文件"),
    INTERNAL_ERROR(500, "系统异常，请稍后重试");

    private final int code;
    private final String message;

    /**
     * 构造错误码枚举项。
     *
     * @param code    业务/HTTP 错误码
     * @param message 默认错误文案
     */
    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}

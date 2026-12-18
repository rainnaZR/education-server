package com.education.auth.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 登录请求参数。
 *
 * @param username 登录账号
 * @param password 登录密码
 */
public record LoginRequest(

        @NotBlank(message = "请输入账号")
        String username,

        @NotBlank(message = "请输入密码")
        String password
) {
}

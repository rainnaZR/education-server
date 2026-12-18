package com.education.security;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/**
 * 登录用户上下文，作为 Spring Security Authentication 的 principal 存入 SecurityContext。
 */
@Getter
@AllArgsConstructor
public class LoginUser {

    private final Long id;
    private final String username;
    private final List<String> roles;
}

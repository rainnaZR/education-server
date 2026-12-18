package com.education.auth.dto;

import com.education.user.entity.SysUser;

import java.util.List;

/**
 * 返回给前端的用户信息。
 *
 * @param id     用户 ID
 * @param name   用户姓名
 * @param avatar 头像地址，可为空
 * @param roles  角色编码列表
 */
public record UserInfoResponse(Long id, String name, String avatar, List<String> roles) {

    /**
     * 由用户实体转换为前端响应结构，把单个 roleCode 映射为 roles 数组。
     *
     * @param user 用户实体，不能为 null
     * @return 用户信息响应
     */
    public static UserInfoResponse from(SysUser user) {
        String roleCode = user.getRoleCode();
        List<String> roles = roleCode == null || roleCode.isBlank() ? List.of() : List.of(roleCode);
        return new UserInfoResponse(user.getId(), user.getName(), user.getAvatar(), roles);
    }
}

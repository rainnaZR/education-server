package com.education.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户实体，对应 sys_user 表；管理端（家长/管理员）与学生共用，通过 roleCode 区分角色。
 */
@Data
@TableName("sys_user")
public class SysUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    private String password;

    private String name;

    private String avatar;

    /**
     * 角色编码：ADMIN-管理员（家长）、STUDENT-学生。
     */
    private String roleCode;

    /**
     * 状态：1-启用，0-禁用。
     */
    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}

package com.education.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.education.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户表 Mapper，基础 CRUD 由 MyBatis-Plus BaseMapper 提供。
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}

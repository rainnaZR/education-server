package com.education.auth;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.education.auth.dto.LoginRequest;
import com.education.auth.dto.LoginResponse;
import com.education.auth.dto.UserInfoResponse;
import com.education.common.BusinessException;
import com.education.common.ErrorCode;
import com.education.security.JwtTokenProvider;
import com.education.user.entity.SysUser;
import com.education.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 认证业务服务：账号密码登录校验与当前用户信息查询。
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final int STATUS_ENABLED = 1;

    private final SysUserMapper sysUserMapper;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordEncoder passwordEncoder;

    /**
     * 账号密码登录：校验用户存在、状态启用且 BCrypt 密码匹配，成功则签发 JWT。
     * 为不暴露账号是否存在，所有校验失败都统一抛出「账号或密码错误」业务异常。
     *
     * @param request 登录参数
     * @return 访问令牌与用户信息
     */
    public LoginResponse login(LoginRequest request) {
        String username = request.username().trim();
        SysUser user = sysUserMapper.selectOne(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username));
        if (user == null
                || !Integer.valueOf(STATUS_ENABLED).equals(user.getStatus())
                || !passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }
        String token = jwtTokenProvider.generateToken(user.getId(), user.getUsername(), user.getRoleCode());
        return new LoginResponse(token, UserInfoResponse.from(user));
    }

    /**
     * 按用户 ID 查询当前登录用户信息，用户不存在时抛出未登录业务异常。
     *
     * @param userId 登录用户 ID
     * @return 最新用户信息
     */
    public UserInfoResponse getCurrentUser(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return UserInfoResponse.from(user);
    }
}

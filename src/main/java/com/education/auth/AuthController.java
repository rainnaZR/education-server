package com.education.auth;

import com.education.auth.dto.LoginRequest;
import com.education.auth.dto.LoginResponse;
import com.education.auth.dto.UserInfoResponse;
import com.education.common.BusinessException;
import com.education.common.ErrorCode;
import com.education.common.Result;
import com.education.security.LoginUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口：登录、退出、获取当前用户信息。
 */
@Tag(name = "认证")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * 账号密码登录，成功后返回 JWT 与用户信息。
     *
     * @param request 登录参数
     * @return 登录结果
     */
    @Operation(summary = "账号密码登录")
    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.success(authService.login(request));
    }

    /**
     * 退出登录：JWT 无状态，服务端不保存会话，前端收到成功后清除本地 token 即可。
     *
     * @return 成功响应
     */
    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public Result<Void> logout() {
        return Result.success();
    }

    /**
     * 获取当前登录用户信息。
     *
     * @param loginUser 由 JWT 过滤器写入的当前登录用户
     * @return 当前用户信息
     */
    @Operation(summary = "获取当前登录用户信息")
    @GetMapping("/me")
    public Result<UserInfoResponse> me(
            @Parameter(hidden = true) @AuthenticationPrincipal LoginUser loginUser) {
        if (loginUser == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return Result.success(authService.getCurrentUser(loginUser.getId()));
    }
}

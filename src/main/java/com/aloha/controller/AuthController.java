package com.aloha.controller;

import com.aloha.common.Result;
import com.aloha.model.dto.LoginRequest;
import com.aloha.model.dto.RefreshRequest;
import com.aloha.model.dto.RegisterRequest;
import com.aloha.model.vo.LoginVO;
import com.aloha.security.SecurityUtils;
import com.aloha.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口 — 注册、登录、刷新令牌、登出。
 * <p>
 * 所有接口均无需登录鉴权，白名单在 {@code SecurityConfig} 中放行。
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    /**
     * 邮箱注册。
     *
     * @param request 邮箱 + 密码（6-32位）
     * @return 注册成功后返回 JWT 令牌对及用户信息
     */
    @PostMapping("/register")
    public Result<LoginVO> register(@Valid @RequestBody RegisterRequest request) {
        return Result.success(userService.register(request));
    }

    /**
     * 邮箱登录。
     *
     * @param request 邮箱 + 密码
     * @return 登录成功后返回 JWT 令牌对及用户信息
     */
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest request) {
        return Result.success(userService.login(request));
    }

    /**
     * 刷新 access token。
     * <p>
     * 使用 refresh token 换取新的 access token 和 refresh token，
     * 旧的 refresh token 立即失效（滚动刷新）。
     *
     * @param request refreshToken
     * @return 新的 JWT 令牌对
     */
    @PostMapping("/refresh")
    public Result<LoginVO> refresh(@Valid @RequestBody RefreshRequest request) {
        return Result.success(userService.refreshToken(request.getRefreshToken()));
    }

    /**
     * 登出。
     * <p>
     * 吊销当前用户的 refresh token，使其无法再用于刷新。
     * 需要携带有效的 access token。
     */
    @PostMapping("/logout")
    public Result<Void> logout() {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId != null) {
            userService.logout(userId);
        }
        return Result.success();
    }
}

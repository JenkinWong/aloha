package com.aloha.service;

import com.aloha.model.dto.ChangePasswordRequest;
import com.aloha.model.dto.LoginRequest;
import com.aloha.model.dto.RegisterRequest;
import com.aloha.model.vo.LoginVO;

/**
 * 用户认证与账户管理服务。
 */
public interface UserService {

    /**
     * 邮箱注册新用户。
     *
     * @param request 邮箱 + 密码
     * @return JWT 令牌对及用户信息
     * @throws com.aloha.common.BusinessException 邮箱已被注册
     */
    LoginVO register(RegisterRequest request);

    /**
     * 邮箱登录。
     *
     * @param request 邮箱 + 密码
     * @return JWT 令牌对及用户信息
     * @throws com.aloha.common.BusinessException 邮箱或密码错误、账号已禁用
     */
    LoginVO login(LoginRequest request);

    /**
     * 修改密码。
     * <p>
     * 需校验旧密码正确后才会更新，修改成功后吊销 refresh token（强制重新登录）。
     *
     * @param userId  当前登录用户 ID
     * @param request 旧密码 + 新密码
     * @throws com.aloha.common.BusinessException 原密码错误
     */
    void changePassword(Long userId, ChangePasswordRequest request);

    /**
     * 注销账号（逻辑删除）。
     * <p>
     * 执行后用户数据标记为已删除，同时吊销 refresh token。
     *
     * @param userId 当前登录用户 ID
     */
    void deleteAccount(Long userId);

    /**
     * 刷新令牌。
     * <p>
     * 校验 refresh token 的有效性及是否与 Redis 中存储的一致，
     * 通过后签发新的令牌对（旧的 refresh token 被替换）。
     *
     * @param refreshToken 已签发的 refresh token
     * @return 新的 JWT 令牌对
     * @throws com.aloha.common.BusinessException token 无效、过期或已吊销
     */
    LoginVO refreshToken(String refreshToken);

    /**
     * 登出。
     * <p>
     * 删除 Redis 中的 refresh token，使其不可再用于刷新。
     *
     * @param userId 当前登录用户 ID
     */
    void logout(Long userId);
}

package com.aloha.service.impl;

import com.aloha.common.BusinessException;
import com.aloha.mapper.UserMapper;
import com.aloha.model.dto.ChangePasswordRequest;
import com.aloha.model.dto.LoginRequest;
import com.aloha.model.dto.RegisterRequest;
import com.aloha.model.entity.User;
import com.aloha.model.vo.LoginVO;
import com.aloha.model.vo.UserVO;
import com.aloha.security.JwtUtils;
import com.aloha.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;

/**
 * 用户认证与账户管理服务实现。
 * <p>
 * 核心流程：
 * <ul>
 *   <li>注册/登录 → 签发 JWT access token（30min）+ refresh token（7d），后者存 Redis</li>
 *   <li>刷新 → 校验 Redis 中的 refresh token，滚动替换</li>
 *   <li>改密/注销/登出 → 删除 Redis 中的 refresh token，使其立即失效</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    /** Redis key 前缀: aloha:auth:refresh:{userId} */
    private static final String REFRESH_KEY_PREFIX = "aloha:auth:refresh:";

    /** refresh token 在 Redis 中的保存天数 */
    private static final long REFRESH_TOKEN_TTL_DAYS = 7;

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final StringRedisTemplate redisTemplate;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginVO register(RegisterRequest request) {
        // 邮箱唯一性校验
        User exist = userMapper.selectByEmail(request.getEmail());
        if (exist != null) {
            throw new BusinessException("该邮箱已被注册");
        }
        // 创建用户
        User user = new User();
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setStatus(1);
        userMapper.insert(user);
        return buildLoginVO(user);
    }

    @Override
    public LoginVO login(LoginRequest request) {
        User user = userMapper.selectByEmail(request.getEmail());
        if (user == null) {
            throw new BusinessException("邮箱或密码错误");
        }
        // 密码校验（BCrypt 慢比较，可抗暴力破解）
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException("邮箱或密码错误");
        }
        // 状态校验
        if (user.getStatus() == 0) {
            throw new BusinessException("账号已被禁用");
        }
        return buildLoginVO(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = userMapper.selectById(userId);
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException("原密码错误");
        }
        // 更新密码并吊销所有旧令牌，强制重新登录
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userMapper.updateById(user);
        redisTemplate.delete(REFRESH_KEY_PREFIX + userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteAccount(Long userId) {
        // MyBatis Plus @TableLogic 逻辑删除
        userMapper.deleteById(userId);
        redisTemplate.delete(REFRESH_KEY_PREFIX + userId);
    }

    @Override
    public LoginVO refreshToken(String refreshToken) {
        // 1. 校验 JWT 签名与有效期
        if (!jwtUtils.validateToken(refreshToken)) {
            throw new BusinessException(401, "refresh token 已过期或无效");
        }
        Long userId = jwtUtils.getUserIdFromToken(refreshToken);
        // 2. 校验与 Redis 中存储的是否一致（防重放）
        String stored = redisTemplate.opsForValue().get(REFRESH_KEY_PREFIX + userId);
        if (stored == null || !stored.equals(refreshToken)) {
            throw new BusinessException(401, "refresh token 已失效");
        }
        // 3. 校验用户仍存在且正常
        User user = userMapper.selectById(userId);
        if (user == null || user.getStatus() == 0) {
            throw new BusinessException(401, "用户不存在或已禁用");
        }
        return buildLoginVO(user);
    }

    @Override
    public void logout(Long userId) {
        redisTemplate.delete(REFRESH_KEY_PREFIX + userId);
    }

    /**
     * 签发令牌对并存入 Redis。
     * <p>
     * 每次调用会生成全新的 access token + refresh token，
     * refresh token 写入 Redis，覆盖旧值，实现滚动刷新。
     */
    private LoginVO buildLoginVO(User user) {
        String accessToken = jwtUtils.generateAccessToken(user.getId());
        String refreshToken = jwtUtils.generateRefreshToken(user.getId());
        // 写入 Redis 并设 TTL，与 refresh token 有效期对齐
        redisTemplate.opsForValue().set(
                REFRESH_KEY_PREFIX + user.getId(),
                refreshToken,
                Duration.ofDays(REFRESH_TOKEN_TTL_DAYS)
        );
        return LoginVO.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .user(UserVO.builder()
                        .id(user.getId())
                        .email(user.getEmail())
                        .build())
                .build();
    }
}

package com.aloha.controller;

import com.aloha.common.BusinessException;
import com.aloha.common.GlobalExceptionHandler;
import com.aloha.model.vo.LoginVO;
import com.aloha.model.vo.UserVO;
import com.aloha.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = {
        AuthController.class,
        GlobalExceptionHandler.class,
        JacksonAutoConfiguration.class,
        HttpMessageConvertersAutoConfiguration.class,
        WebMvcAutoConfiguration.class
})
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
@DisplayName("AuthController 单元测试")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
    }

    private LoginVO buildLoginVO() {
        return LoginVO.builder()
                .accessToken("access-token-mock")
                .refreshToken("refresh-token-mock")
                .user(UserVO.builder()
                        .id(1L)
                        .email("test@example.com")
                        .build())
                .build();
    }

    // ==================== 注册 ====================

    @Nested
    @DisplayName("POST /api/v1/auth/register")
    class Register {

        @Test
        @DisplayName("正常注册 → 200 + 返回令牌")
        void register_validRequest_returnTokens() throws Exception {
            LoginVO mockVO = buildLoginVO();
            when(userService.register(any())).thenReturn(mockVO);

            String body = """
                    {
                        "email": "test@example.com",
                        "password": "123456"
                    }""";

            mockMvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.accessToken").value("access-token-mock"))
                    .andExpect(jsonPath("$.data.refreshToken").value("refresh-token-mock"))
                    .andExpect(jsonPath("$.data.user.email").value("test@example.com"));

            verify(userService).register(any());
        }

        @Test
        @DisplayName("邮箱格式错误 → 400 + 校验提示")
        void register_invalidEmail_return400() throws Exception {
            String body = """
                    {
                        "email": "not-an-email",
                        "password": "123456"
                    }""";

            mockMvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400))
                    .andExpect(jsonPath("$.message").value("email: 邮箱格式不正确"));

            verify(userService, never()).register(any());
        }

        @Test
        @DisplayName("密码长度不足 → 400 + 校验提示")
        void register_shortPassword_return400() throws Exception {
            String body = """
                    {
                        "email": "test@example.com",
                        "password": "12"
                    }""";

            mockMvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400))
                    .andExpect(jsonPath("$.message").value("password: 密码长度需在6-32位之间"));

            verify(userService, never()).register(any());
        }

        @Test
        @DisplayName("邮箱已被注册 → 500 + 错误信息")
        void register_duplicateEmail_return500() throws Exception {
            when(userService.register(any())).thenThrow(new BusinessException("该邮箱已被注册"));

            String body = """
                    {
                        "email": "exist@example.com",
                        "password": "123456"
                    }""";

            mockMvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("该邮箱已被注册"));
        }
    }

    // ==================== 登录 ====================

    @Nested
    @DisplayName("POST /api/v1/auth/login")
    class Login {

        @Test
        @DisplayName("正常登录 → 200 + 返回令牌")
        void login_validCredentials_returnTokens() throws Exception {
            LoginVO mockVO = buildLoginVO();
            when(userService.login(any())).thenReturn(mockVO);

            String body = """
                    {
                        "email": "test@example.com",
                        "password": "123456"
                    }""";

            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.accessToken").value("access-token-mock"));

            verify(userService).login(any());
        }

        @Test
        @DisplayName("邮箱或密码错误 → 500 + 错误信息")
        void login_badCredentials_return500() throws Exception {
            when(userService.login(any())).thenThrow(new BusinessException("邮箱或密码错误"));

            String body = """
                    {
                        "email": "test@example.com",
                        "password": "wrong"
                    }""";

            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("邮箱或密码错误"));
        }

        @Test
        @DisplayName("邮箱为空 → 400 + 校验提示")
        void login_emptyEmail_return400() throws Exception {
            String body = """
                    {
                        "email": "",
                        "password": "123456"
                    }""";

            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));

            verify(userService, never()).login(any());
        }
    }

    // ==================== 刷新令牌 ====================

    @Nested
    @DisplayName("POST /api/v1/auth/refresh")
    class Refresh {

        @Test
        @DisplayName("正常刷新 → 200 + 新令牌")
        void refresh_validToken_returnNewTokens() throws Exception {
            LoginVO mockVO = buildLoginVO();
            when(userService.refreshToken(any())).thenReturn(mockVO);

            String body = """
                    {
                        "refreshToken": "old-refresh-token"
                    }""";

            mockMvc.perform(post("/api/v1/auth/refresh")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.accessToken").value("access-token-mock"));

            verify(userService).refreshToken("old-refresh-token");
        }

        @Test
        @DisplayName("token 无效 → 401 + 错误信息")
        void refresh_expiredToken_return401() throws Exception {
            when(userService.refreshToken(any())).thenThrow(
                    new BusinessException(401, "refresh token 已过期或无效"));

            String body = """
                    {
                        "refreshToken": "expired-token"
                    }""";

            mockMvc.perform(post("/api/v1/auth/refresh")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(401))
                    .andExpect(jsonPath("$.message").value("refresh token 已过期或无效"));
        }

        @Test
        @DisplayName("refreshToken 为空 → 400 + 校验提示")
        void refresh_emptyToken_return400() throws Exception {
            String body = """
                    {
                        "refreshToken": ""
                    }""";

            mockMvc.perform(post("/api/v1/auth/refresh")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(400));

            verify(userService, never()).refreshToken(any());
        }
    }

    // ==================== 登出 ====================

    @Nested
    @DisplayName("POST /api/v1/auth/logout")
    class Logout {

        @Test
        @DisplayName("已登录用户登出 → 200，调用 logout")
        void logout_authenticated_return200() throws Exception {
            setMockUserId(1L);

            mockMvc.perform(post("/api/v1/auth/logout")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(userService).logout(1L);
        }

        @Test
        @DisplayName("未登录用户登出 → 200，不调用 logout")
        void logout_unauthenticated_return200() throws Exception {
            mockMvc.perform(post("/api/v1/auth/logout")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            verify(userService, never()).logout(any());
        }
    }

    // ==================== helper ====================

    private void setMockUserId(Long userId) {
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(userId);
        SecurityContext ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(auth);
        SecurityContextHolder.setContext(ctx);
    }
}

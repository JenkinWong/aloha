package com.aloha.controller;

import com.aloha.common.Result;
import com.aloha.model.dto.ChangePasswordRequest;
import com.aloha.security.SecurityUtils;
import com.aloha.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(SecurityUtils.getCurrentUserId(), request);
        return Result.success();
    }

    @DeleteMapping
    public Result<Void> deleteAccount() {
        userService.deleteAccount(SecurityUtils.getCurrentUserId());
        return Result.success();
    }
}

package com.sto.module.auth.controller;

import com.sto.common.api.Result;
import com.sto.module.auth.dto.LoginRequest;
import com.sto.module.auth.dto.LoginResponse;
import com.sto.module.auth.dto.RegisterRequest;
import com.sto.module.auth.dto.ResetPasswordRequest;
import com.sto.module.auth.dto.SmsCodeRequest;
import com.sto.module.auth.dto.SmsCodeResponse;
import com.sto.module.auth.dto.UpdateProfileRequest;
import com.sto.module.auth.dto.UserInfo;
import com.sto.module.auth.service.AuthService;
import com.sto.security.LoginUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    @PostMapping("/sms-code")
    public Result<SmsCodeResponse> smsCode(@Valid @RequestBody SmsCodeRequest request) {
        return Result.ok(authService.sendSmsCode(request));
    }

    @PostMapping("/register")
    public Result<LoginResponse> register(@Valid @RequestBody RegisterRequest request) {
        return Result.ok(authService.register(request));
    }

    @PostMapping("/reset-password")
    public Result<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return Result.ok();
    }

    @GetMapping("/me")
    public Result<UserInfo> me(@AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok(authService.me(loginUser.getUserId()));
    }

    @PutMapping("/profile")
    public Result<UserInfo> updateProfile(@AuthenticationPrincipal LoginUser loginUser,
                                          @Valid @RequestBody UpdateProfileRequest request) {
        return Result.ok(authService.updateProfile(loginUser.getUserId(), request));
    }
}

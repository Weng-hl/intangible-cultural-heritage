package com.chenxianyu.controller;

import com.chenxianyu.common.result.Result;
import com.chenxianyu.dto.request.ForgotPasswordRequest;
import com.chenxianyu.dto.request.LoginRequest;
import com.chenxianyu.dto.request.RegisterRequest;
import com.chenxianyu.dto.request.WechatLoginRequest;
import com.chenxianyu.dto.response.LoginResponse;
import com.chenxianyu.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/**
 * 认证控制器
 */
@RestController
@RequestMapping("/auth")
public class AuthController {
    
    private final AuthService authService;
    
    public AuthController(AuthService authService) {
        this.authService = authService;
    }
    
    /**
     * 用户注册
     */
    @PostMapping("/register")
    public Result<LoginResponse> register(@Valid @RequestBody RegisterRequest request) {
        LoginResponse response = authService.register(request);
        return Result.success(response);
    }
    
    /**
     * 用户登录
     */
    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        return Result.success(response);
    }
    
    /**
     * 微信登录
     */
    @PostMapping("/wechat/login")
    public Result<LoginResponse> wechatLogin(@Valid @RequestBody WechatLoginRequest request) {
        LoginResponse response = authService.wechatLogin(request);
        return Result.success(response);
    }
    
    /**
     * 退出登录
     */
    @PostMapping("/logout")
    public Result<?> logout() {
        authService.logout();
        return Result.success();
    }
    
    /**
     * 忘记密码（发送验证码）
     */
    @PostMapping("/forgot-password")
    public Result<?> sendVerifyCode(@RequestParam String phone) {
        authService.sendVerifyCode(phone);
        return Result.success("验证码已发送");
    }
    
    /**
     * 重置密码
     */
    @PostMapping("/reset-password")
    public Result<?> resetPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.resetPassword(request.getPhone(), request.getVerifyCode(), request.getNewPassword());
        return Result.success("密码重置成功");
    }
}


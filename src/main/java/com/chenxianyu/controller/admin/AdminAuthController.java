package com.chenxianyu.controller.admin;

import com.chenxianyu.common.result.Result;
import com.chenxianyu.dto.request.LoginRequest;
import com.chenxianyu.dto.request.RegisterRequest;
import com.chenxianyu.dto.response.LoginResponse;
import com.chenxianyu.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/**
 * 管理员认证控制器
 */
@RestController
@RequestMapping("/api/admin/auth")
public class AdminAuthController {
    
    private final AuthService authService;
    
    public AdminAuthController(AuthService authService) {
        this.authService = authService;
    }
    
    /**
     * 管理员登录
     */
    @PostMapping("/login")
    public Result<LoginResponse> adminLogin(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authService.adminLogin(request);
        return Result.success(response);
    }
    
    /**
     * 管理员注册
     */
    @PostMapping("/register")
    public Result<LoginResponse> adminRegister(@Valid @RequestBody RegisterRequest request) {
        LoginResponse response = authService.adminRegister(request);
        return Result.success(response);
    }
}


package com.chenxianyu.service;

import com.chenxianyu.dto.request.LoginRequest;
import com.chenxianyu.dto.request.RegisterRequest;
import com.chenxianyu.dto.request.WechatLoginRequest;
import com.chenxianyu.dto.response.LoginResponse;

/**
 * 认证服务接口
 */
public interface AuthService {
    /**
     * 用户注册
     */
    LoginResponse register(RegisterRequest request);
    
    /**
     * 用户登录
     */
    LoginResponse login(LoginRequest request);
    
    /**
     * 微信登录
     */
    LoginResponse wechatLogin(WechatLoginRequest request);
    
    /**
     * 退出登录
     */
    void logout();
    
    /**
     * 忘记密码（发送验证码）
     */
    void sendVerifyCode(String phone);
    
    /**
     * 重置密码
     */
    void resetPassword(String phone, String verifyCode, String newPassword);
    
    /**
     * 管理员登录
     */
    LoginResponse adminLogin(LoginRequest request);
    
    /**
     * 管理员注册
     */
    LoginResponse adminRegister(RegisterRequest request);
}


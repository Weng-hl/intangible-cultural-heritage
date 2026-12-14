package com.chenxianyu.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.chenxianyu.common.exception.BusinessException;
import com.chenxianyu.common.result.ResultCode;
import com.chenxianyu.common.utils.PasswordUtil;
import com.chenxianyu.dto.request.LoginRequest;
import com.chenxianyu.dto.request.RegisterRequest;
import com.chenxianyu.dto.request.WechatLoginRequest;
import com.chenxianyu.dto.response.LoginResponse;
import com.chenxianyu.dto.response.UserInfoResponse;
import com.chenxianyu.entity.User;
import com.chenxianyu.mapper.UserMapper;
import com.chenxianyu.service.AuthService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 认证服务实现
 */
@Slf4j
@Service
public class AuthServiceImpl implements AuthService {
    
    private final UserMapper userMapper;
    
    @Value("${wechat.miniapp.app-id}")
    private String appId;
    
    @Value("${wechat.miniapp.app-secret}")
    private String appSecret;
    
    @Value("${wechat.miniapp.api-url}")
    private String apiUrl;
    
    public AuthServiceImpl(UserMapper userMapper) {
        this.userMapper = userMapper;
    }
    
    @Override
    @Transactional
    public LoginResponse register(RegisterRequest request) {
        // 检查手机号是否已注册
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getPhone, request.getPhone());
        if (userMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(ResultCode.PHONE_ALREADY_EXISTS);
        }
        
        // 检查用户名是否已存在
        if (request.getUsername() != null && !request.getUsername().isEmpty()) {
            wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(User::getUsername, request.getUsername());
            if (userMapper.selectCount(wrapper) > 0) {
                throw new BusinessException(ResultCode.USERNAME_ALREADY_EXISTS);
            }
        }
        
        // 创建用户
        User user = new User();
        user.setPhone(request.getPhone());
        user.setPassword(PasswordUtil.encode(request.getPassword()));
        user.setUsername(request.getUsername());
        user.setRole("user");
        user.setLevel(1);
        user.setFansCount(0);
        user.setFollowCount(0);
        user.setContinuousSignDays(0);
        user.setStatus(1);
        user.setLoginType(1);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        
        userMapper.insert(user);
        
        // 登录
        StpUtil.login(user.getId());
        String token = StpUtil.getTokenValue();
        
        // 构建响应
        LoginResponse response = new LoginResponse();
        response.setToken(token);
        UserInfoResponse userInfo = new UserInfoResponse();
        BeanUtils.copyProperties(user, userInfo);
        response.setUserInfo(userInfo);
        
        return response;
    }
    
    @Override
    public LoginResponse login(LoginRequest request) {
        // 查找用户
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getPhone, request.getPhone());
        User user = userMapper.selectOne(wrapper);
        
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        
        // 验证密码
        if (!PasswordUtil.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.PASSWORD_ERROR);
        }
        
        // 检查用户状态
        if (user.getStatus() == 0) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "用户已被禁用");
        }
        
        // 登录
        StpUtil.login(user.getId());
        String token = StpUtil.getTokenValue();
        
        // 构建响应
        LoginResponse response = new LoginResponse();
        response.setToken(token);
        UserInfoResponse userInfo = new UserInfoResponse();
        BeanUtils.copyProperties(user, userInfo);
        response.setUserInfo(userInfo);
        
        return response;
    }
    
    @Override
    @Transactional
    public LoginResponse wechatLogin(WechatLoginRequest request) {
        // 调用微信API获取openid和session_key
        String openid = getWechatOpenid(request.getCode());
        if (openid == null) {
            throw new BusinessException(ResultCode.WECHAT_LOGIN_FAILED);
        }
        
        // 查找用户
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getWechatOpenid, openid);
        User user = userMapper.selectOne(wrapper);
        
        // 如果用户不存在，创建新用户
        if (user == null) {
            user = new User();
            user.setWechatOpenid(openid);
            user.setRole("user");
            user.setLevel(1);
            user.setFansCount(0);
            user.setFollowCount(0);
            user.setContinuousSignDays(0);
            user.setStatus(1);
            user.setLoginType(2);
            user.setCreatedAt(LocalDateTime.now());
            user.setUpdatedAt(LocalDateTime.now());
            userMapper.insert(user);
        }
        
        // 检查用户状态
        if (user.getStatus() == 0) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "用户已被禁用");
        }
        
        // 登录
        StpUtil.login(user.getId());
        String token = StpUtil.getTokenValue();
        
        // 构建响应
        LoginResponse response = new LoginResponse();
        response.setToken(token);
        UserInfoResponse userInfo = new UserInfoResponse();
        BeanUtils.copyProperties(user, userInfo);
        response.setUserInfo(userInfo);
        
        return response;
    }
    
    @Override
    public void logout() {
        StpUtil.logout();
    }
    
    @Override
    public LoginResponse adminLogin(LoginRequest request) {
        // 查找用户
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getPhone, request.getPhone());
        User user = userMapper.selectOne(wrapper);
        
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        
        // 验证密码
        if (!PasswordUtil.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.PASSWORD_ERROR);
        }
        
        // 检查是否为管理员
        if (!"admin".equals(user.getRole())) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "无权限访问");
        }
        
        // 检查用户状态
        if (user.getStatus() == 0) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "用户已被禁用");
        }
        
        // 登录
        StpUtil.login(user.getId());
        String token = StpUtil.getTokenValue();
        
        // 构建响应
        LoginResponse response = new LoginResponse();
        response.setToken(token);
        UserInfoResponse userInfo = new UserInfoResponse();
        BeanUtils.copyProperties(user, userInfo);
        response.setUserInfo(userInfo);
        
        return response;
    }
    
    @Override
    @Transactional
    public LoginResponse adminRegister(RegisterRequest request) {
        // 检查手机号是否已注册
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getPhone, request.getPhone());
        if (userMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(ResultCode.PHONE_ALREADY_EXISTS);
        }
        
        // 检查用户名是否已存在
        if (request.getUsername() != null && !request.getUsername().isEmpty()) {
            wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(User::getUsername, request.getUsername());
            if (userMapper.selectCount(wrapper) > 0) {
                throw new BusinessException(ResultCode.USERNAME_ALREADY_EXISTS);
            }
        }
        
        // 创建管理员用户
        User user = new User();
        user.setPhone(request.getPhone());
        user.setPassword(PasswordUtil.encode(request.getPassword()));
        user.setUsername(request.getUsername());
        user.setRole("admin"); // 设置为管理员角色
        user.setLevel(1);
        user.setFansCount(0);
        user.setFollowCount(0);
        user.setContinuousSignDays(0);
        user.setStatus(1);
        user.setLoginType(1);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        
        userMapper.insert(user);
        
        // 登录
        StpUtil.login(user.getId());
        String token = StpUtil.getTokenValue();
        
        // 构建响应
        LoginResponse response = new LoginResponse();
        response.setToken(token);
        UserInfoResponse userInfo = new UserInfoResponse();
        BeanUtils.copyProperties(user, userInfo);
        response.setUserInfo(userInfo);
        
        return response;
    }
    
    @Override
    public void sendVerifyCode(String phone) {
        // TODO: 实现发送验证码逻辑（可以使用短信服务或Redis存储验证码）
        log.info("发送验证码到手机号: {}", phone);
    }
    
    @Override
    @Transactional
    public void resetPassword(String phone, String verifyCode, String newPassword) {
        // TODO: 验证验证码
        
        // 查找用户
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getPhone, phone);
        User user = userMapper.selectOne(wrapper);
        
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        
        // 更新密码
        user.setPassword(PasswordUtil.encode(newPassword));
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
    }
    
    /**
     * 获取微信openid
     */
    private String getWechatOpenid(String code) {
        try {
            // 调用微信API
            String url = apiUrl + "/sns/jscode2session?appid=" + appId + "&secret=" + appSecret + "&js_code=" + code + "&grant_type=authorization_code";
            
            // 使用Hutool发送HTTP请求
            cn.hutool.http.HttpResponse response = cn.hutool.http.HttpUtil.createGet(url).execute();
            String body = response.body();
            
            // 解析JSON响应
            com.alibaba.fastjson2.JSONObject json = com.alibaba.fastjson2.JSON.parseObject(body);
            if (json.containsKey("errcode")) {
                log.error("微信登录失败: {}", json.getString("errmsg"));
                return null;
            }
            
            return json.getString("openid");
        } catch (Exception e) {
            log.error("获取微信openid失败", e);
            return null;
        }
    }
}


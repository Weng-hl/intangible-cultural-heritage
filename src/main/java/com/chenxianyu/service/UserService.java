package com.chenxianyu.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenxianyu.dto.request.UserUpdateRequest;
import com.chenxianyu.dto.response.UserInfoResponse;

/**
 * 用户服务接口
 */
public interface UserService {
    /**
     * 获取当前用户信息
     */
    UserInfoResponse getCurrentUserInfo();
    
    /**
     * 更新用户信息
     */
    UserInfoResponse updateUserInfo(UserUpdateRequest request);
    
    /**
     * 上传头像
     */
    UserInfoResponse uploadAvatar(String avatarUrl);
    
    /**
     * 获取其他用户信息
     */
    UserInfoResponse getUserInfo(Long userId);
    
    /**
     * 关注用户
     */
    void followUser(Long userId);
    
    /**
     * 取消关注
     */
    void unfollowUser(Long userId);
    
    /**
     * 我的关注列表
     */
    IPage<UserInfoResponse> getFollows(Page<UserInfoResponse> page);
    
    /**
     * 我的粉丝列表
     */
    IPage<UserInfoResponse> getFans(Page<UserInfoResponse> page);
    
    /**
     * 每日签到
     */
    UserInfoResponse sign();
}


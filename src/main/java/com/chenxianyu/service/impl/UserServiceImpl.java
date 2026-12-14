package com.chenxianyu.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenxianyu.common.exception.BusinessException;
import com.chenxianyu.common.result.ResultCode;
import com.chenxianyu.dto.request.UserUpdateRequest;
import com.chenxianyu.dto.response.UserInfoResponse;
import com.chenxianyu.entity.User;
import com.chenxianyu.entity.UserFollow;
import com.chenxianyu.mapper.UserFollowMapper;
import com.chenxianyu.mapper.UserMapper;
import com.chenxianyu.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 用户服务实现
 */
@Slf4j
@Service
public class UserServiceImpl implements UserService {
    
    private final UserMapper userMapper;
    private final UserFollowMapper userFollowMapper;
    
    public UserServiceImpl(UserMapper userMapper, UserFollowMapper userFollowMapper) {
        this.userMapper = userMapper;
        this.userFollowMapper = userFollowMapper;
    }
    
    @Override
    public UserInfoResponse getCurrentUserInfo() {
        Long userId = StpUtil.getLoginIdAsLong(); //获取当前用户的id
        User user = userMapper.selectById(userId); //根据id查询数据库
        //判断id是否有效
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        //响应类
        UserInfoResponse response = new UserInfoResponse();
        //复制
        BeanUtils.copyProperties(user, response);
        return response;
    }
    
    @Override
    @Transactional
    public UserInfoResponse updateUserInfo(UserUpdateRequest request) {
        Long userId = StpUtil.getLoginIdAsLong();
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        
        // 如果更新用户名，检查是否已存在
        if (request.getUsername() != null && !request.getUsername().equals(user.getUsername())) {
            LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(User::getUsername, request.getUsername());
            wrapper.ne(User::getId, userId);
            if (userMapper.selectCount(wrapper) > 0) {
                throw new BusinessException(ResultCode.USERNAME_ALREADY_EXISTS);
            }
            user.setUsername(request.getUsername());
        }
        
        if (request.getGender() != null) {
            user.setGender(request.getGender());
        }
        if (request.getRegion() != null) {
            user.setRegion(request.getRegion());
        }
        if (request.getSignature() != null) {
            user.setSignature(request.getSignature());
        }
        if (request.getPhone()!= null){
            user.setPhone(request.getPhone());
        }
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        
        UserInfoResponse response = new UserInfoResponse();
        BeanUtils.copyProperties(user, response);
        return response;
    }
    
    @Override
    @Transactional
    public UserInfoResponse uploadAvatar(String avatarUrl) {
        Long userId = StpUtil.getLoginIdAsLong();
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        
        user.setAvatar(avatarUrl);
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        
        UserInfoResponse response = new UserInfoResponse();
        BeanUtils.copyProperties(user, response);
        return response;
    }
    
    @Override
    public UserInfoResponse getUserInfo(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        
        UserInfoResponse response = new UserInfoResponse();
        BeanUtils.copyProperties(user, response);
        
        // 检查是否已关注
        Long currentUserId = StpUtil.getLoginIdAsLong();
        if (!currentUserId.equals(userId)) {
            LambdaQueryWrapper<UserFollow> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(UserFollow::getUserId, currentUserId);
            wrapper.eq(UserFollow::getFollowUserId, userId);
            response.setIsFollowed(userFollowMapper.selectCount(wrapper) > 0);
        }
        
        return response;
    }
    
    @Override
    @Transactional
    public void followUser(Long followUserId) {
        Long userId = StpUtil.getLoginIdAsLong();
        
        if (userId.equals(followUserId)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "不能关注自己");
        }
        
        // 检查用户是否存在
        User followUser = userMapper.selectById(followUserId);
        if (followUser == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        
        // 检查是否已关注
        LambdaQueryWrapper<UserFollow> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserFollow::getUserId, userId);
        wrapper.eq(UserFollow::getFollowUserId, followUserId);
        if (userFollowMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(ResultCode.CONFLICT.getCode(), "已关注该用户");
        }
        
        // 添加关注
        UserFollow userFollow = new UserFollow();
        userFollow.setUserId(userId);
        userFollow.setFollowUserId(followUserId);
        userFollow.setCreatedAt(LocalDateTime.now());
        userFollowMapper.insert(userFollow);
        
        // 更新关注数和粉丝数
        User user = userMapper.selectById(userId);
        user.setFollowCount(user.getFollowCount() + 1);
        userMapper.updateById(user);
        
        followUser.setFansCount(followUser.getFansCount() + 1);
        userMapper.updateById(followUser);
    }
    
    @Override
    @Transactional
    public void unfollowUser(Long followUserId) {
        Long userId = StpUtil.getLoginIdAsLong();
        
        // 查找关注记录
        LambdaQueryWrapper<UserFollow> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserFollow::getUserId, userId);
        wrapper.eq(UserFollow::getFollowUserId, followUserId);
        UserFollow userFollow = userFollowMapper.selectOne(wrapper);
        
        if (userFollow == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "未关注该用户");
        }
        
        // 删除关注
        userFollowMapper.deleteById(userFollow.getId());
        
        // 更新关注数和粉丝数
        User user = userMapper.selectById(userId);
        user.setFollowCount(user.getFollowCount() - 1);
        userMapper.updateById(user);
        
        User followUser = userMapper.selectById(followUserId);
        followUser.setFansCount(followUser.getFansCount() - 1);
        userMapper.updateById(followUser);
    }
    
    @Override
    public IPage<UserInfoResponse> getFollows(Page<UserInfoResponse> page) {
        Long userId = StpUtil.getLoginIdAsLong();
        
        // 查询关注列表
        LambdaQueryWrapper<UserFollow> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserFollow::getUserId, userId);
        wrapper.orderByDesc(UserFollow::getCreatedAt);
        
        Page<UserFollow> followPage = new Page<>(page.getCurrent(), page.getSize());
        IPage<UserFollow> followIPage = userFollowMapper.selectPage(followPage, wrapper);
        
        // 转换为响应DTO
        List<UserInfoResponse> list = followIPage.getRecords().stream().map(follow -> {
            User user = userMapper.selectById(follow.getFollowUserId());
            UserInfoResponse response = new UserInfoResponse();
            BeanUtils.copyProperties(user, response);
            response.setIsFollowed(true);
            return response;
        }).collect(Collectors.toList());
        
        Page<UserInfoResponse> resultPage = new Page<>(followIPage.getCurrent(), followIPage.getSize(), followIPage.getTotal());
        resultPage.setRecords(list);
        return resultPage;
    }
    
    @Override
    public IPage<UserInfoResponse> getFans(Page<UserInfoResponse> page) {
        Long userId = StpUtil.getLoginIdAsLong();
        
        // 查询粉丝列表
        LambdaQueryWrapper<UserFollow> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserFollow::getFollowUserId, userId);
        wrapper.orderByDesc(UserFollow::getCreatedAt);
        
        Page<UserFollow> followPage = new Page<>(page.getCurrent(), page.getSize());
        IPage<UserFollow> followIPage = userFollowMapper.selectPage(followPage, wrapper);
        
        // 转换为响应DTO
        List<UserInfoResponse> list = followIPage.getRecords().stream().map(follow -> {
            User user = userMapper.selectById(follow.getUserId());
            UserInfoResponse response = new UserInfoResponse();
            BeanUtils.copyProperties(user, response);
            
            // 检查是否已关注该粉丝
            LambdaQueryWrapper<UserFollow> checkWrapper = new LambdaQueryWrapper<>();
            checkWrapper.eq(UserFollow::getUserId, userId);
            checkWrapper.eq(UserFollow::getFollowUserId, follow.getUserId());
            response.setIsFollowed(userFollowMapper.selectCount(checkWrapper) > 0);
            
            return response;
        }).collect(Collectors.toList());
        
        Page<UserInfoResponse> resultPage = new Page<>(followIPage.getCurrent(), followIPage.getSize(), followIPage.getTotal());
        resultPage.setRecords(list);
        return resultPage;
    }
    
    @Override
    @Transactional
    public UserInfoResponse sign() {
        Long userId = StpUtil.getLoginIdAsLong();
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime lastSignTime = user.getLastSignTime();
        
        // 判断是否连续签到
        if (lastSignTime != null) {
            LocalDateTime yesterday = now.minusDays(1);
            // 如果最后签到时间是昨天，连续签到天数+1
            if (lastSignTime.toLocalDate().equals(yesterday.toLocalDate())) {
                user.setContinuousSignDays(user.getContinuousSignDays() + 1);
            } else if (!lastSignTime.toLocalDate().equals(now.toLocalDate())) {
                // 如果不是今天，重置连续签到天数
                user.setContinuousSignDays(1);
            }
        } else {
            // 首次签到
            user.setContinuousSignDays(1);
        }
        
        user.setLastSignTime(now);
        user.setUpdatedAt(now);
        userMapper.updateById(user);
        
        UserInfoResponse response = new UserInfoResponse();
        BeanUtils.copyProperties(user, response);
        return response;
    }
}


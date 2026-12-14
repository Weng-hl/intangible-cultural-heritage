package com.chenxianyu.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenxianyu.common.result.Result;
import com.chenxianyu.dto.request.UserUpdateRequest;
import com.chenxianyu.dto.response.PostListResponse;
import com.chenxianyu.dto.response.UserInfoResponse;
import com.chenxianyu.dto.response.UserProfileResponse;
import com.chenxianyu.service.CommunityService;
import com.chenxianyu.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/**
 * 用户控制器
 */
@RestController
@RequestMapping("/user")
public class UserController {
    
    private final UserService userService;
    private final CommunityService communityService;

    public UserController(UserService userService, CommunityService communityService) {
        this.userService = userService;
        this.communityService = communityService;
    }
    
    /**
     * 获取当前用户信息
     */
    @GetMapping("/info")
    public Result<UserInfoResponse> getCurrentUserInfo() {
        UserInfoResponse response = userService.getCurrentUserInfo();
        return Result.success(response);
    }
    
    /**
     * 更新用户信息
     */
    @PutMapping("/info")
    public Result<UserInfoResponse> updateUserInfo(@Valid @RequestBody UserUpdateRequest request) {
        UserInfoResponse response = userService.updateUserInfo(request);
        return Result.success(response);
    }
    
    /**
     * 上传头像
     */
    @PostMapping("/avatar")
    public Result<UserInfoResponse> uploadAvatar(@RequestParam String avatarUrl) {
        UserInfoResponse response = userService.uploadAvatar(avatarUrl);
        return Result.success(response);
    }
    
    /**
     * 获取其他用户信息
     */
    @GetMapping("/{userId}")
    public Result<UserInfoResponse> getUserInfo(@PathVariable Long userId) {
        UserInfoResponse response = userService.getUserInfo(userId);
        return Result.success(response);
    }
    
    /**
     * 获取用户主页信息（基础信息 + 帖子列表和统计）
     */
    @GetMapping("/profile/{userId}")
    public Result<UserProfileResponse> getUserProfile(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size) {
        // 基本信息
        UserInfoResponse userInfo = userService.getUserInfo(userId);

        // 获取该用户的帖子（当前页）用于展示，并复用 CommunityService 的 filter
        Page<PostListResponse> page = new Page<>(current, size);
        IPage<PostListResponse> postsPage = communityService.getPosts(page, null, userId, null, null, null);

        // 为了得到准确的统计（帖子总数 / 总点赞 / 总收藏），我们再请求一次聚合页（限制为最近若干条以避免 OOM）
        Page<PostListResponse> aggPage = new Page<>(1, 1000L);
        IPage<PostListResponse> aggPosts = communityService.getPosts(aggPage, null, userId, null, null, null);

        long postsCount = aggPosts.getTotal();
        long totalLikes = aggPosts.getRecords().stream().mapToLong(p -> p.getLikesCount() == null ? 0 : p.getLikesCount()).sum();
        long totalFavorites = aggPosts.getRecords().stream().mapToLong(p -> p.getFavoritesCount() == null ? 0 : p.getFavoritesCount()).sum();

        UserProfileResponse profile = new UserProfileResponse();
        profile.setUserInfo(userInfo);
        profile.setPostsCount(postsCount);
        profile.setTotalLikes(totalLikes);
        profile.setTotalFavorites(totalFavorites);
        profile.setPosts(postsPage.getRecords());

        return Result.success(profile);
    }
    
    /**
     * 关注用户
     */
    @PostMapping("/follow/{userId}")
    public Result<?> followUser(@PathVariable Long userId) {
        userService.followUser(userId);
        return Result.success("关注成功");
    }
    
    /**
     * 取消关注
     */
    @DeleteMapping("/follow/{userId}")
    public Result<?> unfollowUser(@PathVariable Long userId) {
        userService.unfollowUser(userId);
        return Result.success("取消关注成功");
    }
    
    /**
     * 我的关注列表
     */
    @GetMapping("/follows")
    public Result<IPage<UserInfoResponse>> getFollows(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size) {
        Page<UserInfoResponse> page = new Page<>(current, size);
        IPage<UserInfoResponse> result = userService.getFollows(page);
        return Result.success(result);
    }
    
    /**
     * 我的粉丝列表
     */
    @GetMapping("/fans")
    public Result<IPage<UserInfoResponse>> getFans(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size) {
        Page<UserInfoResponse> page = new Page<>(current, size);
        IPage<UserInfoResponse> result = userService.getFans(page);
        return Result.success(result);
    }
    
    /**
     * 每日签到
     */
    @PostMapping("/sign")
    public Result<UserInfoResponse> sign() {
        UserInfoResponse response = userService.sign();
        return Result.success(response);
    }
}


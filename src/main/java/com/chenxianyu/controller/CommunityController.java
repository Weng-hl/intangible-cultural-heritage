package com.chenxianyu.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenxianyu.common.result.Result;
import com.chenxianyu.dto.request.CommentCreateRequest;
import com.chenxianyu.dto.request.PostCreateRequest;
import com.chenxianyu.dto.request.PostUpdateRequest;
import com.chenxianyu.dto.response.CommentResponse;
import com.chenxianyu.dto.response.PostDetailResponse;
import com.chenxianyu.dto.response.PostListResponse;
import com.chenxianyu.service.CommunityService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/**
 * 社区控制器
 */
@RestController
@RequestMapping("/community")
public class CommunityController {
    
    private final CommunityService communityService;
    
    public CommunityController(CommunityService communityService) {
        this.communityService = communityService;
    }
    
    /**
     * 获取推荐帖子列表（基于内容推荐算法）
     */
    @GetMapping("/posts/recommended")
    public Result<IPage<PostListResponse>> getRecommendedPosts(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size) {
        Page<PostListResponse> page = new Page<>(current, size);
        IPage<PostListResponse> result = communityService.getRecommendedPosts(page);
        return Result.success(result);
    }

    /**
     * 获取帖子列表
     */
    @GetMapping("/posts")
    public Result<IPage<PostListResponse>> getPosts(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) Integer type,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) Integer status) {
        Page<PostListResponse> page = new Page<>(current, size);
        IPage<PostListResponse> result = communityService.getPosts(page, type, userId, keyword, sort, status);
        return Result.success(result);
    }
    
    /**
     * 获取帖子详情
     */
    @GetMapping("/posts/{id}")
    public Result<PostDetailResponse> getPostDetail(@PathVariable Long id) {
        PostDetailResponse response = communityService.getPostDetail(id);
        return Result.success(response);
    }
    
    /**
     * 发布帖子
     */
    @PostMapping("/posts")
    public Result<PostDetailResponse> createPost(@Valid @RequestBody PostCreateRequest request) {
        PostDetailResponse response = communityService.createPost(request);
        return Result.success(response);
    }
    
    /**
     * 更新帖子
     */
    @PutMapping("/posts/{id}")
    public Result<PostDetailResponse> updatePost(@PathVariable Long id, @Valid @RequestBody PostUpdateRequest request) {
        PostDetailResponse response = communityService.updatePost(id, request);
        return Result.success(response);
    }
    
    /**
     * 删除帖子
     */
    @DeleteMapping("/posts/{id}")
    public Result<?> deletePost(@PathVariable Long id) {
        communityService.deletePost(id);
        return Result.success("删除成功");
    }
    
    /**
     * 点赞帖子
     */
    @PostMapping("/posts/{id}/like")
    public Result<?> likePost(@PathVariable Long id) {
        communityService.likePost(id);
        return Result.success("点赞成功");
    }
    
    /**
     * 取消点赞
     */
    @DeleteMapping("/posts/{id}/like")
    public Result<?> unlikePost(@PathVariable Long id) {
        communityService.unlikePost(id);
        return Result.success("取消点赞成功");
    }
    
    /**
     * 收藏帖子
     */
    @PostMapping("/posts/{id}/favorite")
    public Result<?> favoritePost(@PathVariable Long id) {
        communityService.favoritePost(id);
        return Result.success("收藏成功");
    }
    
    /**
     * 取消收藏
     */
    @DeleteMapping("/posts/{id}/favorite")
    public Result<?> unfavoritePost(@PathVariable Long id) {
        communityService.unfavoritePost(id);
        return Result.success("取消收藏成功");
    }
    
    /**
     * 获取评论列表
     */
    @GetMapping("/posts/{id}/comments")
    public Result<IPage<CommentResponse>> getComments(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size) {
        Page<CommentResponse> page = new Page<>(current, size);
        IPage<CommentResponse> result = communityService.getComments(page, id);
        return Result.success(result);
    }
    
    /**
     * 发表评论
     */
    @PostMapping("/posts/{id}/comments")
    public Result<CommentResponse> createComment(@PathVariable Long id, @Valid @RequestBody CommentCreateRequest request) {
        CommentResponse response = communityService.createComment(id, request);
        return Result.success(response);
    }
    
    /**
     * 删除评论
     */
    @DeleteMapping("/comments/{id}")
    public Result<?> deleteComment(@PathVariable Long id) {
        communityService.deleteComment(id);
        return Result.success("删除成功");
    }
    
    /**
     * 点赞评论
     */
    @PostMapping("/comments/{id}/like")
    public Result<?> likeComment(@PathVariable Long id) {
        communityService.likeComment(id);
        return Result.success("点赞成功");
    }
}


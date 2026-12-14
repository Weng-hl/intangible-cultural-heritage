package com.chenxianyu.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenxianyu.dto.request.CommentCreateRequest;
import com.chenxianyu.dto.request.PostCreateRequest;
import com.chenxianyu.dto.request.PostUpdateRequest;
import com.chenxianyu.dto.response.CommentResponse;
import com.chenxianyu.dto.response.PostDetailResponse;
import com.chenxianyu.dto.response.PostListResponse;

/**
 * 社区服务接口
 */
public interface CommunityService {
    /**
     * 获取帖子列表
     */
    IPage<PostListResponse> getPosts(Page<PostListResponse> page, Integer type, Long userId, String keyword, String sort, Integer status);

    /**
     * 获取推荐帖子列表（基于内容推荐算法）
     */
    IPage<PostListResponse> getRecommendedPosts(Page<PostListResponse> page);
    
    /**
     * 获取帖子详情
     */
    PostDetailResponse getPostDetail(Long postId);
    
    /**
     * 发布帖子
     */
    PostDetailResponse createPost(PostCreateRequest request);
    
    /**
     * 更新帖子
     */
    PostDetailResponse updatePost(Long postId, PostUpdateRequest request);
    
    /**
     * 删除帖子
     */
    void deletePost(Long postId);
    
    /**
     * 点赞帖子
     */
    void likePost(Long postId);
    
    /**
     * 取消点赞
     */
    void unlikePost(Long postId);
    
    /**
     * 收藏帖子
     */
    void favoritePost(Long postId);
    
    /**
     * 取消收藏
     */
    void unfavoritePost(Long postId);
    
    /**
     * 获取评论列表
     */
    IPage<CommentResponse> getComments(Page<CommentResponse> page, Long postId);
    
    /**
     * 发表评论
     */
    CommentResponse createComment(Long postId, CommentCreateRequest request);
    
    /**
     * 删除评论
     */
    void deleteComment(Long commentId);
    
    /**
     * 点赞评论
     */
    void likeComment(Long commentId);
}


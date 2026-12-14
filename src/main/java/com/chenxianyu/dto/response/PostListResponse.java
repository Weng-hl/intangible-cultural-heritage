package com.chenxianyu.dto.response;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 帖子列表响应DTO
 */
@Data
public class PostListResponse {
    private Long id;
    private Long userId;
    private String title;
    private String content;
    private Integer type;
    private Integer privacy;
    private Integer status;
    private String location;
    private Integer likesCount;
    private Integer commentsCount;
    private Integer favoritesCount;
    private Integer viewsCount;
    private LocalDateTime createdAt;
    private LocalDateTime publishedAt;
    
    // 关联数据
    private UserInfoResponse author;
    private String coverImage; // 封面图（第一张图片或视频封面）
    private Boolean isLiked;
    private Boolean isFavorited;
}


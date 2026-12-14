package com.chenxianyu.dto.response;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 帖子详情响应DTO
 */
@Data
public class PostDetailResponse {
    private Long id;
    private Long userId;
    private String title;
    private String content;
    private Integer type; // 1-图文，2-视频，3-音频
    private Integer privacy;
    private Integer status;
    private String location;
    private Integer likesCount;
    private Integer commentsCount;
    private Integer favoritesCount;
    private Integer viewsCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime publishedAt;
    
    // 关联数据
    private UserInfoResponse author; // 发布者信息
    private List<MediaInfo> mediaList; // 媒体文件列表
    private Boolean isLiked; // 是否已点赞
    private Boolean isFavorited; // 是否已收藏
    
    @Data
    public static class MediaInfo {
        private Long id;
        private Integer mediaType; // 1-图片，2-视频，3-音频
        private String mediaUrl;
        private Integer sortOrder;
    }
}


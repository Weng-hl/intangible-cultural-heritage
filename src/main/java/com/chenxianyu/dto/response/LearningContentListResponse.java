package com.chenxianyu.dto.response;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学习内容列表响应DTO
 */
@Data
public class LearningContentListResponse {
    private Long id;
    private Long projectId;
    private String title;
    private String cover;
    private String category;
    private String location;
    private Integer status;
    private Integer viewsCount;
    private Integer favoritesCount;
    private LocalDateTime createdAt;
    
    // 关联数据
    private String projectName; // 项目名称
    private Boolean isFavorited; // 是否已收藏
}


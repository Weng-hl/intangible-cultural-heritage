package com.chenxianyu.dto.response;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 学习内容详情响应DTO
 */
@Data
public class LearningContentDetailResponse {
    private Long id;
    private Long projectId;
    private String title;
    private String cover;
    private String content;
    private String category;
    private String location;
    private Integer viewsCount;
    private Integer favoritesCount;
    private Integer sortOrder;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    // 关联数据
    private ProjectListResponse project; // 关联的非遗项目
    private List<String> images; // 图片列表
    private Boolean isFavorited; // 是否已收藏
}


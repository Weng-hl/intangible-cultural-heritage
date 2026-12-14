package com.chenxianyu.dto.response;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 项目详情响应DTO
 */
@Data
public class ProjectDetailResponse {
    private Long id;
    private String name;
    private String subtitle;
    private String cover;
    private String location;
    private String category;
    private String status;
    private String description;
    private String history;
    private String features;
    private String works;
    private String videoCover;
    private String videoUrl;
    private Integer viewsCount;
    private Integer favoritesCount;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    // 关联数据
    private List<String> tags; // 标签列表
    private List<String> gallery; // 图片库列表
    private Boolean isFavorited; // 是否已收藏
}


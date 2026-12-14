package com.chenxianyu.dto.response;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 项目列表响应DTO
 */
@Data
public class ProjectListResponse {
    private Long id;
    private String name;
    private String subtitle;
    private String cover;
    private String location;
    private String category;
    private String status;
    private Integer viewsCount;
    private Integer favoritesCount;
    private LocalDateTime createdAt;
    
    // 关联数据
    private List<String> tags; // 标签列表
    private Boolean isFavorited; // 是否已收藏
}


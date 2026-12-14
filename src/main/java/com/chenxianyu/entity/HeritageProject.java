package com.chenxianyu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 非遗项目实体
 */
@Data
@TableName("heritage_projects")
public class HeritageProject {
    @TableId(type = IdType.AUTO)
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
}


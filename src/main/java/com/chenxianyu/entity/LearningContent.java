package com.chenxianyu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学习内容实体
 */
@Data
@TableName("learning_contents")
public class LearningContent {
    @TableId(type = IdType.AUTO)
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
    private Integer status; // 0-下架，1-上架
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}


package com.chenxianyu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学习内容图片实体
 */
@Data
@TableName("learning_content_images")
public class LearningContentImage {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long contentId;
    private String imageUrl;
    private Integer sortOrder;
    private LocalDateTime createdAt;
}


package com.chenxianyu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学习内容收藏实体
 */
@Data
@TableName("learning_content_favorites")
public class LearningContentFavorite {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long contentId;
    private Long userId;
    private LocalDateTime createdAt;
}


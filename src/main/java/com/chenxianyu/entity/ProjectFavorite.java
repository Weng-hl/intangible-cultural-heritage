package com.chenxianyu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 项目收藏实体
 */
@Data
@TableName("project_favorites")
public class ProjectFavorite {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long projectId;
    private Long userId;
    private LocalDateTime createdAt;
}


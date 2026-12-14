package com.chenxianyu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 项目图片库实体
 */
@Data
@TableName("project_gallery")
public class ProjectGallery {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long projectId;
    private String imageUrl;
    private Integer sortOrder;
    private LocalDateTime createdAt;
}


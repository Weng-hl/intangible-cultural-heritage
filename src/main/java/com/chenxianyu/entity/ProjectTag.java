package com.chenxianyu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 项目标签实体
 */
@Data
@TableName("project_tags")
public class ProjectTag {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long projectId;
    private String tagName;
    private LocalDateTime createdAt;
}


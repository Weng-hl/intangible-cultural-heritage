package com.chenxianyu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 帖子评论实体
 */
@Data
@TableName("post_comments")
public class PostComment {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long postId;
    private Long userId;
    private Long parentId; // 父评论ID（用于回复）
    private String content;
    private Integer likesCount;
    private Integer status; // 0-已删除，1-正常
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}


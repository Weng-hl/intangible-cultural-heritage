package com.chenxianyu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 帖子媒体文件实体
 */
@Data
@TableName("post_media")
public class PostMedia {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long postId;
    private Integer mediaType; // 1-图片，2-视频，3-音频
    private String mediaUrl;
    private Integer sortOrder;
    private LocalDateTime createdAt;
}


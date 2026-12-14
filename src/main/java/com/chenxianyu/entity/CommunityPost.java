package com.chenxianyu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 社区帖子实体
 */
@Data
@TableName("community_posts")
public class CommunityPost {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long userId;
    private String title;
    private String content;
    private Integer type; // 1-图文，2-视频，3-音频
    private Integer privacy; // 1-公开，2-仅互关可见，3-仅自己可见
    private Integer status; // 0-草稿，1-已发布，2-已删除
    private String location;
    private Integer likesCount;
    private Integer commentsCount;
    private Integer favoritesCount;
    private Integer viewsCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime publishedAt;
}


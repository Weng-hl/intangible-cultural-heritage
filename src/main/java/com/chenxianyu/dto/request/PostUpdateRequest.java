package com.chenxianyu.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 更新帖子请求DTO
 */
@Data
public class PostUpdateRequest {
    @Size(max = 200, message = "标题长度不能超过200个字符")
    private String title;
    
    private String content;
    
    private Integer privacy; // 1-公开，2-仅互关可见，3-仅自己可见
    
    private String location;
    
    private List<String> mediaUrls; // 媒体文件URL列表

    private Integer status; // 0-草稿，1-已发布
}


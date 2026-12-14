package com.chenxianyu.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 发布帖子请求DTO
 */
@Data
public class PostCreateRequest {
    @NotBlank(message = "标题不能为空")
    @Size(max = 200, message = "标题长度不能超过200个字符")
    private String title;
    
    @NotBlank(message = "内容不能为空")
    private String content;
    
    @NotNull(message = "类型不能为空")
    private Integer type; // 1-图文，2-视频，3-音频
    
    private Integer privacy; // 1-公开，2-仅互关可见，3-仅自己可见，默认1
    
    private String location;
    
    private List<String> mediaUrls; // 媒体文件URL列表
}


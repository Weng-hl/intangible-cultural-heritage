package com.chenxianyu.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 发表评论请求DTO
 */
@Data
public class CommentCreateRequest {
    @NotBlank(message = "评论内容不能为空")
    private String content;
    
    private Long parentId; // 父评论ID（用于回复）
}


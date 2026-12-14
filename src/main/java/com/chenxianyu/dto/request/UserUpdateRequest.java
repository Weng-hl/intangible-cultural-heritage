package com.chenxianyu.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 更新用户信息请求DTO
 */
@Data
public class UserUpdateRequest {
    @Size(min = 2, max = 20, message = "用户名长度必须在2-20个字符之间")
    private String username;
    
    private Integer gender; // 0-未知，1-男，2-女

    private String phone;
    @Size(max = 100, message = "籍贯长度不能超过100个字符")
    private String region;
    
    @Size(max = 200, message = "个人签名长度不能超过200个字符")
    private String signature;
}


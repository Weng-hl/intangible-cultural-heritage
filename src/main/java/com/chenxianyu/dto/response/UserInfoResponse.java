package com.chenxianyu.dto.response;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户信息响应DTO
 */
@Data
public class UserInfoResponse {
    private Long id;
    private String username;
    private String phone;
    private String avatar;
    private Integer gender;
    private String region;
    private String signature;
    private String role;
    private Integer level;
    private Integer fansCount;
    private Integer followCount;
    private Integer continuousSignDays;
    private LocalDateTime lastSignTime;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    // 是否已关注（查看其他用户时使用）
    private Boolean isFollowed;
}


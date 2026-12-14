package com.chenxianyu.dto.response;

import lombok.Data;

import java.util.List;

/**
 * 用户主页响应 DTO，包含基础用户信息、帖子列表与统计数据
 */
@Data
public class UserProfileResponse {
    private UserInfoResponse userInfo;
    private Long postsCount;
    private Long totalLikes;
    private Long totalFavorites;
    private List<PostListResponse> posts;
}



package com.chenxianyu.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenxianyu.dto.response.LearningContentDetailResponse;
import com.chenxianyu.dto.response.LearningContentListResponse;

/**
 * 学习内容服务接口
 */
public interface LearningService {
    /**
     * 获取学习内容列表
     */
    IPage<LearningContentListResponse> getContents(Page<LearningContentListResponse> page, String category, String location,String keyword);
    
    /**
     * 获取学习内容详情
     */
    LearningContentDetailResponse getContentDetail(Long contentId);
    
    /**
     * 收藏学习内容
     */
    void favoriteContent(Long contentId);
    
    /**
     * 取消收藏
     */
    void unfavoriteContent(Long contentId);
}


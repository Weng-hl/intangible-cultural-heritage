package com.chenxianyu.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenxianyu.dto.response.ProjectDetailResponse;
import com.chenxianyu.dto.response.ProjectListResponse;

import java.util.List;

/**
 * 非遗项目服务接口
 */
public interface HeritageService {
    /**
     * 获取项目列表
     */
    IPage<ProjectListResponse> getProjects(Page<ProjectListResponse> page, String category, String location, String tag,String keyword);
    
    /**
     * 获取项目详情
     */
    ProjectDetailResponse getProjectDetail(Long projectId);
    
    /**
     * 收藏项目
     */
    void favoriteProject(Long projectId);
    
    /**
     * 取消收藏
     */
    void unfavoriteProject(Long projectId);
    
    /**
     * 获取分类列表
     */
    List<String> getCategories();
    
    /**
     * 获取标签列表
     */
    List<String> getTags();
}


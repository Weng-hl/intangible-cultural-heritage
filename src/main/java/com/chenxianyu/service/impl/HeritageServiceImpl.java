package com.chenxianyu.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenxianyu.common.exception.BusinessException;
import com.chenxianyu.common.result.ResultCode;
import com.chenxianyu.dto.response.ProjectDetailResponse;
import com.chenxianyu.dto.response.ProjectListResponse;
import com.chenxianyu.entity.HeritageProject;
import com.chenxianyu.entity.ProjectFavorite;
import com.chenxianyu.entity.ProjectGallery;
import com.chenxianyu.entity.ProjectTag;
import com.chenxianyu.mapper.*;
import com.chenxianyu.service.HeritageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 非遗项目服务实现
 */
@Slf4j
@Service
public class HeritageServiceImpl implements HeritageService {
    
    private final HeritageProjectMapper projectMapper;
    private final ProjectTagMapper tagMapper;
    private final ProjectGalleryMapper galleryMapper;
    private final ProjectFavoriteMapper favoriteMapper;
    
    public HeritageServiceImpl(
            HeritageProjectMapper projectMapper,
            ProjectTagMapper tagMapper,
            ProjectGalleryMapper galleryMapper,
            ProjectFavoriteMapper favoriteMapper) {
        this.projectMapper = projectMapper;
        this.tagMapper = tagMapper;
        this.galleryMapper = galleryMapper;
        this.favoriteMapper = favoriteMapper;
    }
    
    @Override
    public IPage<ProjectListResponse> getProjects(Page<ProjectListResponse> page, String category, String location, String tag,String keyword) {
        Long currentUserId = StpUtil.getLoginIdAsLong();
        
        LambdaQueryWrapper<HeritageProject> wrapper = new LambdaQueryWrapper<>();
        if (category != null && !category.isEmpty()) {
            wrapper.eq(HeritageProject::getCategory, category);
        }
        if (location != null && !location.isEmpty()) {
            wrapper.like(HeritageProject::getLocation, location);
        }
        if (keyword!= null && !keyword.isEmpty()){
            wrapper.like(HeritageProject::getName,keyword);
        }
        wrapper.orderByDesc(HeritageProject::getSortOrder);
        wrapper.orderByDesc(HeritageProject::getCreatedAt);
        
        Page<HeritageProject> projectPage = new Page<>(page.getCurrent(), page.getSize());
        IPage<HeritageProject> projectIPage = projectMapper.selectPage(projectPage, wrapper);
        
        // 如果指定了标签，过滤项目
        List<HeritageProject> projects = projectIPage.getRecords();
        if (tag != null && !tag.isEmpty()) {
            projects = projects.stream().filter(project -> {
                LambdaQueryWrapper<ProjectTag> tagWrapper = new LambdaQueryWrapper<>();
                tagWrapper.eq(ProjectTag::getProjectId, project.getId());
                tagWrapper.eq(ProjectTag::getTagName, tag);
                return tagMapper.selectCount(tagWrapper) > 0;
            }).collect(Collectors.toList());
        }
        
        // 转换为响应DTO
        List<ProjectListResponse> list = projects.stream()
                .map(project -> convertToProjectListResponse(project, currentUserId))
                .collect(Collectors.toList());
        
        Page<ProjectListResponse> resultPage = new Page<>(projectIPage.getCurrent(), projectIPage.getSize(), projectIPage.getTotal());
        resultPage.setRecords(list);
        return resultPage;
    }
    
    @Override
    @Transactional
    public ProjectDetailResponse getProjectDetail(Long projectId) {
        Long currentUserId = StpUtil.getLoginIdAsLong();
        
        HeritageProject project = projectMapper.selectById(projectId);
        if (project == null) {
            throw new BusinessException(ResultCode.PROJECT_NOT_FOUND);
        }
        
        // 增加浏览数
        project.setViewsCount(project.getViewsCount() + 1);
        projectMapper.updateById(project);
        
        return convertToProjectDetailResponse(project, currentUserId);
    }
    
    @Override
    @Transactional
    public void favoriteProject(Long projectId) {
        Long userId = StpUtil.getLoginIdAsLong();
        
        HeritageProject project = projectMapper.selectById(projectId);
        if (project == null) {
            throw new BusinessException(ResultCode.PROJECT_NOT_FOUND);
        }
        
        // 检查是否已收藏
        LambdaQueryWrapper<ProjectFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProjectFavorite::getProjectId, projectId);
        wrapper.eq(ProjectFavorite::getUserId, userId);
        if (favoriteMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(ResultCode.PROJECT_ALREADY_FAVORITED);
        }
        
        // 添加收藏
        ProjectFavorite favorite = new ProjectFavorite();
        favorite.setProjectId(projectId);
        favorite.setUserId(userId);
        favorite.setCreatedAt(LocalDateTime.now());
        favoriteMapper.insert(favorite);
        
        // 更新收藏数
        project.setFavoritesCount(project.getFavoritesCount() + 1);
        projectMapper.updateById(project);
    }
    
    @Override
    @Transactional
    public void unfavoriteProject(Long projectId) {
        Long userId = StpUtil.getLoginIdAsLong();
        
        LambdaQueryWrapper<ProjectFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProjectFavorite::getProjectId, projectId);
        wrapper.eq(ProjectFavorite::getUserId, userId);
        ProjectFavorite favorite = favoriteMapper.selectOne(wrapper);
        
        if (favorite == null) {
            throw new BusinessException(ResultCode.PROJECT_NOT_FAVORITED);
        }
        
        favoriteMapper.deleteById(favorite.getId());
        
        // 更新收藏数
        HeritageProject project = projectMapper.selectById(projectId);
        project.setFavoritesCount(project.getFavoritesCount() - 1);
        projectMapper.updateById(project);
    }
    
    @Override
    public List<String> getCategories() {
        LambdaQueryWrapper<HeritageProject> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(HeritageProject::getCategory);
        wrapper.isNotNull(HeritageProject::getCategory);
        wrapper.groupBy(HeritageProject::getCategory);
        List<HeritageProject> projects = projectMapper.selectList(wrapper);
        return projects.stream()
                .map(HeritageProject::getCategory)
                .distinct()
                .collect(Collectors.toList());
    }
    
    @Override
    public List<String> getTags() {
        LambdaQueryWrapper<ProjectTag> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(ProjectTag::getTagName);
        wrapper.groupBy(ProjectTag::getTagName);
        List<ProjectTag> tags = tagMapper.selectList(wrapper);
        return tags.stream()
                .map(ProjectTag::getTagName)
                .distinct()
                .collect(Collectors.toList());
    }
    
    /**
     * 转换为项目列表响应
     */
    private ProjectListResponse convertToProjectListResponse(HeritageProject project, Long currentUserId) {
        ProjectListResponse response = new ProjectListResponse();
        BeanUtils.copyProperties(project, response);
        
        // 设置标签列表
        LambdaQueryWrapper<ProjectTag> tagWrapper = new LambdaQueryWrapper<>();
        tagWrapper.eq(ProjectTag::getProjectId, project.getId());
        List<ProjectTag> tags = tagMapper.selectList(tagWrapper);
        List<String> tagList = tags.stream()
                .map(ProjectTag::getTagName)
                .collect(Collectors.toList());
        response.setTags(tagList);
        
        // 设置是否已收藏
        LambdaQueryWrapper<ProjectFavorite> favoriteWrapper = new LambdaQueryWrapper<>();
        favoriteWrapper.eq(ProjectFavorite::getProjectId, project.getId());
        favoriteWrapper.eq(ProjectFavorite::getUserId, currentUserId);
        response.setIsFavorited(favoriteMapper.selectCount(favoriteWrapper) > 0);
        
        return response;
    }
    
    /**
     * 转换为项目详情响应
     */
    private ProjectDetailResponse convertToProjectDetailResponse(HeritageProject project, Long currentUserId) {
        ProjectDetailResponse response = new ProjectDetailResponse();
        BeanUtils.copyProperties(project, response);
        
        // 设置标签列表
        LambdaQueryWrapper<ProjectTag> tagWrapper = new LambdaQueryWrapper<>();
        tagWrapper.eq(ProjectTag::getProjectId, project.getId());
        List<ProjectTag> tags = tagMapper.selectList(tagWrapper);
        List<String> tagList = tags.stream()
                .map(ProjectTag::getTagName)
                .collect(Collectors.toList());
        response.setTags(tagList);
        
        // 设置图片库列表
        LambdaQueryWrapper<ProjectGallery> galleryWrapper = new LambdaQueryWrapper<>();
        galleryWrapper.eq(ProjectGallery::getProjectId, project.getId());
        galleryWrapper.orderByAsc(ProjectGallery::getSortOrder);
        List<ProjectGallery> galleries = galleryMapper.selectList(galleryWrapper);
        List<String> galleryList = galleries.stream()
                .map(ProjectGallery::getImageUrl)
                .collect(Collectors.toList());
        response.setGallery(galleryList);
        
        // 设置是否已收藏
        LambdaQueryWrapper<ProjectFavorite> favoriteWrapper = new LambdaQueryWrapper<>();
        favoriteWrapper.eq(ProjectFavorite::getProjectId, project.getId());
        favoriteWrapper.eq(ProjectFavorite::getUserId, currentUserId);
        response.setIsFavorited(favoriteMapper.selectCount(favoriteWrapper) > 0);
        
        return response;
    }
}


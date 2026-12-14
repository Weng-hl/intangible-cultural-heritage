package com.chenxianyu.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenxianyu.common.exception.BusinessException;
import com.chenxianyu.common.result.ResultCode;
import com.chenxianyu.dto.response.LearningContentDetailResponse;
import com.chenxianyu.dto.response.LearningContentListResponse;
import com.chenxianyu.dto.response.ProjectListResponse;
import com.chenxianyu.entity.HeritageProject;
import com.chenxianyu.entity.LearningContent;
import com.chenxianyu.entity.LearningContentFavorite;
import com.chenxianyu.entity.LearningContentImage;
import com.chenxianyu.mapper.HeritageProjectMapper;
import com.chenxianyu.mapper.LearningContentFavoriteMapper;
import com.chenxianyu.mapper.LearningContentImageMapper;
import com.chenxianyu.mapper.LearningContentMapper;
import com.chenxianyu.service.LearningService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 学习内容服务实现
 */
@Slf4j
@Service
public class LearningServiceImpl implements LearningService {
    
    private final LearningContentMapper contentMapper;
    private final LearningContentImageMapper imageMapper;
    private final LearningContentFavoriteMapper favoriteMapper;
    private final HeritageProjectMapper projectMapper;
    
    public LearningServiceImpl(
            LearningContentMapper contentMapper,
            LearningContentImageMapper imageMapper,
            LearningContentFavoriteMapper favoriteMapper,
            HeritageProjectMapper projectMapper) {
        this.contentMapper = contentMapper;
        this.imageMapper = imageMapper;
        this.favoriteMapper = favoriteMapper;
        this.projectMapper = projectMapper;
    }
    
    @Override
    public IPage<LearningContentListResponse> getContents(Page<LearningContentListResponse> page, String category, String location,String keyword) {
        Long currentUserId = StpUtil.getLoginIdAsLong();
        
        LambdaQueryWrapper<LearningContent> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LearningContent::getStatus, 1); // 只查询上架的内容
        if (category != null && !category.isEmpty()) {
            wrapper.eq(LearningContent::getCategory, category);
        }
        if (location != null && !location.isEmpty()) {
            wrapper.like(LearningContent::getLocation, location);
        }
        if (keyword!= null && !keyword.isEmpty()){
            wrapper.like(LearningContent::getTitle,keyword);
        }
        wrapper.orderByDesc(LearningContent::getSortOrder);
        wrapper.orderByDesc(LearningContent::getCreatedAt);
        
        Page<LearningContent> contentPage = new Page<>(page.getCurrent(), page.getSize());
        IPage<LearningContent> contentIPage = contentMapper.selectPage(contentPage, wrapper);
        
        // 转换为响应DTO
        List<LearningContentListResponse> list = contentIPage.getRecords().stream()
                .map(content -> convertToContentListResponse(content, currentUserId))
                .collect(Collectors.toList());
        
        Page<LearningContentListResponse> resultPage = new Page<>(contentIPage.getCurrent(), contentIPage.getSize(), contentIPage.getTotal());
        resultPage.setRecords(list);
        return resultPage;
    }
    
    @Override
    public LearningContentDetailResponse getContentDetail(Long contentId) {
        Long currentUserId = StpUtil.getLoginIdAsLong();
        
        LearningContent content = contentMapper.selectById(contentId);
        if (content == null || content.getStatus() != 1) {
            throw new BusinessException(ResultCode.LEARNING_CONTENT_NOT_FOUND);
        }
        
        // 增加浏览数
        content.setViewsCount(content.getViewsCount() + 1);
        contentMapper.updateById(content);
        
        return convertToContentDetailResponse(content, currentUserId);
    }
    
    @Override
    @Transactional
    public void favoriteContent(Long contentId) {
        Long userId = StpUtil.getLoginIdAsLong();
        
        LearningContent content = contentMapper.selectById(contentId);
        if (content == null || content.getStatus() != 1) {
            throw new BusinessException(ResultCode.LEARNING_CONTENT_NOT_FOUND);
        }
        
        // 检查是否已收藏
        LambdaQueryWrapper<LearningContentFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LearningContentFavorite::getContentId, contentId);
        wrapper.eq(LearningContentFavorite::getUserId, userId);
        if (favoriteMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(ResultCode.LEARNING_CONTENT_ALREADY_FAVORITED);
        }
        
        // 添加收藏
        LearningContentFavorite favorite = new LearningContentFavorite();
        favorite.setContentId(contentId);
        favorite.setUserId(userId);
        favorite.setCreatedAt(LocalDateTime.now());
        favoriteMapper.insert(favorite);
        
        // 更新收藏数
        content.setFavoritesCount(content.getFavoritesCount() + 1);
        contentMapper.updateById(content);
    }
    
    @Override
    @Transactional
    public void unfavoriteContent(Long contentId) {
        Long userId = StpUtil.getLoginIdAsLong();
        
        LambdaQueryWrapper<LearningContentFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LearningContentFavorite::getContentId, contentId);
        wrapper.eq(LearningContentFavorite::getUserId, userId);
        LearningContentFavorite favorite = favoriteMapper.selectOne(wrapper);
        
        if (favorite == null) {
            throw new BusinessException(ResultCode.LEARNING_CONTENT_NOT_FAVORITED);
        }
        
        favoriteMapper.deleteById(favorite.getId());
        
        // 更新收藏数
        LearningContent content = contentMapper.selectById(contentId);
        content.setFavoritesCount(content.getFavoritesCount() - 1);
        contentMapper.updateById(content);
    }
    
    /**
     * 转换为学习内容列表响应
     */
    private LearningContentListResponse convertToContentListResponse(LearningContent content, Long currentUserId) {
        LearningContentListResponse response = new LearningContentListResponse();
        BeanUtils.copyProperties(content, response);
        
        // 设置项目名称
        if (content.getProjectId() != null) {
            HeritageProject project = projectMapper.selectById(content.getProjectId());
            if (project != null) {
                response.setProjectName(project.getName());
            }
        }
        
        // 设置是否已收藏
        LambdaQueryWrapper<LearningContentFavorite> favoriteWrapper = new LambdaQueryWrapper<>();
        favoriteWrapper.eq(LearningContentFavorite::getContentId, content.getId());
        favoriteWrapper.eq(LearningContentFavorite::getUserId, currentUserId);
        response.setIsFavorited(favoriteMapper.selectCount(favoriteWrapper) > 0);
        
        return response;
    }
    
    /**
     * 转换为学习内容详情响应
     */
    private LearningContentDetailResponse convertToContentDetailResponse(LearningContent content, Long currentUserId) {
        LearningContentDetailResponse response = new LearningContentDetailResponse();
        BeanUtils.copyProperties(content, response);
        
        // 设置关联的非遗项目
        if (content.getProjectId() != null) {
            HeritageProject project = projectMapper.selectById(content.getProjectId());
            if (project != null) {
                ProjectListResponse projectResponse = new ProjectListResponse();
                BeanUtils.copyProperties(project, projectResponse);
                response.setProject(projectResponse);
            }
        }
        
        // 设置图片列表
        LambdaQueryWrapper<LearningContentImage> imageWrapper = new LambdaQueryWrapper<>();
        imageWrapper.eq(LearningContentImage::getContentId, content.getId());
        imageWrapper.orderByAsc(LearningContentImage::getSortOrder);
        List<LearningContentImage> images = imageMapper.selectList(imageWrapper);
        List<String> imageList = images.stream()
                .map(LearningContentImage::getImageUrl)
                .collect(Collectors.toList());
        response.setImages(imageList);
        
        // 设置是否已收藏
        LambdaQueryWrapper<LearningContentFavorite> favoriteWrapper = new LambdaQueryWrapper<>();
        favoriteWrapper.eq(LearningContentFavorite::getContentId, content.getId());
        favoriteWrapper.eq(LearningContentFavorite::getUserId, currentUserId);
        response.setIsFavorited(favoriteMapper.selectCount(favoriteWrapper) > 0);
        
        return response;
    }
}


package com.chenxianyu.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenxianyu.common.exception.BusinessException;
import com.chenxianyu.common.result.Result;
import com.chenxianyu.common.result.ResultCode;
import com.chenxianyu.dto.response.LearningContentDetailResponse;
import com.chenxianyu.dto.response.LearningContentListResponse;
import com.chenxianyu.entity.LearningContent;
import com.chenxianyu.entity.LearningContentImage;
import com.chenxianyu.mapper.LearningContentMapper;
import com.chenxianyu.mapper.LearningContentImageMapper;
import com.chenxianyu.common.utils.FileUploadUtil;
import org.springframework.beans.BeanUtils;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 管理员学习资源管理控制器
 */
@RestController
@RequestMapping("/api/admin/learnings")
public class AdminLearningController {
    
    private final LearningContentMapper contentMapper;
    private final LearningContentImageMapper imageMapper;
    private final FileUploadUtil fileUploadUtil;
    
    public AdminLearningController(
            LearningContentMapper contentMapper,
            LearningContentImageMapper imageMapper,
            FileUploadUtil fileUploadUtil) {
        this.contentMapper = contentMapper;
        this.imageMapper = imageMapper;
        this.fileUploadUtil = fileUploadUtil;
    }
    
    /**
     * 分页查询学习资源列表
     */
    @GetMapping
    public Result<IPage<LearningContentListResponse>> getLearnings(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String location) {
        Page<LearningContent> page = new Page<>(current, size);
        LambdaQueryWrapper<LearningContent> wrapper = new LambdaQueryWrapper<>();
        
        if (title != null && !title.isEmpty()) {
            wrapper.like(LearningContent::getTitle, title);
        }
        if (category != null && !category.isEmpty()) {
            wrapper.eq(LearningContent::getCategory, category);
        }
        if (location != null && !location.isEmpty()) {
            wrapper.eq(LearningContent::getLocation, location);
        }
        
        wrapper.orderByDesc(LearningContent::getCreatedAt);
        IPage<LearningContent> contentPage = contentMapper.selectPage(page, wrapper);
        
        // 转换为响应DTO
        Page<LearningContentListResponse> resultPage = new Page<>(contentPage.getCurrent(), contentPage.getSize(), contentPage.getTotal());
        resultPage.setRecords(contentPage.getRecords().stream().map(content -> {
            LearningContentListResponse response = new LearningContentListResponse();
            BeanUtils.copyProperties(content, response);
            return response;
        }).collect(Collectors.toList()));
        
        return Result.success(resultPage);
    }
    
    /**
     * 获取学习资源详情
     */
    @GetMapping("/{id}")
    public Result<LearningContentDetailResponse> getLearningDetail(@PathVariable Long id) {
        LearningContent content = contentMapper.selectById(id);
        if (content == null) {
            throw new BusinessException(ResultCode.LEARNING_CONTENT_NOT_FOUND);
        }
        
        LearningContentDetailResponse response = new LearningContentDetailResponse();
        BeanUtils.copyProperties(content, response);
        
        // 加载图片列表
        LambdaQueryWrapper<LearningContentImage> imageWrapper = new LambdaQueryWrapper<>();
        imageWrapper.eq(LearningContentImage::getContentId, id);
        List<String> images = imageMapper.selectList(imageWrapper).stream()
                .map(LearningContentImage::getImageUrl)
                .collect(Collectors.toList());
        response.setImages(images);
        
        return Result.success(response);
    }
    
    /**
     * 创建学习资源
     */
    @PostMapping
    @Transactional
    public Result<LearningContentDetailResponse> createLearning(@RequestBody Map<String, Object> request) {
        LearningContent content = new LearningContent();
        content.setProjectId(request.get("projectId") != null ? Long.valueOf(request.get("projectId").toString()) : null);
        content.setTitle((String) request.get("title"));
        content.setCover((String) request.get("cover"));
        content.setContent((String) request.get("content"));
        content.setCategory((String) request.get("category"));
        content.setLocation((String) request.get("location"));
        content.setViewsCount(0);
        content.setFavoritesCount(0);
        content.setSortOrder(0);
        content.setStatus(1); // 上架
        content.setCreatedAt(LocalDateTime.now());
        content.setUpdatedAt(LocalDateTime.now());
        
        contentMapper.insert(content);
        
        // 保存图片列表
        if (request.containsKey("images") && request.get("images") instanceof List) {
            @SuppressWarnings("unchecked")
            List<String> images = (List<String>) request.get("images");
            for (String imageUrl : images) {
                LearningContentImage image = new LearningContentImage();
                image.setContentId(content.getId());
                image.setImageUrl(imageUrl);
                imageMapper.insert(image);
            }
        }
        
        LearningContentDetailResponse response = new LearningContentDetailResponse();
        BeanUtils.copyProperties(content, response);
        return Result.success(response);
    }
    
    /**
     * 更新学习资源
     */
    @PutMapping("/{id}")
    @Transactional
    public Result<LearningContentDetailResponse> updateLearning(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        LearningContent content = contentMapper.selectById(id);
        if (content == null) {
            throw new BusinessException(ResultCode.LEARNING_CONTENT_NOT_FOUND);
        }
        
        if (request.containsKey("title")) {
            content.setTitle((String) request.get("title"));
        }
        if (request.containsKey("cover")) {
            content.setCover((String) request.get("cover"));
        }
        if (request.containsKey("content")) {
            content.setContent((String) request.get("content"));
        }
        if (request.containsKey("category")) {
            content.setCategory((String) request.get("category"));
        }
        if (request.containsKey("location")) {
            content.setLocation((String) request.get("location"));
        }
        if (request.containsKey("status")) {
            Object statusObj = request.get("status");
            if (statusObj instanceof Integer) {
                content.setStatus((Integer) statusObj);
            } else if (statusObj instanceof String) {
                content.setStatus(Integer.parseInt((String) statusObj));
            }
        }
        
        content.setUpdatedAt(LocalDateTime.now());
        contentMapper.updateById(content);
        
        LearningContentDetailResponse response = new LearningContentDetailResponse();
        BeanUtils.copyProperties(content, response);
        return Result.success(response);
    }
    
    /**
     * 删除学习资源
     */
    @DeleteMapping("/{id}")
    @Transactional
    public Result<?> deleteLearning(@PathVariable Long id) {
        LearningContent content = contentMapper.selectById(id);
        if (content == null) {
            throw new BusinessException(ResultCode.LEARNING_CONTENT_NOT_FOUND);
        }
        
        // 删除图片（先删除 OSS 文件，再删除数据库记录）
        LambdaQueryWrapper<LearningContentImage> imageWrapper = new LambdaQueryWrapper<>();
        imageWrapper.eq(LearningContentImage::getContentId, id);
        List<LearningContentImage> images = imageMapper.selectList(imageWrapper);
        if (images != null && !images.isEmpty()) {
            for (LearningContentImage img : images) {
                try {
                    if (fileUploadUtil != null) {
                        fileUploadUtil.deleteFile(img.getImageUrl());
                    }
                } catch (Exception e) {
                    // 记录日志但不阻塞删除流程
                    // 使用系统日志打印（避免引入额外 logger 变量）
                    System.err.println("删除图片文件失败: " + e.getMessage());
                }
            }
            imageMapper.delete(imageWrapper);
        }
        
        contentMapper.deleteById(id);
        
        return Result.success("删除成功");
    }
}


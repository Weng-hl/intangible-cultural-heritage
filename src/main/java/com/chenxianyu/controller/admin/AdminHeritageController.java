package com.chenxianyu.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenxianyu.common.exception.BusinessException;
import com.chenxianyu.common.result.Result;
import com.chenxianyu.common.result.ResultCode;
import com.chenxianyu.dto.response.ProjectDetailResponse;
import com.chenxianyu.dto.response.ProjectListResponse;
import com.chenxianyu.entity.HeritageProject;
import com.chenxianyu.entity.ProjectGallery;
import com.chenxianyu.entity.ProjectTag;
import com.chenxianyu.mapper.HeritageProjectMapper;
import com.chenxianyu.mapper.ProjectGalleryMapper;
import com.chenxianyu.mapper.ProjectTagMapper;
import org.springframework.beans.BeanUtils;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 管理员非遗项目管理控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/heritages")
public class AdminHeritageController {
    
    private final HeritageProjectMapper projectMapper;
    private final ProjectTagMapper tagMapper;
    private final ProjectGalleryMapper galleryMapper;
    
    public AdminHeritageController(
            HeritageProjectMapper projectMapper,
            ProjectTagMapper tagMapper,
            ProjectGalleryMapper galleryMapper) {
        this.projectMapper = projectMapper;
        this.tagMapper = tagMapper;
        this.galleryMapper = galleryMapper;
    }
    
    /**
     * 分页查询非遗项目列表
     */
    @GetMapping
    public Result<IPage<ProjectListResponse>> getHeritages(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String location) {
        Page<HeritageProject> page = new Page<>(current, size);
        LambdaQueryWrapper<HeritageProject> wrapper = new LambdaQueryWrapper<>();
        
        if (name != null && !name.isEmpty()) {
            wrapper.like(HeritageProject::getName, name);
        }
        if (category != null && !category.isEmpty()) {
            wrapper.eq(HeritageProject::getCategory, category);
        }
        if (location != null && !location.isEmpty()) {
            wrapper.eq(HeritageProject::getLocation, location);
        }
        
        wrapper.orderByDesc(HeritageProject::getCreatedAt);
        IPage<HeritageProject> projectPage = projectMapper.selectPage(page, wrapper);
        
        // 转换为响应DTO
        Page<ProjectListResponse> resultPage = new Page<>(projectPage.getCurrent(), projectPage.getSize(), projectPage.getTotal());
        resultPage.setRecords(projectPage.getRecords().stream().map(project -> {
            ProjectListResponse response = new ProjectListResponse();
            BeanUtils.copyProperties(project, response);
            
            // 加载标签
            LambdaQueryWrapper<ProjectTag> tagWrapper = new LambdaQueryWrapper<>();
            tagWrapper.eq(ProjectTag::getProjectId, project.getId());
            List<String> tags = tagMapper.selectList(tagWrapper).stream()
                    .map(ProjectTag::getTagName)
                    .collect(Collectors.toList());
            response.setTags(tags);
            
            return response;
        }).collect(Collectors.toList()));
        
        return Result.success(resultPage);
    }
    
    /**
     * 获取项目详情
     */
    @GetMapping("/{id}")
    public Result<ProjectDetailResponse> getHeritageDetail(@PathVariable Long id) {
        HeritageProject project = projectMapper.selectById(id);
        if (project == null) {
            throw new BusinessException(ResultCode.PROJECT_NOT_FOUND);
        }
        
        ProjectDetailResponse response = new ProjectDetailResponse();
        BeanUtils.copyProperties(project, response);
        
        // 加载标签
        LambdaQueryWrapper<ProjectTag> tagWrapper = new LambdaQueryWrapper<>();
        tagWrapper.eq(ProjectTag::getProjectId, id);
        List<String> tags = tagMapper.selectList(tagWrapper).stream()
                .map(ProjectTag::getTagName)
                .collect(Collectors.toList());
        response.setTags(tags);
        
        // 加载图片库
        LambdaQueryWrapper<ProjectGallery> galleryWrapper = new LambdaQueryWrapper<>();
        galleryWrapper.eq(ProjectGallery::getProjectId, id);
        List<String> gallery = galleryMapper.selectList(galleryWrapper).stream()
                .map(ProjectGallery::getImageUrl)
                .collect(Collectors.toList());
        response.setGallery(gallery);
        
        return Result.success(response);
    }
    
    /**
     * 创建项目
     */
    @PostMapping
    @Transactional
    public Result<ProjectDetailResponse> createHeritage(@RequestBody Map<String, Object> request) {
        HeritageProject project = new HeritageProject();
        project.setName((String) request.get("name"));
        project.setSubtitle((String) request.get("subtitle"));
        project.setCover((String) request.get("cover"));
        project.setLocation((String) request.get("location"));
        project.setCategory((String) request.get("category"));
        project.setStatus((String) request.getOrDefault("status", "published"));
        project.setDescription((String) request.get("description"));
        project.setHistory((String) request.get("history"));
        project.setFeatures((String) request.get("features"));
        project.setWorks((String) request.get("works"));
        project.setVideoCover((String) request.get("videoCover"));
        project.setVideoUrl((String) request.get("videoUrl"));
        project.setViewsCount(0);
        project.setFavoritesCount(0);
        project.setSortOrder(0);
        project.setCreatedAt(LocalDateTime.now());
        project.setUpdatedAt(LocalDateTime.now());
        
        projectMapper.insert(project);
        // 保存标签
        if (request.containsKey("tags") && request.get("tags") instanceof List) {
            @SuppressWarnings("unchecked")
            List<String> tags = (List<String>) request.get("tags");
            for (String tag : tags) {
                ProjectTag projectTag = new ProjectTag();
                projectTag.setProjectId(project.getId());
                projectTag.setTagName(tag);
                projectTag.setCreatedAt(LocalDateTime.now());
                tagMapper.insert(projectTag);
            }
            log.info("Created project id={} with {} tags", project.getId(), tags.size());
        } else {
            log.info("Created project id={} with no tags", project.getId());
        }
        
        // 保存图片库
        if (request.containsKey("gallery") && request.get("gallery") instanceof List) {
            @SuppressWarnings("unchecked")
            List<String> gallery = (List<String>) request.get("gallery");
            for (int i = 0; i < gallery.size(); i++) {
                ProjectGallery projectGallery = new ProjectGallery();
                projectGallery.setProjectId(project.getId());
                projectGallery.setImageUrl(gallery.get(i));
                projectGallery.setSortOrder(i);
                projectGallery.setCreatedAt(LocalDateTime.now());
                galleryMapper.insert(projectGallery);
            }
            log.info("Created project id={} with {} gallery images", project.getId(), gallery.size());
        } else {
            log.info("Created project id={} with no gallery images", project.getId());
        }
        
        ProjectDetailResponse response = new ProjectDetailResponse();
        BeanUtils.copyProperties(project, response);
        // 加载并设置 tags
        LambdaQueryWrapper<ProjectTag> tagWrapper = new LambdaQueryWrapper<>();
        tagWrapper.eq(ProjectTag::getProjectId, project.getId());
        List<String> tags = tagMapper.selectList(tagWrapper).stream()
                .map(ProjectTag::getTagName)
                .collect(Collectors.toList());
        response.setTags(tags);

        // 加载并设置 gallery
        LambdaQueryWrapper<ProjectGallery> galleryWrapper = new LambdaQueryWrapper<>();
        galleryWrapper.eq(ProjectGallery::getProjectId, project.getId());
        galleryWrapper.orderByAsc(ProjectGallery::getSortOrder);
        List<String> gallery = galleryMapper.selectList(galleryWrapper).stream()
                .map(ProjectGallery::getImageUrl)
                .collect(Collectors.toList());
        response.setGallery(gallery);

        return Result.success(response);
    }
    
    /**
     * 更新项目
     */
    @PutMapping("/{id}")
    @Transactional
    public Result<ProjectDetailResponse> updateHeritage(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        HeritageProject project = projectMapper.selectById(id);
        if (project == null) {
            throw new BusinessException(ResultCode.PROJECT_NOT_FOUND);
        }
        log.info("updateHeritage id={} request={}", id, request);
        
        if (request.containsKey("name")) {
            project.setName((String) request.get("name"));
        }
        if (request.containsKey("subtitle")) {
            project.setSubtitle((String) request.get("subtitle"));
        }
        if (request.containsKey("cover")) {
            project.setCover((String) request.get("cover"));
        }
        if (request.containsKey("location")) {
            project.setLocation((String) request.get("location"));
        }
        if (request.containsKey("category")) {
            project.setCategory((String) request.get("category"));
        }
        if (request.containsKey("status")) {
            project.setStatus((String) request.get("status"));
        }
        if (request.containsKey("description")) {
            project.setDescription((String) request.get("description"));
        }
        if (request.containsKey("history")) {
            project.setHistory((String) request.get("history"));
        }
        if (request.containsKey("features")) {
            project.setFeatures((String) request.get("features"));
        }
        if (request.containsKey("works")) {
            project.setWorks((String) request.get("works"));
        }
        if (request.containsKey("videoCover")) {
            project.setVideoCover((String) request.get("videoCover"));
        }
        if (request.containsKey("videoUrl")) {
            project.setVideoUrl((String) request.get("videoUrl"));
        }
        
        project.setUpdatedAt(LocalDateTime.now());
        projectMapper.updateById(project);

        // 更新 tags（如果包含）
        if (request.containsKey("tags") && request.get("tags") instanceof List) {
            // 删除已有标签
            LambdaQueryWrapper<ProjectTag> deleteTagWrapper = new LambdaQueryWrapper<>();
            deleteTagWrapper.eq(ProjectTag::getProjectId, id);
            tagMapper.delete(deleteTagWrapper);

            @SuppressWarnings("unchecked")
            List<String> newTags = (List<String>) request.get("tags");
            for (String tag : newTags) {
                ProjectTag projectTag = new ProjectTag();
                projectTag.setProjectId(id);
                projectTag.setTagName(tag);
                projectTag.setCreatedAt(LocalDateTime.now());
                tagMapper.insert(projectTag);
            }
            log.info("Updated project id={} tags count={}", id, newTags.size());
        }

        // 更新 gallery（如果包含）
        if (request.containsKey("gallery") && request.get("gallery") instanceof List) {
            // 删除已有图片
            LambdaQueryWrapper<ProjectGallery> deleteGalleryWrapper = new LambdaQueryWrapper<>();
            deleteGalleryWrapper.eq(ProjectGallery::getProjectId, id);
            galleryMapper.delete(deleteGalleryWrapper);

            @SuppressWarnings("unchecked")
            List<String> newGallery = (List<String>) request.get("gallery");
            for (int i = 0; i < newGallery.size(); i++) {
                ProjectGallery projectGallery = new ProjectGallery();
                projectGallery.setProjectId(id);
                projectGallery.setImageUrl(newGallery.get(i));
                projectGallery.setSortOrder(i);
                projectGallery.setCreatedAt(LocalDateTime.now());
                galleryMapper.insert(projectGallery);
            }
            log.info("Updated project id={} gallery count={}", id, newGallery.size());
        }
        
        ProjectDetailResponse response = new ProjectDetailResponse();
        BeanUtils.copyProperties(project, response);
        return Result.success(response);
    }
    
    /**
     * 删除项目
     */
    @DeleteMapping("/{id}")
    @Transactional
    public Result<?> deleteHeritage(@PathVariable Long id) {
        HeritageProject project = projectMapper.selectById(id);
        if (project == null) {
            throw new BusinessException(ResultCode.PROJECT_NOT_FOUND);
        }
        
        // 删除标签
        LambdaQueryWrapper<ProjectTag> tagWrapper = new LambdaQueryWrapper<>();
        tagWrapper.eq(ProjectTag::getProjectId, id);
        tagMapper.delete(tagWrapper);
        
        // 删除图片库
        LambdaQueryWrapper<ProjectGallery> galleryWrapper = new LambdaQueryWrapper<>();
        galleryWrapper.eq(ProjectGallery::getProjectId, id);
        galleryMapper.delete(galleryWrapper);
        
        projectMapper.deleteById(id);
        
        return Result.success("删除成功");
    }
}


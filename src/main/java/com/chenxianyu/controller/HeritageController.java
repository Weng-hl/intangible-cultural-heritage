package com.chenxianyu.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenxianyu.common.result.Result;
import com.chenxianyu.dto.response.ProjectDetailResponse;
import com.chenxianyu.dto.response.ProjectListResponse;
import com.chenxianyu.service.HeritageService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 非遗项目控制器
 */
@RestController
@RequestMapping("/heritage")
public class HeritageController {
    
    private final HeritageService heritageService;
    
    public HeritageController(HeritageService heritageService) {
        this.heritageService = heritageService;
    }
    
    /**
     * 获取项目列表
     */
    @GetMapping("/projects")
    public Result<IPage<ProjectListResponse>> getProjects(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String keyword) {
        Page<ProjectListResponse> page = new Page<>(current, size);
        IPage<ProjectListResponse> result = heritageService.getProjects(page, category, location, tag,keyword);
        return Result.success(result);
    }
    
    /**
     * 获取项目详情
     */
    @GetMapping("/projects/{id}")
    public Result<ProjectDetailResponse> getProjectDetail(@PathVariable Long id) {
        ProjectDetailResponse response = heritageService.getProjectDetail(id);
        return Result.success(response);
    }
    
    /**
     * 收藏项目
     */
    @PostMapping("/projects/{id}/favorite")
    public Result<?> favoriteProject(@PathVariable Long id) {
        heritageService.favoriteProject(id);
        return Result.success("收藏成功");
    }
    
    /**
     * 取消收藏
     */
    @DeleteMapping("/projects/{id}/favorite")
    public Result<?> unfavoriteProject(@PathVariable Long id) {
        heritageService.unfavoriteProject(id);
        return Result.success("取消收藏成功");
    }
    
    /**
     * 获取分类列表
     */
    @GetMapping("/categories")
    public Result<List<String>> getCategories() {
        List<String> categories = heritageService.getCategories();
        return Result.success(categories);
    }
    
    /**
     * 获取标签列表
     */
    @GetMapping("/tags")
    public Result<List<String>> getTags() {
        List<String> tags = heritageService.getTags();
        return Result.success(tags);
    }
}


package com.chenxianyu.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenxianyu.common.result.Result;
import com.chenxianyu.dto.response.LearningContentDetailResponse;
import com.chenxianyu.dto.response.LearningContentListResponse;
import com.chenxianyu.service.LearningService;
import org.springframework.web.bind.annotation.*;

/**
 * 学习内容控制器
 */
@RestController
@RequestMapping("/learning")
public class LearningController {
    
    private final LearningService learningService;
    
    public LearningController(LearningService learningService) {
        this.learningService = learningService;
    }
    
    /**
     * 获取学习内容列表
     */
    @GetMapping("/contents")
    public Result<IPage<LearningContentListResponse>> getContents(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String keyword) {
        Page<LearningContentListResponse> page = new Page<>(current, size);
        IPage<LearningContentListResponse> result = learningService.getContents(page, category, location,keyword);
        return Result.success(result);
    }
    
    /**
     * 获取学习内容详情
     */
    @GetMapping("/contents/{id}")
    public Result<LearningContentDetailResponse> getContentDetail(@PathVariable Long id) {
        LearningContentDetailResponse response = learningService.getContentDetail(id);
        return Result.success(response);
    }
    
    /**
     * 收藏学习内容
     */
    @PostMapping("/contents/{id}/favorite")
    public Result<?> favoriteContent(@PathVariable Long id) {
        learningService.favoriteContent(id);
        return Result.success("收藏成功");
    }
    
    /**
     * 取消收藏
     */
    @DeleteMapping("/contents/{id}/favorite")
    public Result<?> unfavoriteContent(@PathVariable Long id) {
        learningService.unfavoriteContent(id);
        return Result.success("取消收藏成功");
    }
}


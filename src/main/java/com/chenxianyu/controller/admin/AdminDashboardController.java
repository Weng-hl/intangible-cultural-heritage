package com.chenxianyu.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.chenxianyu.common.result.Result;
import com.chenxianyu.entity.CommunityPost;
import com.chenxianyu.entity.HeritageProject;
import com.chenxianyu.entity.LearningContent;
import com.chenxianyu.mapper.CommunityPostMapper;
import com.chenxianyu.mapper.HeritageProjectMapper;
import com.chenxianyu.mapper.LearningContentMapper;
import com.chenxianyu.mapper.UserMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理员仪表盘控制器
 */
@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {
    
    private final UserMapper userMapper;
    private final HeritageProjectMapper projectMapper;
    private final CommunityPostMapper postMapper;
    private final LearningContentMapper learningMapper;
    
    public AdminDashboardController(
            UserMapper userMapper,
            HeritageProjectMapper projectMapper,
            CommunityPostMapper postMapper,
            LearningContentMapper learningMapper) {
        this.userMapper = userMapper;
        this.projectMapper = projectMapper;
        this.postMapper = postMapper;
        this.learningMapper = learningMapper;
    }
    
    /**
     * 获取统计数据
     */
    @GetMapping("/stats")
    public Result<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();
        
        // 用户总数
        long userCount = userMapper.selectCount(null);
        stats.put("userCount", userCount);
        
        // 非遗项目总数
        long heritageCount = projectMapper.selectCount(null);
        stats.put("heritageCount", heritageCount);
        
        // 社区帖子总数
        LambdaQueryWrapper<CommunityPost> postWrapper = new LambdaQueryWrapper<>();
        postWrapper.eq(CommunityPost::getStatus, 1); // 已发布
        long communityPostCount = postMapper.selectCount(postWrapper);
        stats.put("communityPostCount", communityPostCount);
        
        // 学习资源总数
        LambdaQueryWrapper<LearningContent> learningWrapper = new LambdaQueryWrapper<>();
        learningWrapper.eq(LearningContent::getStatus, 1); // 上架
        long learningResourceCount = learningMapper.selectCount(learningWrapper);
        stats.put("learningResourceCount", learningResourceCount);
        
        return Result.success(stats);
    }
    
    /**
     * 获取最近活动列表
     */
    @GetMapping("/activities")
    public Result<List<Map<String, Object>>> getActivities() {
        List<Map<String, Object>> activities = new ArrayList<>();
        
        // 最近新增的项目
        LambdaQueryWrapper<HeritageProject> projectWrapper = new LambdaQueryWrapper<>();
        projectWrapper.orderByDesc(HeritageProject::getCreatedAt);
        projectWrapper.last("LIMIT 5");
        List<HeritageProject> recentProjects = projectMapper.selectList(projectWrapper);
        for (HeritageProject project : recentProjects) {
            Map<String, Object> activity = new HashMap<>();
            activity.put("id", project.getId());
            activity.put("type", "heritage");
            activity.put("content", "新增了非遗项目：" + project.getName());
            activity.put("time", formatTime(project.getCreatedAt()));
            activity.put("color", "primary");
            activities.add(activity);
        }
        
        // 最近发布的帖子
        LambdaQueryWrapper<CommunityPost> postWrapper = new LambdaQueryWrapper<>();
        postWrapper.eq(CommunityPost::getStatus, 1);
        postWrapper.orderByDesc(CommunityPost::getPublishedAt);
        postWrapper.last("LIMIT 5");
        List<CommunityPost> recentPosts = postMapper.selectList(postWrapper);
        for (CommunityPost post : recentPosts) {
            Map<String, Object> activity = new HashMap<>();
            activity.put("id", post.getId());
            activity.put("type", "community");
            activity.put("content", "用户发布了新帖子：" + post.getTitle());
            activity.put("time", formatTime(post.getPublishedAt()));
            activity.put("color", "success");
            activities.add(activity);
        }
        
        // 按时间排序（先保存原始时间用于排序）
        activities.sort((a, b) -> {
            LocalDateTime timeA = (LocalDateTime) a.get("time");
            LocalDateTime timeB = (LocalDateTime) b.get("time");
            if (timeA == null && timeB == null) return 0;
            if (timeA == null) return 1;
            if (timeB == null) return -1;
            return timeB.compareTo(timeA);
        });
        
        // 只返回最近10条
        if (activities.size() > 10) {
            activities = activities.subList(0, 10);
        }
        
        // 转换时间为字符串
        for (Map<String, Object> activity : activities) {
            LocalDateTime time = (LocalDateTime) activity.get("time");
            activity.put("time", formatTimeString(time));
        }
        
        return Result.success(activities);
    }
    
    private LocalDateTime formatTime(LocalDateTime time) {
        return time;
    }
    
    private String formatTimeString(LocalDateTime time) {
        if (time == null) {
            return "未知时间";
        }
        
        LocalDateTime now = LocalDateTime.now();
        long hours = java.time.Duration.between(time, now).toHours();
        
        if (hours < 1) {
            return "刚刚";
        } else if (hours < 24) {
            return hours + "小时前";
        } else {
            long days = hours / 24;
            if (days < 7) {
                return days + "天前";
            } else {
                return time.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            }
        }
    }

    /**
     * 数据分析：返回分月统计（近6个月）的非遗项目和已发布帖子数量，供前端可视化使用
     */
    @GetMapping("/analytics")
    public Result<Map<String, Object>> getAnalytics() {
        Map<String, Object> data = new HashMap<>();

        List<String> months = new ArrayList<>();
        List<Long> heritageCounts = new ArrayList<>();
        List<Long> postCounts = new ArrayList<>();

        LocalDate today = LocalDate.now();
        // 最近 6 个月（包含当前月）
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = YearMonth.from(today).minusMonths(i);
            LocalDateTime monthStart = ym.atDay(1).atStartOfDay();
            LocalDateTime monthEnd = ym.atEndOfMonth().atTime(23, 59, 59);

            months.add(ym.toString());

            LambdaQueryWrapper<HeritageProject> projectWrapper = new LambdaQueryWrapper<>();
            projectWrapper.ge(HeritageProject::getCreatedAt, monthStart).le(HeritageProject::getCreatedAt, monthEnd);
            long pCount = projectMapper.selectCount(projectWrapper);
            heritageCounts.add(pCount);

            LambdaQueryWrapper<CommunityPost> postWrapper = new LambdaQueryWrapper<>();
            // 使用已发布时间进行统计
            try {
                postWrapper.ge(CommunityPost::getPublishedAt, monthStart).le(CommunityPost::getPublishedAt, monthEnd).eq(CommunityPost::getStatus, 1);
                long cCount = postMapper.selectCount(postWrapper);
                postCounts.add(cCount);
            } catch (Exception ex) {
                // 若 CommunityPost 没有 publishedAt 字段或映射，回退为按创建时间统计（兼容性处理）
                postWrapper = new LambdaQueryWrapper<>();
                postWrapper.ge(CommunityPost::getCreatedAt, monthStart).le(CommunityPost::getCreatedAt, monthEnd).eq(CommunityPost::getStatus, 1);
                long cCount = postMapper.selectCount(postWrapper);
                postCounts.add(cCount);
            }
        }

        data.put("months", months);
        data.put("heritageCounts", heritageCounts);
        data.put("postCounts", postCounts);

        return Result.success(data);
    }
}


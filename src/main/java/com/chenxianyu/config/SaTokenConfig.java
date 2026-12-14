package com.chenxianyu.config;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.stp.StpUtil;
import com.chenxianyu.entity.User;
import com.chenxianyu.mapper.UserMapper;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Sa-Token配置
 */
@Configuration
public class SaTokenConfig implements WebMvcConfigurer {
    
    private final UserMapper userMapper;
    
    public SaTokenConfig(UserMapper userMapper) {
        this.userMapper = userMapper;
    }
    
    /**
     * 注册Sa-Token拦截器，定义认证规则
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 普通用户接口拦截器
        registry.addInterceptor(new SaInterceptor(handler -> {
            // 指定拦截的路由与放行的路由
            SaRouter
                    // 获取所有路由
                    .match("/**")
                    // 排除以下路径（公开接口，无需登录）
                    .notMatch(
                            // 认证相关接口
                            "/auth/**",
                            // 管理员接口（单独处理）
                            "/api/admin/**",
                            // 非遗项目公开接口（浏览，不包括收藏等操作）
                            "/heritage/projects",
                            "/heritage/projects/*",  // 详情页
                            "/heritage/categories",
                            "/heritage/tags",
                            // 学习内容公开接口（浏览，不包括收藏等操作）
                            "/learning/contents",
                            "/learning/contents/*",  // 详情页
                            // 社区公开接口（浏览，不包括发布、点赞、收藏等操作）
                            "/community/posts",
                            "/community/posts/*",  // 详情页
                            "/community/posts/*/comments",  // 评论列表
                            // 错误处理接口
                            "/error"
                    )
                    // 对未排除的路径进行登录校验
                    .check(r -> StpUtil.checkLogin());
        })).addPathPatterns("/**");
        
        // 管理员接口拦截器
        registry.addInterceptor(new SaInterceptor(handler -> {
            SaRouter
                    .match("/api/admin/**")
                    .notMatch(
                            "/api/admin/auth/login",
                            "/api/admin/auth/register"
                    )
                    .check(r -> {
                        // 检查登录
                        StpUtil.checkLogin();
                        // 检查是否为管理员
                        Long userId = StpUtil.getLoginIdAsLong();
                        User user = userMapper.selectById(userId);
                        if (user == null || !"admin".equals(user.getRole())) {
                            throw new RuntimeException("无权限访问");
                        }
                    });
        })).addPathPatterns("/**");
    }
}


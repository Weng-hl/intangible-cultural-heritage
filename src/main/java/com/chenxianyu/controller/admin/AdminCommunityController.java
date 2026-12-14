package com.chenxianyu.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenxianyu.common.exception.BusinessException;
import com.chenxianyu.common.result.Result;
import com.chenxianyu.common.result.ResultCode;
import com.chenxianyu.dto.response.CommentResponse;
import com.chenxianyu.dto.response.PostDetailResponse;
import com.chenxianyu.dto.response.PostListResponse;
import com.chenxianyu.entity.CommunityPost;
import com.chenxianyu.entity.PostComment;
import com.chenxianyu.entity.User;
import com.chenxianyu.mapper.CommunityPostMapper;
import com.chenxianyu.mapper.PostCommentMapper;
import com.chenxianyu.mapper.UserMapper;
import org.springframework.beans.BeanUtils;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 管理员社区管理控制器
 */
@RestController
@RequestMapping("/api/admin/communities")
public class AdminCommunityController {

    private final CommunityPostMapper postMapper;
    private final PostCommentMapper commentMapper;
    private final UserMapper userMapper;

    public AdminCommunityController(
            CommunityPostMapper postMapper,
            PostCommentMapper commentMapper,
            UserMapper userMapper) {
        this.postMapper = postMapper;
        this.commentMapper = commentMapper;
        this.userMapper = userMapper;
    }

    /**
     * 分页查询帖子列表
     */
    @GetMapping
    public Result<IPage<PostListResponse>> getPosts(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Integer status) {
        Page<CommunityPost> page = new Page<>(current, size);
        LambdaQueryWrapper<CommunityPost> wrapper = new LambdaQueryWrapper<>();

        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(CommunityPost::getTitle, keyword)
                    .or().like(CommunityPost::getContent, keyword));
        }
        if (userId != null) {
            wrapper.eq(CommunityPost::getUserId, userId);
        }
        if (status != null) {
            wrapper.eq(CommunityPost::getStatus, status);
        }

        wrapper.orderByDesc(CommunityPost::getCreatedAt);
        IPage<CommunityPost> postPage = postMapper.selectPage(page, wrapper);

        // 转换为响应DTO
        Page<PostListResponse> resultPage = new Page<>(postPage.getCurrent(), postPage.getSize(), postPage.getTotal());
        resultPage.setRecords(postPage.getRecords().stream().map(post -> {
            PostListResponse response = new PostListResponse();
            BeanUtils.copyProperties(post, response);

            // 加载作者信息
            User author = userMapper.selectById(post.getUserId());
            if (author != null) {
                com.chenxianyu.dto.response.UserInfoResponse userInfo = new com.chenxianyu.dto.response.UserInfoResponse();
                BeanUtils.copyProperties(author, userInfo);
                response.setAuthor(userInfo);
            }

            return response;
        }).toList());

        return Result.success(resultPage);
    }

    /**
     * 获取帖子详情
     */
    @GetMapping("/{id}")
    public Result<PostDetailResponse> getPostDetail(@PathVariable Long id) {
        CommunityPost post = postMapper.selectById(id);
        if (post == null) {
            throw new BusinessException(ResultCode.POST_NOT_FOUND);
        }

        PostDetailResponse response = new PostDetailResponse();
        BeanUtils.copyProperties(post, response);

        // 加载作者信息
        User author = userMapper.selectById(post.getUserId());
        if (author != null) {
            com.chenxianyu.dto.response.UserInfoResponse userInfo = new com.chenxianyu.dto.response.UserInfoResponse();
            BeanUtils.copyProperties(author, userInfo);
            response.setAuthor(userInfo);
        }

        return Result.success(response);
    }

    /**
     * 审核帖子（通过/驳回）
     */
    @PutMapping("/{id}/review")
    @Transactional
    public Result<?> reviewPost(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        CommunityPost post = postMapper.selectById(id);
        if (post == null) {
            throw new BusinessException(ResultCode.POST_NOT_FOUND);
        }

        String action = (String) request.get("action");
        if ("approve".equals(action)) {
            post.setStatus(1); // 已发布
            if (post.getPublishedAt() == null) {
                post.setPublishedAt(LocalDateTime.now());
            }
        } else if ("reject".equals(action)) {
            post.setStatus(2); // 已删除/驳回
        }

        post.setUpdatedAt(LocalDateTime.now());
        postMapper.updateById(post);

        return Result.success("审核成功");
    }

    /**
     * 删除帖子
     */
    @DeleteMapping("/{id}")
    @Transactional
    public Result<?> deletePost(@PathVariable Long id) {
        CommunityPost post = postMapper.selectById(id);
        if (post == null) {
            throw new BusinessException(ResultCode.POST_NOT_FOUND);
        }

        post.setStatus(2); // 已删除
        post.setUpdatedAt(LocalDateTime.now());
        postMapper.updateById(post);

        return Result.success("删除成功");
    }

    /**
     * 获取评论列表
     */
    @GetMapping("/comments")
    public Result<IPage<CommentResponse>> getComments(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size) {
        Page<PostComment> page = new Page<>(current, size);
        LambdaQueryWrapper<PostComment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PostComment::getStatus, 1);
        wrapper.orderByDesc(PostComment::getCreatedAt);

        IPage<PostComment> commentPage = commentMapper.selectPage(page, wrapper);

        // 转换为响应DTO
        Page<CommentResponse> resultPage = new Page<>(commentPage.getCurrent(), commentPage.getSize(), commentPage.getTotal());
        resultPage.setRecords(commentPage.getRecords().stream().map(comment -> {
            CommentResponse response = new CommentResponse();
            BeanUtils.copyProperties(comment, response);

            // 加载用户信息
            User user = userMapper.selectById(comment.getUserId());
            if (user != null) {
                com.chenxianyu.dto.response.UserInfoResponse userInfo = new com.chenxianyu.dto.response.UserInfoResponse();
                BeanUtils.copyProperties(user, userInfo);
                response.setAuthor(userInfo);
            }

            return response;
        }).toList());

        return Result.success(resultPage);
    }

    /**
     * 删除评论
     */
    @DeleteMapping("/comments/{id}")
    @Transactional
    public Result<?> deleteComment(@PathVariable Long id) {
        PostComment comment = commentMapper.selectById(id);
        if (comment == null) {
            throw new BusinessException(ResultCode.COMMENT_NOT_FOUND);
        }

        comment.setStatus(0);
        comment.setUpdatedAt(LocalDateTime.now());
        commentMapper.updateById(comment);

        return Result.success("删除成功");
    }
}


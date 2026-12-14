package com.chenxianyu.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenxianyu.common.exception.BusinessException;
import com.chenxianyu.common.result.ResultCode;
import com.chenxianyu.dto.request.CommentCreateRequest;
import com.chenxianyu.dto.request.PostCreateRequest;
import com.chenxianyu.dto.request.PostUpdateRequest;
import com.chenxianyu.dto.response.CommentResponse;
import com.chenxianyu.dto.response.PostDetailResponse;
import com.chenxianyu.dto.response.PostListResponse;
import com.chenxianyu.dto.response.UserInfoResponse;
import com.chenxianyu.entity.*;
import com.chenxianyu.mapper.*;
import com.chenxianyu.service.CommunityService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 社区服务实现
 */
@Slf4j
@Service
public class CommunityServiceImpl implements CommunityService {
    
    private final CommunityPostMapper postMapper;
    private final PostMediaMapper mediaMapper;
    private final PostCommentMapper commentMapper;
    private final PostLikeMapper likeMapper;
    private final PostFavoriteMapper favoriteMapper;
    private final UserMapper userMapper;
    private final UserFollowMapper userFollowMapper;
    
    public CommunityServiceImpl(
            CommunityPostMapper postMapper,
            PostMediaMapper mediaMapper,
            PostCommentMapper commentMapper,
            PostLikeMapper likeMapper,
            PostFavoriteMapper favoriteMapper,
            UserMapper userMapper,
            UserFollowMapper userFollowMapper) {
        this.postMapper = postMapper;
        this.mediaMapper = mediaMapper;
        this.commentMapper = commentMapper;
        this.likeMapper = likeMapper;
        this.favoriteMapper = favoriteMapper;
        this.userMapper = userMapper;
        this.userFollowMapper = userFollowMapper;
    }
    
    @Override
    public IPage<PostListResponse> getRecommendedPosts(Page<PostListResponse> page) {
        Long currentUserId = StpUtil.getLoginIdAsLong();

        // 获取用户的历史行为数据（点赞和收藏的帖子）
        List<Long> interactedPostIds = getUserInteractedPostIds(currentUserId);

        if (interactedPostIds.isEmpty()) {
            // 如果用户没有历史行为，返回热门帖子
            return getPopularPosts(page);
        }

        // 获取用户偏好的内容类型
        Map<Integer, Double> typePreferences = calculateUserTypePreferences(interactedPostIds);

        // 获取用户感兴趣的关键词
        Set<String> preferredKeywords = extractUserPreferredKeywords(interactedPostIds);

        // 构建推荐查询条件
        LambdaQueryWrapper<CommunityPost> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CommunityPost::getStatus, 1); // 只查询已发布的帖子
        wrapper.ne(CommunityPost::getUserId, currentUserId); // 不推荐自己的帖子
        wrapper.notIn(CommunityPost::getId, interactedPostIds); // 不推荐已互动的帖子

        // 按发布时间倒序，优先推荐较新的内容
        wrapper.orderByDesc(CommunityPost::getPublishedAt);

        // 分页查询候选帖子
        Page<CommunityPost> postPage = new Page<>(page.getCurrent(), page.getSize() * 2); // 多查询一些用于排序
        IPage<CommunityPost> postIPage = postMapper.selectPage(postPage, wrapper);

        // 计算推荐分数并排序
        List<CommunityPost> recommendedPosts = calculateRecommendationScores(
            postIPage.getRecords(), typePreferences, preferredKeywords, currentUserId);

        // 取前 page.getSize() 条
        int endIndex = Math.min((int) page.getSize(), recommendedPosts.size());
        List<CommunityPost> finalPosts = recommendedPosts.subList(0, endIndex);

        // 转换为响应DTO
        List<PostListResponse> list = finalPosts.stream()
                .filter(post -> canViewPost(post, currentUserId))
                .map(post -> convertToPostListResponse(post, currentUserId))
                .collect(Collectors.toList());

        // 构建返回的分页结果
        Page<PostListResponse> resultPage = new Page<>(page.getCurrent(), page.getSize(), postIPage.getTotal());
        resultPage.setRecords(list);
        return resultPage;
    }

    @Override
    public IPage<PostListResponse> getPosts(Page<PostListResponse> page, Integer type, Long userId, String keyword, String sort, Integer status) {
        Long currentUserId = StpUtil.getLoginIdAsLong();

        LambdaQueryWrapper<CommunityPost> wrapper = new LambdaQueryWrapper<>();
        // 如果指定了status，则按status筛选；否则查询所有非删除的帖子
        if (status != null) {
            wrapper.eq(CommunityPost::getStatus, status);
        } else {
            wrapper.ne(CommunityPost::getStatus, 2); // 排除已删除的帖子
        }
        if (type != null) {
            wrapper.eq(CommunityPost::getType, type);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.and(w -> w.like(CommunityPost::getTitle, keyword).or().like(CommunityPost::getContent, keyword));
        }
        // sort: 'recommended' => 按点赞数、浏览数、发布时间综合排序；'latest' => 按发布时间
        if (sort != null && sort.equalsIgnoreCase("recommended")) {
            wrapper.orderByDesc(CommunityPost::getLikesCount).orderByDesc(CommunityPost::getViewsCount).orderByDesc(CommunityPost::getPublishedAt);
        } else {
            // 默认 or 'latest'
            wrapper.orderByDesc(CommunityPost::getPublishedAt);
        }
        if (userId != null) {
            wrapper.eq(CommunityPost::getUserId, userId);
        }
        
        Page<CommunityPost> postPage = new Page<>(page.getCurrent(), page.getSize());
        IPage<CommunityPost> postIPage = postMapper.selectPage(postPage, wrapper);
        
        // 转换为响应DTO
        List<PostListResponse> list = postIPage.getRecords().stream()
                .filter(post -> canViewPost(post, currentUserId))
                .map(post -> convertToPostListResponse(post, currentUserId))
                .collect(Collectors.toList());
        
        Page<PostListResponse> resultPage = new Page<>(postIPage.getCurrent(), postIPage.getSize(), postIPage.getTotal());
        resultPage.setRecords(list);
        return resultPage;
    }
    
    @Override
    public PostDetailResponse getPostDetail(Long postId) {
        Long currentUserId = StpUtil.getLoginIdAsLong();
        
        CommunityPost post = postMapper.selectById(postId);
        if (post == null || post.getStatus() != 1) {
            throw new BusinessException(ResultCode.POST_NOT_FOUND);
        }
        
        if (!canViewPost(post, currentUserId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        
        // 增加浏览数
        post.setViewsCount(post.getViewsCount() + 1);
        postMapper.updateById(post);
        
        return convertToPostDetailResponse(post, currentUserId);
    }
    
    @Override
    @Transactional
    public PostDetailResponse createPost(PostCreateRequest request) {
        Long userId = StpUtil.getLoginIdAsLong();
        
        CommunityPost post = new CommunityPost();
        post.setUserId(userId);
        post.setTitle(request.getTitle());
        post.setContent(request.getContent());
        post.setType(request.getType());
        post.setPrivacy(request.getPrivacy() != null ? request.getPrivacy() : 1);
        post.setLocation(request.getLocation());
        post.setStatus(1);
        post.setLikesCount(0);
        post.setCommentsCount(0);
        post.setFavoritesCount(0);
        post.setViewsCount(0);
        post.setCreatedAt(LocalDateTime.now());
        post.setUpdatedAt(LocalDateTime.now());
        post.setPublishedAt(LocalDateTime.now());
        
        postMapper.insert(post);
        
        // 保存媒体文件
        if (request.getMediaUrls() != null && !request.getMediaUrls().isEmpty()) {
            int sortOrder = 0;
            for (String mediaUrl : request.getMediaUrls()) {
                PostMedia media = new PostMedia();
                media.setPostId(post.getId());
                // 根据URL判断媒体类型（简化处理，实际应该根据文件类型判断）
                media.setMediaType(request.getType());
                media.setMediaUrl(mediaUrl);
                media.setSortOrder(sortOrder++);
                media.setCreatedAt(LocalDateTime.now());
                mediaMapper.insert(media);
            }
        }
        
        return convertToPostDetailResponse(post, userId);
    }
    
    @Override
    @Transactional
    public PostDetailResponse updatePost(Long postId, PostUpdateRequest request) {
        Long userId = StpUtil.getLoginIdAsLong();
        
        CommunityPost post = postMapper.selectById(postId);
        if (post == null || !post.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.POST_NOT_FOUND);
        }
        
        if (request.getTitle() != null) {
            post.setTitle(request.getTitle());
        }
        if (request.getContent() != null) {
            post.setContent(request.getContent());
        }
        if (request.getPrivacy() != null) {
            post.setPrivacy(request.getPrivacy());
        }
        if (request.getLocation() != null) {
            post.setLocation(request.getLocation());
        }
        if (request.getStatus() != null) {
            post.setStatus(request.getStatus());
        }
        post.setUpdatedAt(LocalDateTime.now());
        postMapper.updateById(post);
        
        // 更新媒体文件
        if (request.getMediaUrls() != null) {
            // 删除旧的媒体文件
            LambdaQueryWrapper<PostMedia> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(PostMedia::getPostId, postId);
            mediaMapper.delete(wrapper);
            
            // 添加新的媒体文件
            int sortOrder = 0;
            for (String mediaUrl : request.getMediaUrls()) {
                PostMedia media = new PostMedia();
                media.setPostId(post.getId());
                media.setMediaType(post.getType());
                media.setMediaUrl(mediaUrl);
                media.setSortOrder(sortOrder++);
                media.setCreatedAt(LocalDateTime.now());
                mediaMapper.insert(media);
            }
        }
        
        return convertToPostDetailResponse(post, userId);
    }
    
    @Override
    @Transactional
    public void deletePost(Long postId) {
        Long userId = StpUtil.getLoginIdAsLong();
        
        CommunityPost post = postMapper.selectById(postId);
        if (post == null || !post.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.POST_NOT_FOUND);
        }
        
        post.setStatus(2); // 标记为已删除
        post.setUpdatedAt(LocalDateTime.now());
        postMapper.updateById(post);
    }
    
    @Override
    @Transactional
    public void likePost(Long postId) {
        Long userId = StpUtil.getLoginIdAsLong();
        
        CommunityPost post = postMapper.selectById(postId);
        if (post == null || post.getStatus() != 1) {
            throw new BusinessException(ResultCode.POST_NOT_FOUND);
        }
        
        // 检查是否已点赞
        LambdaQueryWrapper<PostLike> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PostLike::getPostId, postId);
        wrapper.eq(PostLike::getUserId, userId);
        if (likeMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(ResultCode.POST_ALREADY_LIKED);
        }
        
        // 添加点赞
        PostLike like = new PostLike();
        like.setPostId(postId);
        like.setUserId(userId);
        like.setCreatedAt(LocalDateTime.now());
        likeMapper.insert(like);
        
        // 更新点赞数
        post.setLikesCount(post.getLikesCount() + 1);
        postMapper.updateById(post);
    }
    
    @Override
    @Transactional
    public void unlikePost(Long postId) {
        Long userId = StpUtil.getLoginIdAsLong();
        
        LambdaQueryWrapper<PostLike> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PostLike::getPostId, postId);
        wrapper.eq(PostLike::getUserId, userId);
        PostLike like = likeMapper.selectOne(wrapper);
        
        if (like == null) {
            throw new BusinessException(ResultCode.POST_NOT_LIKED);
        }
        
        likeMapper.deleteById(like.getId());
        
        // 更新点赞数
        CommunityPost post = postMapper.selectById(postId);
        post.setLikesCount(post.getLikesCount() - 1);
        postMapper.updateById(post);
    }
    
    @Override
    @Transactional
    public void favoritePost(Long postId) {
        Long userId = StpUtil.getLoginIdAsLong();
        
        CommunityPost post = postMapper.selectById(postId);
        if (post == null || post.getStatus() != 1) {
            throw new BusinessException(ResultCode.POST_NOT_FOUND);
        }
        
        // 检查是否已收藏
        LambdaQueryWrapper<PostFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PostFavorite::getPostId, postId);
        wrapper.eq(PostFavorite::getUserId, userId);
        if (favoriteMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(ResultCode.POST_ALREADY_FAVORITED);
        }
        
        // 添加收藏
        PostFavorite favorite = new PostFavorite();
        favorite.setPostId(postId);
        favorite.setUserId(userId);
        favorite.setCreatedAt(LocalDateTime.now());
        favoriteMapper.insert(favorite);
        
        // 更新收藏数
        post.setFavoritesCount(post.getFavoritesCount() + 1);
        postMapper.updateById(post);
    }
    
    @Override
    @Transactional
    public void unfavoritePost(Long postId) {
        Long userId = StpUtil.getLoginIdAsLong();
        
        LambdaQueryWrapper<PostFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PostFavorite::getPostId, postId);
        wrapper.eq(PostFavorite::getUserId, userId);
        PostFavorite favorite = favoriteMapper.selectOne(wrapper);
        
        if (favorite == null) {
            throw new BusinessException(ResultCode.POST_NOT_FAVORITED);
        }
        
        favoriteMapper.deleteById(favorite.getId());
        
        // 更新收藏数
        CommunityPost post = postMapper.selectById(postId);
        post.setFavoritesCount(post.getFavoritesCount() - 1);
        postMapper.updateById(post);
    }
    
    @Override
    public IPage<CommentResponse> getComments(Page<CommentResponse> page, Long postId) {
        Long currentUserId = StpUtil.getLoginIdAsLong();
        
        LambdaQueryWrapper<PostComment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PostComment::getPostId, postId);
        wrapper.eq(PostComment::getStatus, 1);
        wrapper.isNull(PostComment::getParentId); // 只查询顶级评论
        wrapper.orderByDesc(PostComment::getCreatedAt);
        
        Page<PostComment> commentPage = new Page<>(page.getCurrent(), page.getSize());
        IPage<PostComment> commentIPage = commentMapper.selectPage(commentPage, wrapper);
        
        // 转换为响应DTO
        List<CommentResponse> list = commentIPage.getRecords().stream()
                .map(comment -> convertToCommentResponse(comment, currentUserId))
                .collect(Collectors.toList());
        
        Page<CommentResponse> resultPage = new Page<>(commentIPage.getCurrent(), commentIPage.getSize(), commentIPage.getTotal());
        resultPage.setRecords(list);
        return resultPage;
    }
    
    @Override
    @Transactional
    public CommentResponse createComment(Long postId, CommentCreateRequest request) {
        Long userId = StpUtil.getLoginIdAsLong();
        
        CommunityPost post = postMapper.selectById(postId);
        if (post == null || post.getStatus() != 1) {
            throw new BusinessException(ResultCode.POST_NOT_FOUND);
        }
        
        // 如果父评论存在，验证父评论
        if (request.getParentId() != null) {
            PostComment parentComment = commentMapper.selectById(request.getParentId());
            if (parentComment == null || !parentComment.getPostId().equals(postId)) {
                throw new BusinessException(ResultCode.COMMENT_NOT_FOUND);
            }
        }
        
        PostComment comment = new PostComment();
        comment.setPostId(postId);
        comment.setUserId(userId);
        comment.setParentId(request.getParentId());
        comment.setContent(request.getContent());
        comment.setLikesCount(0);
        comment.setStatus(1);
        comment.setCreatedAt(LocalDateTime.now());
        comment.setUpdatedAt(LocalDateTime.now());
        
        commentMapper.insert(comment);
        
        // 更新评论数
        post.setCommentsCount(post.getCommentsCount() + 1);
        postMapper.updateById(post);
        
        return convertToCommentResponse(comment, userId);
    }
    
    @Override
    @Transactional
    public void deleteComment(Long commentId) {
        Long userId = StpUtil.getLoginIdAsLong();
        
        PostComment comment = commentMapper.selectById(commentId);
        if (comment == null || !comment.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.COMMENT_NOT_FOUND);
        }
        
        comment.setStatus(0);
        comment.setUpdatedAt(LocalDateTime.now());
        commentMapper.updateById(comment);
        
        // 更新评论数
        CommunityPost post = postMapper.selectById(comment.getPostId());
        post.setCommentsCount(post.getCommentsCount() - 1);
        postMapper.updateById(post);
    }
    
    @Override
    @Transactional
    public void likeComment(Long commentId) {
        // TODO: 实现评论点赞功能（需要创建comment_likes表）
        throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "评论点赞功能暂未实现");
    }
    
    /**
     * 判断是否可以查看帖子
     */
    private boolean canViewPost(CommunityPost post, Long currentUserId) {
        if (post.getPrivacy() == 1) {
            // 公开
            return true;
        } else if (post.getPrivacy() == 2) {
            // 仅互关可见
            if (currentUserId.equals(post.getUserId())) {
                return true;
            }
            // 检查是否互关
            LambdaQueryWrapper<UserFollow> wrapper1 = new LambdaQueryWrapper<>();
            wrapper1.eq(UserFollow::getUserId, currentUserId);
            wrapper1.eq(UserFollow::getFollowUserId, post.getUserId());
            boolean follow1 = userFollowMapper.selectCount(wrapper1) > 0;
            
            LambdaQueryWrapper<UserFollow> wrapper2 = new LambdaQueryWrapper<>();
            wrapper2.eq(UserFollow::getUserId, post.getUserId());
            wrapper2.eq(UserFollow::getFollowUserId, currentUserId);
            boolean follow2 = userFollowMapper.selectCount(wrapper2) > 0;
            
            return follow1 && follow2;
        } else {
            // 仅自己可见
            return currentUserId.equals(post.getUserId());
        }
    }
    
    /**
     * 转换为帖子列表响应
     */
    private PostListResponse convertToPostListResponse(CommunityPost post, Long currentUserId) {
        PostListResponse response = new PostListResponse();
        BeanUtils.copyProperties(post, response);
        
        // 设置作者信息
        User author = userMapper.selectById(post.getUserId());
        UserInfoResponse authorInfo = new UserInfoResponse();
        BeanUtils.copyProperties(author, authorInfo);
        // 设置作者的关注状态（当前用户是否关注了作者）
        try {
            LambdaQueryWrapper<UserFollow> followWrapper = new LambdaQueryWrapper<>();
            followWrapper.eq(UserFollow::getUserId, currentUserId);
            followWrapper.eq(UserFollow::getFollowUserId, post.getUserId());
            authorInfo.setIsFollowed(userFollowMapper.selectCount(followWrapper) > 0);
        } catch (Exception ignore) {
            // 若 currentUserId 为 null 或查询失败，保留默认 false
        }
        response.setAuthor(authorInfo);
        
        // 设置封面图
        LambdaQueryWrapper<PostMedia> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PostMedia::getPostId, post.getId());
        wrapper.eq(PostMedia::getMediaType, 1); // 图片
        wrapper.orderByAsc(PostMedia::getSortOrder);
        wrapper.last("LIMIT 1");
        PostMedia coverMedia = mediaMapper.selectOne(wrapper);
        if (coverMedia != null) {
            response.setCoverImage(coverMedia.getMediaUrl());
        }
        
        // 设置评论数为顶级评论数（前端通常展示的评论数为一级评论数）
        try {
            LambdaQueryWrapper<PostComment> commentCountWrapper = new LambdaQueryWrapper<>();
            commentCountWrapper.eq(PostComment::getPostId, post.getId());
            commentCountWrapper.eq(PostComment::getStatus, 1);
            commentCountWrapper.isNull(PostComment::getParentId);
            Integer topLevelComments = Math.toIntExact(commentMapper.selectCount(commentCountWrapper));
            response.setCommentsCount(topLevelComments);
        } catch (Exception ignore) {
            // fallback to stored value if counting fails
        }
        // 设置是否已点赞和收藏
        LambdaQueryWrapper<PostLike> likeWrapper = new LambdaQueryWrapper<>();
        likeWrapper.eq(PostLike::getPostId, post.getId());
        likeWrapper.eq(PostLike::getUserId, currentUserId);
        response.setIsLiked(likeMapper.selectCount(likeWrapper) > 0);
        
        LambdaQueryWrapper<PostFavorite> favoriteWrapper = new LambdaQueryWrapper<>();
        favoriteWrapper.eq(PostFavorite::getPostId, post.getId());
        favoriteWrapper.eq(PostFavorite::getUserId, currentUserId);
        response.setIsFavorited(favoriteMapper.selectCount(favoriteWrapper) > 0);
        
        return response;
    }
    
    /**
     * 转换为帖子详情响应
     */
    private PostDetailResponse convertToPostDetailResponse(CommunityPost post, Long currentUserId) {
        PostDetailResponse response = new PostDetailResponse();
        BeanUtils.copyProperties(post, response);
        
        // 设置作者信息
        User author = userMapper.selectById(post.getUserId());
        UserInfoResponse authorInfo = new UserInfoResponse();
        BeanUtils.copyProperties(author, authorInfo);
        // 设置作者的关注状态（当前用户是否关注了作者）
        try {
            LambdaQueryWrapper<UserFollow> followWrapper = new LambdaQueryWrapper<>();
            followWrapper.eq(UserFollow::getUserId, currentUserId);
            followWrapper.eq(UserFollow::getFollowUserId, post.getUserId());
            authorInfo.setIsFollowed(userFollowMapper.selectCount(followWrapper) > 0);
        } catch (Exception ignore) {
            // 若 currentUserId 为 null 或查询失败，保留默认 false
        }
        response.setAuthor(authorInfo);
        
        // 设置媒体文件列表
        LambdaQueryWrapper<PostMedia> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PostMedia::getPostId, post.getId());
        wrapper.orderByAsc(PostMedia::getSortOrder);
        List<PostMedia> mediaList = mediaMapper.selectList(wrapper);
        List<PostDetailResponse.MediaInfo> mediaInfoList = mediaList.stream().map(media -> {
            PostDetailResponse.MediaInfo info = new PostDetailResponse.MediaInfo();
            BeanUtils.copyProperties(media, info);
            return info;
        }).collect(Collectors.toList());
        response.setMediaList(mediaInfoList);
        
        // 设置是否已点赞和收藏
        LambdaQueryWrapper<PostLike> likeWrapper = new LambdaQueryWrapper<>();
        likeWrapper.eq(PostLike::getPostId, post.getId());
        likeWrapper.eq(PostLike::getUserId, currentUserId);
        response.setIsLiked(likeMapper.selectCount(likeWrapper) > 0);
        
        LambdaQueryWrapper<PostFavorite> favoriteWrapper = new LambdaQueryWrapper<>();
        favoriteWrapper.eq(PostFavorite::getPostId, post.getId());
        favoriteWrapper.eq(PostFavorite::getUserId, currentUserId);
        response.setIsFavorited(favoriteMapper.selectCount(favoriteWrapper) > 0);
        
        return response;
    }
    
    /**
     * 转换为评论响应
     */
    private CommentResponse convertToCommentResponse(PostComment comment, Long currentUserId) {
        CommentResponse response = new CommentResponse();
        BeanUtils.copyProperties(comment, response);
        
        // 设置作者信息
        User author = userMapper.selectById(comment.getUserId());
        UserInfoResponse authorInfo = new UserInfoResponse();
        BeanUtils.copyProperties(author, authorInfo);
        response.setAuthor(authorInfo);
        
        // 设置是否已点赞
        // TODO: 实现评论点赞功能后添加
        
        // 设置回复列表
        LambdaQueryWrapper<PostComment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PostComment::getParentId, comment.getId());
        wrapper.eq(PostComment::getStatus, 1);
        wrapper.orderByAsc(PostComment::getCreatedAt);
        List<PostComment> replies = commentMapper.selectList(wrapper);
        List<CommentResponse> replyList = replies.stream()
                .map(reply -> convertToCommentResponse(reply, currentUserId))
                .collect(Collectors.toList());
        response.setReplies(replyList);
        
        return response;
    }

    /**
     * 获取用户已互动的帖子ID列表（点赞和收藏的）
     */
    private List<Long> getUserInteractedPostIds(Long userId) {
        List<Long> interactedPostIds = new ArrayList<>();

        // 获取用户点赞的帖子ID
        LambdaQueryWrapper<PostLike> likeWrapper = new LambdaQueryWrapper<>();
        likeWrapper.eq(PostLike::getUserId, userId);
        List<PostLike> likes = likeMapper.selectList(likeWrapper);
        interactedPostIds.addAll(likes.stream()
                .map(PostLike::getPostId)
                .collect(Collectors.toList()));

        // 获取用户收藏的帖子ID
        LambdaQueryWrapper<PostFavorite> favoriteWrapper = new LambdaQueryWrapper<>();
        favoriteWrapper.eq(PostFavorite::getUserId, userId);
        List<PostFavorite> favorites = favoriteMapper.selectList(favoriteWrapper);
        interactedPostIds.addAll(favorites.stream()
                .map(PostFavorite::getPostId)
                .collect(Collectors.toList()));

        // 获取用户浏览过的帖子ID（这里简化处理，只考虑点赞和收藏作为互动依据）
        // 如果需要考虑浏览历史，可以添加浏览记录表

        return interactedPostIds.stream().distinct().collect(Collectors.toList());
    }

    /**
     * 获取热门帖子（当用户没有历史行为时的兜底策略）
     */
    private IPage<PostListResponse> getPopularPosts(Page<PostListResponse> page) {
        LambdaQueryWrapper<CommunityPost> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CommunityPost::getStatus, 1); // 只查询已发布的帖子
        // 按综合热度排序：点赞数 * 2 + 收藏数 * 3 + 浏览数 * 0.5 + 评论数 * 1.5
        wrapper.orderByDesc(CommunityPost::getLikesCount)
               .orderByDesc(CommunityPost::getFavoritesCount)
               .orderByDesc(CommunityPost::getViewsCount)
               .orderByDesc(CommunityPost::getCommentsCount)
               .orderByDesc(CommunityPost::getPublishedAt);

        Page<CommunityPost> postPage = new Page<>(page.getCurrent(), page.getSize());
        IPage<CommunityPost> postIPage = postMapper.selectPage(postPage, wrapper);

        Long currentUserId = StpUtil.getLoginIdAsLong();

        // 转换为响应DTO
        List<PostListResponse> list = postIPage.getRecords().stream()
                .filter(post -> canViewPost(post, currentUserId))
                .map(post -> convertToPostListResponse(post, currentUserId))
                .collect(Collectors.toList());

        Page<PostListResponse> resultPage = new Page<>(postIPage.getCurrent(), postIPage.getSize(), postIPage.getTotal());
        resultPage.setRecords(list);
        return resultPage;
    }

    /**
     * 计算用户对不同内容类型的偏好
     */
    private Map<Integer, Double> calculateUserTypePreferences(List<Long> interactedPostIds) {
        Map<Integer, Double> typePreferences = new HashMap<>();

        if (interactedPostIds.isEmpty()) {
            return typePreferences;
        }

        // 查询用户互动过的帖子
        LambdaQueryWrapper<CommunityPost> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(CommunityPost::getId, interactedPostIds);
        List<CommunityPost> interactedPosts = postMapper.selectList(wrapper);

        // 统计各类内容的互动次数
        Map<Integer, Integer> typeCounts = new HashMap<>();
        for (CommunityPost post : interactedPosts) {
            Integer type = post.getType();
            typeCounts.put(type, typeCounts.getOrDefault(type, 0) + 1);
        }

        // 计算偏好权重（归一化到0-1之间）
        int totalInteractions = interactedPostIds.size();
        for (Map.Entry<Integer, Integer> entry : typeCounts.entrySet()) {
            double preference = (double) entry.getValue() / totalInteractions;
            typePreferences.put(entry.getKey(), preference);
        }

        return typePreferences;
    }

    /**
     * 提取用户偏好的关键词
     */
    private Set<String> extractUserPreferredKeywords(List<Long> interactedPostIds) {
        Set<String> keywords = new HashSet<>();

        if (interactedPostIds.isEmpty()) {
            return keywords;
        }

        // 查询用户互动过的帖子
        LambdaQueryWrapper<CommunityPost> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(CommunityPost::getId, interactedPostIds);
        List<CommunityPost> interactedPosts = postMapper.selectList(wrapper);

        // 提取标题和内容的关键词（简化的关键词提取）
        for (CommunityPost post : interactedPosts) {
            if (post.getTitle() != null) {
                // 简单的分词处理（按空格和中文标点分割）
                String[] titleWords = post.getTitle().split("[\\s\\p{Punct}]+");
                keywords.addAll(Arrays.asList(titleWords));
            }
            if (post.getContent() != null) {
                // 内容关键词提取（限制长度，避免过长内容）
                String content = post.getContent().length() > 200 ?
                    post.getContent().substring(0, 200) : post.getContent();
                String[] contentWords = content.split("[\\s\\p{Punct}]+");
                keywords.addAll(Arrays.asList(contentWords));
            }
        }

        // 过滤掉过短的词和常见的停用词
        keywords = keywords.stream()
                .filter(word -> word.length() >= 2)
                .filter(word -> !isStopWord(word))
                .collect(Collectors.toSet());

        return keywords;
    }

    /**
     * 计算推荐分数并排序
     */
    private List<CommunityPost> calculateRecommendationScores(
            List<CommunityPost> posts,
            Map<Integer, Double> typePreferences,
            Set<String> preferredKeywords,
            Long currentUserId) {

        // 为每个帖子计算推荐分数
        List<PostScore> postScores = new ArrayList<>();

        for (CommunityPost post : posts) {
            double score = 0.0;

            // 1. 内容类型匹配度（权重：0.4）
            if (typePreferences.containsKey(post.getType())) {
                score += typePreferences.get(post.getType()) * 0.4;
            }

            // 2. 关键词匹配度（权重：0.3）
            double keywordScore = calculateKeywordMatchScore(post, preferredKeywords);
            score += keywordScore * 0.3;

            // 3. 内容热度（权重：0.2）
            double popularityScore = calculatePopularityScore(post);
            score += popularityScore * 0.2;

            // 4. 时间衰减因子（权重：0.1）
            double timeScore = calculateTimeDecayScore(post.getPublishedAt());
            score += timeScore * 0.1;

            postScores.add(new PostScore(post, score));
        }

        // 按分数降序排序
        postScores.sort((a, b) -> Double.compare(b.score, a.score));

        return postScores.stream()
                .map(postScore -> postScore.post)
                .collect(Collectors.toList());
    }

    /**
     * 计算关键词匹配分数
     */
    private double calculateKeywordMatchScore(CommunityPost post, Set<String> preferredKeywords) {
        if (preferredKeywords.isEmpty()) {
            return 0.0;
        }

        Set<String> postWords = new HashSet<>();
        if (post.getTitle() != null) {
            String[] titleWords = post.getTitle().split("[\\s\\p{Punct}]+");
            postWords.addAll(Arrays.asList(titleWords));
        }
        if (post.getContent() != null) {
            String content = post.getContent().length() > 200 ?
                post.getContent().substring(0, 200) : post.getContent();
            String[] contentWords = content.split("[\\s\\p{Punct}]+");
            postWords.addAll(Arrays.asList(contentWords));
        }

        // 过滤词
        postWords = postWords.stream()
                .filter(word -> word.length() >= 2)
                .filter(word -> !isStopWord(word))
                .collect(Collectors.toSet());

        // 计算匹配的关键词数量
        long matchCount = postWords.stream()
                .filter(preferredKeywords::contains)
                .count();

        return matchCount > 0 ? Math.min((double) matchCount / preferredKeywords.size(), 1.0) : 0.0;
    }

    /**
     * 计算内容热度分数（归一化到0-1）
     */
    private double calculatePopularityScore(CommunityPost post) {
        // 综合热度计算：点赞 * 2 + 收藏 * 3 + 浏览 * 0.5 + 评论 * 1.5
        double rawScore = (post.getLikesCount() * 2.0) +
                          (post.getFavoritesCount() * 3.0) +
                          (post.getViewsCount() * 0.5) +
                          (post.getCommentsCount() * 1.5);

        // 使用对数函数避免极值影响，归一化到0-1范围
        return Math.min(Math.log(rawScore + 1) / Math.log(1000), 1.0);
    }

    /**
     * 计算时间衰减分数（越新的内容分数越高）
     */
    private double calculateTimeDecayScore(LocalDateTime publishedAt) {
        if (publishedAt == null) {
            return 0.0;
        }

        // 计算发布至今的天数
        long daysSincePublished = java.time.Duration.between(publishedAt, LocalDateTime.now()).toDays();

        // 时间衰减函数：新内容满分，7天内线性衰减，超过7天按固定衰减
        if (daysSincePublished <= 0) {
            return 1.0;
        } else if (daysSincePublished <= 7) {
            return 1.0 - (daysSincePublished / 7.0) * 0.3; // 7天内衰减30%
        } else {
            return Math.max(0.1, Math.exp(-daysSincePublished / 30.0)); // 指数衰减，最低0.1
        }
    }

    /**
     * 判断是否为停用词
     */
    private boolean isStopWord(String word) {
        Set<String> stopWords = new HashSet<>(Arrays.asList(
            "的", "了", "和", "是", "就", "都", "而", "及", "与", "着", "之", "用", "于",
            "在", "我", "你", "他", "她", "它", "我们", "你们", "他们", "她们", "它们",
            "这", "那", "这里", "那里", "哪里", "什么", "怎么", "为什么", "怎么样",
            "the", "a", "an", "and", "or", "but", "in", "on", "at", "to", "for", "of", "with", "by"
        ));
        return stopWords.contains(word.toLowerCase());
    }

    /**
     * 帖子评分内部类
     */
    private static class PostScore {
        CommunityPost post;
        double score;

        PostScore(CommunityPost post, double score) {
            this.post = post;
            this.score = score;
        }
    }
}


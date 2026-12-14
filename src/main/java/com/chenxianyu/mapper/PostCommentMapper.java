package com.chenxianyu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenxianyu.entity.PostComment;
import org.apache.ibatis.annotations.Mapper;

/**
 * 帖子评论Mapper
 */
@Mapper
public interface PostCommentMapper extends BaseMapper<PostComment> {
}


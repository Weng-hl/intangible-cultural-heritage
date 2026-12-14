package com.chenxianyu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenxianyu.entity.PostLike;
import org.apache.ibatis.annotations.Mapper;

/**
 * 帖子点赞Mapper
 */
@Mapper
public interface PostLikeMapper extends BaseMapper<PostLike> {
}


package com.chenxianyu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenxianyu.entity.PostFavorite;
import org.apache.ibatis.annotations.Mapper;

/**
 * 帖子收藏Mapper
 */
@Mapper
public interface PostFavoriteMapper extends BaseMapper<PostFavorite> {
}


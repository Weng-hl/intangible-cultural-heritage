package com.chenxianyu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenxianyu.entity.User;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户Mapper
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
}


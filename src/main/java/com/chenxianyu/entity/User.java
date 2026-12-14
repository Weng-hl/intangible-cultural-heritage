package com.chenxianyu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户实体
 */
@Data
@TableName("users")
public class User {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private String phone;
    private String password;
    private String avatar;
    private Integer gender; // 0-未知，1-男，2-女
    private String region;
    private String signature;
    private String role; // user-普通用户，admin-管理员
    private Integer level;
    private Integer fansCount;
    private Integer followCount;
    private Integer continuousSignDays;
    private LocalDateTime lastSignTime;
    private Integer status; // 0-禁用，1-正常
    private String wechatOpenid;
    private String wechatUnionid;
    private String wechatNickname;
    private String wechatAvatar;
    private Integer loginType; // 1-手机号密码，2-微信登录
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}


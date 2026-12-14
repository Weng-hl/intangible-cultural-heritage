package com.chenxianyu.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenxianyu.common.exception.BusinessException;
import com.chenxianyu.common.result.Result;
import com.chenxianyu.common.result.ResultCode;
import com.chenxianyu.common.utils.PasswordUtil;
import com.chenxianyu.dto.response.UserInfoResponse;
import com.chenxianyu.entity.User;
import com.chenxianyu.mapper.UserMapper;
import jakarta.validation.Valid;
import org.springframework.beans.BeanUtils;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 管理员用户管理控制器
 */
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final UserMapper userMapper;

    public AdminUserController(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    /**
     * 分页查询用户列表
     */
    @GetMapping
    public Result<IPage<UserInfoResponse>> getUsers(
            @RequestParam(defaultValue = "1") Long current,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Integer status) {
        Page<User> page = new Page<>(current, size);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();

        if (username != null && !username.isEmpty()) {
            wrapper.like(User::getUsername, username);
        }
        if (phone != null && !phone.isEmpty()) {
            wrapper.like(User::getPhone, phone);
        }
        if (role != null && !role.isEmpty()) {
            wrapper.eq(User::getRole, role);
        }
        if (status != null) {
            wrapper.eq(User::getStatus, status);
        }

        wrapper.orderByDesc(User::getCreatedAt);
        IPage<User> userPage = userMapper.selectPage(page, wrapper);

        // 转换为响应DTO
        Page<UserInfoResponse> resultPage = new Page<>(userPage.getCurrent(), userPage.getSize(), userPage.getTotal());
        resultPage.setRecords(userPage.getRecords().stream().map(user -> {
            UserInfoResponse response = new UserInfoResponse();
            BeanUtils.copyProperties(user, response);
            return response;
        }).toList());

        return Result.success(resultPage);
    }

    /**
     * 获取用户详情
     */
    @GetMapping("/{id}")
    public Result<UserInfoResponse> getUserDetail(@PathVariable Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        UserInfoResponse response = new UserInfoResponse();
        BeanUtils.copyProperties(user, response);
        return Result.success(response);
    }

    /**
     * 创建用户
     */
    @PostMapping
    @Transactional
    public Result<UserInfoResponse> createUser(@Valid @RequestBody Map<String, Object> request) {
        String phone = (String) request.get("phone");
        String password = (String) request.get("password");
        String username = (String) request.get("username");
        String role = (String) request.getOrDefault("role", "user");

        // 检查手机号是否已注册
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getPhone, phone);
        if (userMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(ResultCode.PHONE_ALREADY_EXISTS);
        }

        // 检查用户名是否已存在
        if (username != null && !username.isEmpty()) {
            wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(User::getUsername, username);
            if (userMapper.selectCount(wrapper) > 0) {
                throw new BusinessException(ResultCode.USERNAME_ALREADY_EXISTS);
            }
        }

        // 创建用户
        User user = new User();
        user.setPhone(phone);
        user.setPassword(PasswordUtil.encode(password));
        user.setUsername(username);
        user.setRole(role);
        user.setLevel(1);
        user.setFansCount(0);
        user.setFollowCount(0);
        user.setContinuousSignDays(0);
        user.setStatus(1);
        user.setLoginType(1);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        if (request.containsKey("avatar")) {
            String avatar = (String) request.get("avatar");
            user.setAvatar(avatar);
        }

        userMapper.insert(user);

        UserInfoResponse response = new UserInfoResponse();
        BeanUtils.copyProperties(user, response);
        return Result.success(response);
    }

    /**
     * 更新用户信息
     */
    @PutMapping("/{id}")
    @Transactional
    public Result<UserInfoResponse> updateUser(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        if (request.containsKey("username")) {
            String username = (String) request.get("username");
            if (username != null && !username.equals(user.getUsername())) {
                LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
                wrapper.eq(User::getUsername, username);
                wrapper.ne(User::getId, id);
                if (userMapper.selectCount(wrapper) > 0) {
                    throw new BusinessException(ResultCode.USERNAME_ALREADY_EXISTS);
                }
                user.setUsername(username);
            }
        }

        if (request.containsKey("role")) {
            user.setRole((String) request.get("role"));
        }

        if (request.containsKey("status")) {
            Object statusObj = request.get("status");
            if (statusObj instanceof Integer) {
                user.setStatus((Integer) statusObj);
            } else if (statusObj instanceof String) {
                user.setStatus(Integer.parseInt((String) statusObj));
            }
        }

        if (request.containsKey("password")) {
            String password = (String) request.get("password");
            if (password != null && !password.isEmpty()) {
                user.setPassword(PasswordUtil.encode(password));
            }
        }

        if (request.containsKey("avatar")) {
            String avatar = (String) request.get("avatar");
            user.setAvatar(avatar);
        }

        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);

        UserInfoResponse response = new UserInfoResponse();
        BeanUtils.copyProperties(user, response);
        return Result.success(response);
    }

    /**
     * 删除用户（逻辑删除，设置为禁用状态）
     */
    @DeleteMapping("/{id}")
    @Transactional
    public Result<?> deleteUser(@PathVariable Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        user.setStatus(0);
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);

        return Result.success("删除成功");
    }
}


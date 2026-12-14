package com.chenxianyu.common.result;

/**
 * 响应码枚举
 */
public enum ResultCode {
    SUCCESS(200, "success"),
    BAD_REQUEST(400, "参数错误"),
    UNAUTHORIZED(401, "未登录"),
    FORBIDDEN(403, "无权限"),
    NOT_FOUND(404, "资源不存在"),
    METHOD_NOT_ALLOWED(405, "请求方法不允许"),
    CONFLICT(409, "资源冲突"),
    INTERNAL_ERROR(500, "服务器内部错误"),
    
    // 业务错误码
    USER_NOT_FOUND(1001, "用户不存在"),
    USER_ALREADY_EXISTS(1002, "用户已存在"),
    PHONE_ALREADY_EXISTS(1003, "手机号已被注册"),
    USERNAME_ALREADY_EXISTS(1004, "用户名已被使用"),
    PASSWORD_ERROR(1005, "密码错误"),
    PHONE_NOT_FOUND(1006, "手机号不存在"),
    VERIFY_CODE_ERROR(1007, "验证码错误"),
    VERIFY_CODE_EXPIRED(1008, "验证码已过期"),
    
    POST_NOT_FOUND(2001, "帖子不存在"),
    POST_ALREADY_LIKED(2002, "已点赞"),
    POST_NOT_LIKED(2003, "未点赞"),
    POST_ALREADY_FAVORITED(2004, "已收藏"),
    POST_NOT_FAVORITED(2005, "未收藏"),
    COMMENT_NOT_FOUND(2006, "评论不存在"),
    
    PROJECT_NOT_FOUND(3001, "项目不存在"),
    PROJECT_ALREADY_FAVORITED(3002, "已收藏"),
    PROJECT_NOT_FAVORITED(3003, "未收藏"),
    
    LEARNING_CONTENT_NOT_FOUND(4001, "学习内容不存在"),
    LEARNING_CONTENT_ALREADY_FAVORITED(4002, "已收藏"),
    LEARNING_CONTENT_NOT_FAVORITED(4003, "未收藏"),
    
    FILE_UPLOAD_FAILED(5001, "文件上传失败"),
    FILE_TYPE_NOT_SUPPORTED(5002, "不支持的文件类型"),
    FILE_SIZE_EXCEEDED(5003, "文件大小超出限制"),
    
    WECHAT_LOGIN_FAILED(6001, "微信登录失败"),
    WECHAT_CODE_INVALID(6002, "微信code无效");
    
    private final int code;
    private final String message;
    
    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
    
    public int getCode() {
        return code;
    }
    
    public String getMessage() {
        return message;
    }
}


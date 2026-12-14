package com.chenxianyu.common.exception;

import com.chenxianyu.common.result.ResultCode;
import lombok.Getter;

/**
 * 业务异常
 */
@Getter
public class BusinessException extends RuntimeException {
    private final ResultCode resultCode;
    
    public BusinessException(ResultCode resultCode) {
        super(resultCode.getMessage());
        this.resultCode = resultCode;
    }
    
    public BusinessException(ResultCode resultCode, String message) {
        super(message);
        this.resultCode = resultCode;
    }
    
    public BusinessException(String message) {
        super(message);
        this.resultCode = ResultCode.INTERNAL_ERROR;
    }
    
    public BusinessException(int code, String message) {
        super(message);
        this.resultCode = ResultCode.INTERNAL_ERROR;
        // 注意：这里无法直接设置code，因为ResultCode是枚举
        // 如果需要自定义code，应该使用上面的构造函数传入ResultCode
    }
}


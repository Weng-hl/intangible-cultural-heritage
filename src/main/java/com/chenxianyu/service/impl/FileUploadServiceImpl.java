package com.chenxianyu.service.impl;

import com.chenxianyu.common.exception.BusinessException;
import com.chenxianyu.common.result.ResultCode;
import com.chenxianyu.common.utils.FileUploadUtil;
import com.chenxianyu.service.FileUploadService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.List;

/**
 * 文件上传服务实现
 */
@Slf4j
@Service
public class FileUploadServiceImpl implements FileUploadService {
    
    private final FileUploadUtil fileUploadUtil;
    
    // 允许的图片类型
    private static final List<String> IMAGE_TYPES = Arrays.asList("image/jpeg", "image/png", "image/gif", "image/webp");
    // 允许的视频类型
    private static final List<String> VIDEO_TYPES = Arrays.asList("video/mp4", "video/avi", "video/mov", "video/wmv");
    // 允许的音频类型
    private static final List<String> AUDIO_TYPES = Arrays.asList("audio/mpeg", "audio/mp3", "audio/wav", "audio/aac");
    
    // 文件大小限制（字节）
    private static final long MAX_IMAGE_SIZE = 10 * 1024 * 1024; // 10MB
    private static final long MAX_VIDEO_SIZE = 50 * 1024 * 1024; // 50MB
    private static final long MAX_AUDIO_SIZE = 20 * 1024 * 1024; // 20MB
    
    public FileUploadServiceImpl(FileUploadUtil fileUploadUtil) {
        this.fileUploadUtil = fileUploadUtil;
    }
    
    @Override
    public String uploadImage(MultipartFile file) {
        validateFile(file, IMAGE_TYPES, MAX_IMAGE_SIZE, "图片");
        return fileUploadUtil.uploadFile(file, "image");
    }
    
    @Override
    public String uploadVideo(MultipartFile file) {
        validateFile(file, VIDEO_TYPES, MAX_VIDEO_SIZE, "视频");
        return fileUploadUtil.uploadFile(file, "video");
    }
    
    @Override
    public String uploadAudio(MultipartFile file) {
        validateFile(file, AUDIO_TYPES, MAX_AUDIO_SIZE, "音频");
        return fileUploadUtil.uploadFile(file, "audio");
    }
    
    /**
     * 验证文件
     */
    private void validateFile(MultipartFile file, List<String> allowedTypes, long maxSize, String fileTypeName) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), fileTypeName + "文件不能为空");
        }
        
        String contentType = file.getContentType();
        if (contentType == null || !allowedTypes.contains(contentType)) {
            throw new BusinessException(ResultCode.FILE_TYPE_NOT_SUPPORTED);
        }
        
        if (file.getSize() > maxSize) {
            throw new BusinessException(ResultCode.FILE_SIZE_EXCEEDED);
        }
    }
}


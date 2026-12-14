package com.chenxianyu.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * 文件上传服务接口
 */
public interface FileUploadService {
    /**
     * 上传图片
     */
    String uploadImage(MultipartFile file);
    
    /**
     * 上传视频
     */
    String uploadVideo(MultipartFile file);
    
    /**
     * 上传音频
     */
    String uploadAudio(MultipartFile file);
}


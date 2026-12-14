package com.chenxianyu.common.utils;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.model.PutObjectRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * 文件上传工具类（阿里云OSS）
 */
@Slf4j
@Component
public class FileUploadUtil {
    
    @Value("${aliyun.oss.endpoint}")
    private String endpoint;
    
    @Value("${aliyun.oss.access-key-id}")
    private String accessKeyId;
    
    @Value("${aliyun.oss.access-key-secret}")
    private String accessKeySecret;
    
    @Value("${aliyun.oss.bucket-name}")
    private String bucketName;
    
    @Value("${aliyun.oss.upload-dir:images/}")
    private String uploadDir;
    
    @Value("${aliyun.oss.custom-domain:}")
    private String customDomain;
    
    /**
     * 上传文件到OSS
     * @param file 文件
     * @param fileType 文件类型：image/video/audio
     * @return 文件URL
     */
    public String uploadFile(MultipartFile file, String fileType) {
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("文件不能为空");
        }
        
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            throw new RuntimeException("文件名不能为空");
        }
        
        // 生成唯一文件名
        String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        String fileName = uploadDir + fileType + "/" + 
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd")) + "/" +
                UUID.randomUUID().toString() + extension;
        
        OSS ossClient = null;
        try {
            ossClient = new OSSClientBuilder().build(endpoint, accessKeyId, accessKeySecret);
            
            InputStream inputStream = file.getInputStream();
            PutObjectRequest putObjectRequest = new PutObjectRequest(bucketName, fileName, inputStream);
            ossClient.putObject(putObjectRequest);
            
            // 返回文件URL
            if (customDomain != null && !customDomain.isEmpty()) {
                return customDomain + "/" + fileName;
            } else {
                return "https://" + bucketName + "." + endpoint + "/" + fileName;
            }
        } catch (Exception e) {
            log.error("文件上传失败", e);
            throw new RuntimeException("文件上传失败: " + e.getMessage());
        } finally {
            if (ossClient != null) {
                ossClient.shutdown();
            }
        }
    }
    
    /**
     * 删除OSS文件
     */
    public void deleteFile(String fileUrl) {
        if (fileUrl == null || fileUrl.isEmpty()) {
            return;
        }
        
        OSS ossClient = null;
        try {
            ossClient = new OSSClientBuilder().build(endpoint, accessKeyId, accessKeySecret);
            
            // 从URL中提取文件路径
            String fileName = fileUrl;
            if (fileUrl.contains(bucketName + "." + endpoint)) {
                fileName = fileUrl.substring(fileUrl.indexOf(bucketName + "." + endpoint) + bucketName.length() + endpoint.length() + 2);
            } else if (fileUrl.contains(customDomain)) {
                fileName = fileUrl.substring(fileUrl.indexOf(customDomain) + customDomain.length() + 1);
            }
            
            ossClient.deleteObject(bucketName, fileName);
        } catch (Exception e) {
            log.error("文件删除失败", e);
        } finally {
            if (ossClient != null) {
                ossClient.shutdown();
            }
        }
    }
}


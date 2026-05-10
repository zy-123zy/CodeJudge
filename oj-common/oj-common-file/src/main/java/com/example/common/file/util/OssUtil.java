package com.example.common.file.util;

import com.aliyun.oss.OSS;
import com.aliyun.oss.model.GetObjectRequest;
import com.aliyun.oss.model.PutObjectRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.util.Date;

/**
 * 阿里云 OSS 工具类：上传/下载/删除/签名 URL（仅在配置了 OSS 时生效）
 */
@Component
@ConditionalOnProperty(name = "aliyun.oss.endpoint")
public class OssUtil {

    private static final Logger log = LoggerFactory.getLogger(OssUtil.class);

    @Autowired
    private OSS ossClient;

    @Autowired
    private com.example.common.file.config.OssConfig ossConfig;

    /** 默认签名 URL 有效期：1 小时（毫秒） */
    private static final long DEFAULT_EXPIRATION = 60 * 60 * 1000L;

    /**
     * 上传文件（通过 InputStream）
     *
     * @param objectName  OSS 对象路径（如 avatars/user_001.jpg）
     * @param inputStream 文件输入流
     * @return 文件访问 URL
     */
    public String upload(String objectName, InputStream inputStream) {
        PutObjectRequest request = new PutObjectRequest(ossConfig.getBucketName(), objectName, inputStream);
        ossClient.putObject(request);
        log.info("OSS 上传成功: {}", objectName);
        return generateUrl(objectName);
    }

    /**
     * 上传本地文件
     *
     * @param objectName OSS 对象路径
     * @param file       本地文件
     * @return 文件访问 URL
     */
    public String uploadFile(String objectName, File file) {
        PutObjectRequest request = new PutObjectRequest(ossConfig.getBucketName(), objectName, file);
        ossClient.putObject(request);
        log.info("OSS 上传成功: {}", objectName);
        return generateUrl(objectName);
    }

    /**
     * 下载文件到本地
     *
     * @param objectName OSS 对象路径
     * @param localFile  本地目标文件
     */
    public void download(String objectName, File localFile) {
        GetObjectRequest request = new GetObjectRequest(ossConfig.getBucketName(), objectName);
        ossClient.getObject(request, localFile);
        log.info("OSS 下载成功: {} -> {}", objectName, localFile.getAbsolutePath());
    }

    /**
     * 删除文件
     *
     * @param objectName OSS 对象路径
     */
    public void delete(String objectName) {
        ossClient.deleteObject(ossConfig.getBucketName(), objectName);
        log.info("OSS 删除成功: {}", objectName);
    }

    /**
     * 生成签名 URL（默认 1 小时有效期）
     *
     * @param objectName OSS 对象路径
     * @return 带签名的临时访问 URL
     */
    public String generatePresignedUrl(String objectName) {
        return generatePresignedUrl(objectName, DEFAULT_EXPIRATION);
    }

    /**
     * 生成签名 URL（自定义有效期）
     *
     * @param objectName OSS 对象路径
     * @param expiration 有效期（毫秒）
     * @return 带签名的临时访问 URL
     */
    public String generatePresignedUrl(String objectName, long expiration) {
        Date expirationDate = new Date(System.currentTimeMillis() + expiration);
        URL url = ossClient.generatePresignedUrl(ossConfig.getBucketName(), objectName, expirationDate);
        log.debug("生成 OSS 签名 URL: {} -> {}", objectName, url.toString());
        return url.toString();
    }

    /**
     * 生成公开访问 URL（不带签名）
     */
    public String generateUrl(String objectName) {
        return String.format("https://%s.%s/%s",
                ossConfig.getBucketName(), ossConfig.getEndpoint(), objectName);
    }
}

package com.example.common.file.config;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 阿里云 OSS 配置（仅在配置了 aliyun.oss.endpoint 时生效）
 */
@Configuration
@ConditionalOnProperty(name = "aliyun.oss.endpoint")
public class OssConfig {

    private static final Logger log = LoggerFactory.getLogger(OssConfig.class);

    @Value("${aliyun.oss.endpoint}")
    private String endpoint;

    @Value("${aliyun.oss.access-key-id}")
    private String accessKeyId;

    @Value("${aliyun.oss.access-key-secret}")
    private String accessKeySecret;

    @Value("${aliyun.oss.bucket-name}")
    private String bucketName;

    /**
     * 创建 OSS Client Bean（应用关闭时自动 shutdown）
     */
    @Bean(destroyMethod = "shutdown")
    public OSS ossClient() {
        OSS ossClient = new OSSClientBuilder().build(endpoint, accessKeyId, accessKeySecret);
        log.info("OSS Client created, endpoint={}, bucket={}", endpoint, bucketName);
        return ossClient;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public String getBucketName() {
        return bucketName;
    }
}

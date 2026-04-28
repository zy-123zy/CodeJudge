package com.example.common.file.util;

import com.aliyun.oss.OSS;
import com.aliyun.oss.model.PutObjectRequest;
import com.example.common.file.config.OssConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * OSS 工具类单元测试（mock OSS 客户端）
 */
class OssUtilTest {

    private OssUtil ossUtil;
    private OSS ossClient;
    private OssConfig ossConfig;

    @BeforeEach
    void setUp() {
        ossClient = mock(OSS.class);
        ossConfig = mock(OssConfig.class);
        when(ossConfig.getBucketName()).thenReturn("h-oj-bucket");
        when(ossConfig.getEndpoint()).thenReturn("oss-cn-hangzhou.aliyuncs.com");

        ossUtil = new OssUtil();
        // Inject mocks via reflection or field access
        injectField(ossUtil, "ossClient", ossClient);
        injectField(ossUtil, "ossConfig", ossConfig);
    }

    @Test
    void testUploadWithInputStream() {
        InputStream inputStream = new ByteArrayInputStream("test data".getBytes());
        String result = ossUtil.upload("avatars/user_001.jpg", inputStream);

        verify(ossClient).putObject(any(PutObjectRequest.class));
        assertNotNull(result);
        assertTrue(result.contains("h-oj-bucket"));
        assertTrue(result.contains("avatars/user_001.jpg"));
    }

    @Test
    void testUploadFile() {
        File mockFile = mock(File.class);
        when(mockFile.getAbsolutePath()).thenReturn("/tmp/test.txt");

        String result = ossUtil.uploadFile("files/test.txt", mockFile);

        verify(ossClient).putObject(any(PutObjectRequest.class));
        assertNotNull(result);
        assertTrue(result.contains("files/test.txt"));
    }

    @Test
    void testDelete() {
        ossUtil.delete("avatars/user_001.jpg");

        verify(ossClient).deleteObject(any());
    }

    @Test
    void testGenerateUrl() {
        String url = ossUtil.generateUrl("avatars/user_001.jpg");

        assertEquals("https://h-oj-bucket.oss-cn-hangzhou.aliyuncs.com/avatars/user_001.jpg", url);
    }

    @Test
    void testUploadReturnsCorrectUrlFormat() {
        InputStream inputStream = new ByteArrayInputStream("data".getBytes());
        String url = ossUtil.upload("images/photo.png", inputStream);

        assertEquals("https://h-oj-bucket.oss-cn-hangzhou.aliyuncs.com/images/photo.png", url);
    }

    @Test
    void testUploadToNestedPath() {
        InputStream inputStream = new ByteArrayInputStream("data".getBytes());
        String url = ossUtil.upload("problem/1001/test-cases/case1.in", inputStream);

        assertTrue(url.contains("problem/1001/test-cases/case1.in"));
        verify(ossClient).putObject(any(PutObjectRequest.class));
    }

    @Test
    void testPutObjectRequestHasCorrectBucket() {
        InputStream inputStream = new ByteArrayInputStream("data".getBytes());
        ArgumentCaptor<PutObjectRequest> captor = ArgumentCaptor.forClass(PutObjectRequest.class);

        ossUtil.upload("test.txt", inputStream);

        verify(ossClient).putObject(captor.capture());
        assertEquals("h-oj-bucket", captor.getValue().getBucketName());
        assertEquals("test.txt", captor.getValue().getKey());
    }

    // --- reflection helper ---

    private void injectField(Object target, String fieldName, Object value) {
        try {
            java.lang.reflect.Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException("Failed to inject field " + fieldName, e);
        }
    }
}

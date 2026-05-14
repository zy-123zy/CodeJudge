package com.example.common.core.exception;

import com.example.common.core.result.R;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 异常处理器 + 业务异常单元测试
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void testBusinessExceptionWithCodeAndMessage() {
        BusinessException ex = new BusinessException(404, "资源未找到");
        assertEquals(404, ex.getCode());
        assertEquals("资源未找到", ex.getMessage());
    }

    @Test
    void testBusinessExceptionWithMessageOnly() {
        BusinessException ex = new BusinessException("操作失败");
        assertEquals(500, ex.getCode());
        assertEquals("操作失败", ex.getMessage());
    }

    @Test
    void testHandleBusinessException() {
        BusinessException ex = new BusinessException(409, "用户名已存在");
        ResponseEntity<R<?>> response = handler.handleBusinessException(ex);
        R<?> result = response.getBody();

        assertEquals(409, response.getStatusCode().value());
        assertEquals(409, result.getCode());
        assertEquals("用户名已存在", result.getMessage());
        assertNull(result.getData());
    }

    @Test
    void testHandleMethodArgumentNotValidException() {
        // 构造一个 MethodArgumentNotValidException
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(
                new Object(), "target");
        bindingResult.addError(new FieldError("target", "username", "用户名不能为空"));
        bindingResult.addError(new FieldError("target", "password", "密码长度至少6位"));

        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(null, bindingResult);

        R<?> result = handler.handleValidation(ex);

        assertEquals(400, result.getCode());
        assertTrue(result.getMessage().contains("用户名不能为空"));
        assertTrue(result.getMessage().contains("密码长度至少6位"));
        assertNull(result.getData());
    }

    @Test
    void testHandleMethodArgumentNotValidExceptionSingleField() {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(
                new Object(), "target");
        bindingResult.addError(new FieldError("target", "email", "邮箱格式不正确"));

        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(null, bindingResult);

        R<?> result = handler.handleValidation(ex);

        assertEquals(400, result.getCode());
        assertEquals("邮箱格式不正确", result.getMessage());
    }

    @Test
    void testHandleAuthenticationException() {
        AuthenticationException ex = new AuthenticationException("Token已过期") {};
        R<?> result = handler.handleAuthenticationException(ex);

        assertEquals(401, result.getCode());
        assertEquals("未授权", result.getMessage());
        assertNull(result.getData());
    }

    @Test
    void testHandleGenericException() {
        Exception ex = new RuntimeException("数据库连接失败");
        R<?> result = handler.handleException(ex);

        assertEquals(500, result.getCode());
        assertEquals("系统内部错误", result.getMessage());
        assertNull(result.getData());
    }

    @Test
    void testHandleNullPointerException() {
        Exception ex = new NullPointerException("Cannot invoke method on null");
        R<?> result = handler.handleException(ex);

        assertEquals(500, result.getCode());
        assertEquals("系统内部错误", result.getMessage());
    }

    @Test
    void testBusinessExceptionInheritsRuntimeException() {
        BusinessException ex = new BusinessException("test");
        assertTrue(ex instanceof RuntimeException);
    }

    @Test
    void testBusinessExceptionGetCode() {
        BusinessException ex = new BusinessException(1001, "自定义错误");
        assertEquals(1001, ex.getCode());
    }
}

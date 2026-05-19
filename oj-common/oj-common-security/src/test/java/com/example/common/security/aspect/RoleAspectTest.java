package com.example.common.security.aspect;

import com.example.common.core.exception.BusinessException;
import com.example.common.security.annotation.RequireRole;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.lang.reflect.Method;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * 角色校验 AOP 切面单元测试
 */
class RoleAspectTest {

    private RoleAspect roleAspect;

    @BeforeEach
    void setUp() {
        roleAspect = new RoleAspect();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void testAdminAccessAdminApi() throws Throwable {
        setAuthentication("1001", "admin");

        ProceedingJoinPoint joinPoint = mockJoinPoint("adminMethod");
        RequireRole annotation = createRequireRole("admin");

        Object result = roleAspect.checkRole(joinPoint, annotation);

        verify(joinPoint).proceed();
        assertNull(result); // mock returns null
    }

    @Test
    void testUserAccessAdminApiThrowsForbidden() throws Throwable {
        setAuthentication("1002", "user");

        ProceedingJoinPoint joinPoint = mockJoinPoint("adminMethod");
        RequireRole annotation = createRequireRole("admin");

        BusinessException ex = assertThrows(BusinessException.class, () ->
                roleAspect.checkRole(joinPoint, annotation));

        assertEquals(403, ex.getCode());
        assertEquals("无权限", ex.getMessage());
        verify(joinPoint, never()).proceed();
    }

    @Test
    void testUserAccessUserApi() throws Throwable {
        setAuthentication("1003", "user");

        ProceedingJoinPoint joinPoint = mockJoinPoint("userMethod");
        RequireRole annotation = createRequireRole("user");

        roleAspect.checkRole(joinPoint, annotation);

        verify(joinPoint).proceed();
    }

    @Test
    void testNoAuthenticationThrowsUnauthorized() throws Throwable {
        ProceedingJoinPoint joinPoint = mockJoinPoint("someMethod");
        RequireRole annotation = createRequireRole("user");

        BusinessException ex = assertThrows(BusinessException.class, () ->
                roleAspect.checkRole(joinPoint, annotation));

        assertEquals(401, ex.getCode());
        assertEquals("未授权", ex.getMessage());
        verify(joinPoint, never()).proceed();
    }

    @Test
    void testAdminAccessUserApi() throws Throwable {
        setAuthentication("1004", "admin");

        ProceedingJoinPoint joinPoint = mockJoinPoint("userMethod");
        RequireRole annotation = createRequireRole("user");

        roleAspect.checkRole(joinPoint, annotation);

        verify(joinPoint).proceed();
    }

    @Test
    void testJoinPointProceedsOnSuccess() throws Throwable {
        setAuthentication("1005", "user");

        ProceedingJoinPoint joinPoint = mockJoinPoint("getData");
        when(joinPoint.proceed()).thenReturn("result-data");
        RequireRole annotation = createRequireRole("user");

        Object result = roleAspect.checkRole(joinPoint, annotation);

        assertEquals("result-data", result);
        verify(joinPoint).proceed();
    }

    // --- helper methods ---

    private void setAuthentication(String userId, String role) {
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        userId, null,
                        Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + role)));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private ProceedingJoinPoint mockJoinPoint(String methodName) throws NoSuchMethodException {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        Method method = TestController.class.getMethod(methodName);
        when(signature.getMethod()).thenReturn(method);
        when(joinPoint.getSignature()).thenReturn(signature);
        return joinPoint;
    }

    private RequireRole createRequireRole(String role) {
        RequireRole annotation = mock(RequireRole.class);
        when(annotation.value()).thenReturn(role);
        return annotation;
    }

    // Dummy class for method signature
    static class TestController {
        public void adminMethod() {}
        public void userMethod() {}
        public String getData() { return null; }
        public void someMethod() {}
    }
}

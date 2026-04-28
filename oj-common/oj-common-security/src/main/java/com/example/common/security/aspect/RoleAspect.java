package com.example.common.security.aspect;

import com.example.common.core.exception.BusinessException;
import com.example.common.security.annotation.RequireRole;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * 角色校验 AOP 切面：拦截 @RequireRole 注解，校验当前用户角色
 */
@Aspect
@Component
public class RoleAspect {

    private static final Logger log = LoggerFactory.getLogger(RoleAspect.class);

    @Around("@annotation(requireRole)")
    public Object checkRole(ProceedingJoinPoint joinPoint, RequireRole requireRole) throws Throwable {
        String requiredRole = requireRole.value();

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            log.warn("未登录用户尝试访问需要角色 [{}] 的接口: {}",
                    requiredRole, getMethodName(joinPoint));
            throw new BusinessException(401, "未授权");
        }

        boolean hasRole = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(auth -> auth.equals("ROLE_" + requiredRole));

        if (!hasRole) {
            log.warn("用户角色不匹配，需要 [{}]，实际权限: {}，接口: {}",
                    requiredRole, authentication.getAuthorities(), getMethodName(joinPoint));
            throw new BusinessException(403, "无权限");
        }

        return joinPoint.proceed();
    }

    private String getMethodName(ProceedingJoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        return signature.getMethod().getName();
    }
}

package com.example.api.config;

import com.example.common.core.constant.Constants;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * Feign 内部调用鉴权配置
 * <p>
 * 为所有 Feign 请求注入 X-Internal-Token 请求头，
 * 供 oj-system 的 InternalTokenFilter 校验并授予 ROLE_INTERNAL。
 * <p>
 * 通过 @FeignClient(configuration = InternalFeignConfig.class) 显式引用，
 * 不依赖全局 RequestInterceptor 注册，确保 token 一定被注入。
 */
@Configuration
public class InternalFeignConfig {

    private static final Logger log = LoggerFactory.getLogger(InternalFeignConfig.class);

    private final Environment environment;

    public InternalFeignConfig(Environment environment) {
        this.environment = environment;
    }

    /**
     * 注入内部鉴权 Token 到每个 Feign 请求头
     */
    @Bean
    public RequestInterceptor internalTokenInterceptor() {
        return new RequestInterceptor() {
            @Override
            public void apply(RequestTemplate template) {
                String token = environment.getProperty("oj.security.internal-token", "hoj-internal-secret-token");
                log.warn("[Feign] Internal token value from Environment: {}", token);
                if (token != null && !token.isEmpty()) {
                    template.header(Constants.HEADER_INTERNAL_TOKEN, token);
                }
            }
        };
    }
}

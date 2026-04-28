package com.example.common.swagger.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * SpringDoc OpenAPI 配置：按模块分组生成 API 文档
 */
@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("h-oj 秋招 OJ 平台 API")
                        .description("h-oj 校园招聘在线判题平台接口文档")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("h-oj Team")
                                .email("admin@h-oj.com"))
                        .license(new License()
                                .name("MIT")
                                .url("https://opensource.org/licenses/MIT")));
    }

    /**
     * system 模块 API 分组
     */
    @Bean
    public GroupedOpenApi systemApi() {
        return GroupedOpenApi.builder()
                .group("system")
                .displayName("系统服务（oj-system）")
                .packagesToScan("com.example.system.controller")
                .build();
    }

    /**
     * judge 模块 API 分组
     */
    @Bean
    public GroupedOpenApi judgeApi() {
        return GroupedOpenApi.builder()
                .group("judge")
                .displayName("判题服务（oj-judge）")
                .packagesToScan("com.example.judge.controller")
                .build();
    }
}

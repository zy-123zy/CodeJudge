package com.example.system;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.ComponentScan;

/**
 * oj-system 微服务启动类
 */
@SpringBootApplication
@ComponentScan("com.example")
@MapperScan("com.example.**.mapper")
@EnableFeignClients(basePackages = "com.example.api.client")
public class OjSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(OjSystemApplication.class, args);
    }
}

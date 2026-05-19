package com.example.judge.config;

import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.core.DefaultDockerClientConfig;
import com.github.dockerjava.core.DockerClientBuilder;
import com.github.dockerjava.netty.NettyDockerCmdExecFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

/**
 * 判题模块配置
 */
@Configuration
public class JudgeConfig {

    /**
     * RestTemplate Bean（用于 Feign 降级回退等）
     */
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }

    /**
     * ObjectMapper Bean
     */
    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return objectMapper;
    }

    /**
     * DockerClient Bean（基于 docker-java）
     * <p>
     * 通过 docker.host 配置项支持以下场景：
     * 1）默认（unix:///var/run/docker.sock）：oj-judge 与 Docker  daemon 运行在同一 Linux 机器上
     * 2）tcp://VM_IP:2375           ：oj-judge 在 Windows 本地开发，Docker 跑在 Ubuntu VM（开发模式）
     * 3）也可通过 DOCKER_HOST 环境变量覆盖
     */
    @Bean
    public DockerClient dockerClient(
            @Value("${docker.host:}") String dockerHost) {

        DefaultDockerClientConfig.Builder builder = DefaultDockerClientConfig.createDefaultConfigBuilder();
        String resolvedHost = dockerHost;

        // 1. 若配置文件未设置，优先读取环境变量 DOCKER_HOST
        if (resolvedHost == null || resolvedHost.isEmpty()) {
            String envHost = System.getenv("DOCKER_HOST");
            if (envHost != null && !envHost.isEmpty()) {
                resolvedHost = envHost;
            }
        }

        // 2. 仍未设置则走 docker-java 默认（= unix socket）
        if (resolvedHost != null && !resolvedHost.isEmpty()) {
            builder.withDockerHost(resolvedHost);
        }

        DefaultDockerClientConfig config = builder.build();

        // 使用 Netty 传输（避免 Jersey 依赖 javax.ws.rs，Spring Boot 3.x 用 Jakarta EE）
        NettyDockerCmdExecFactory cmdExecFactory = new NettyDockerCmdExecFactory();

        return DockerClientBuilder.getInstance(config)
                .withDockerCmdExecFactory(cmdExecFactory)
                .build();
    }

    /**
     * 判题临时目录路径（可配置）
     */
    @Bean
    public String judgeTempDir(
            @Value("${judge.temp-dir:}") String tempDir) {
        if (tempDir != null && !tempDir.isEmpty()) {
            return tempDir;
        }
        return System.getProperty("java.io.tmpdir") + "/judge";
    }
}

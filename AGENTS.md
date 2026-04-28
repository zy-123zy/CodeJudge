# AGENTS.md — h-oj 项目协作约束

> 本文件为项目级 Agent 协作约束。新项目标记：技术栈已从 pom.xml 推断填充，项目特定约定待 ARCH 根据 PRD 补全（标 [待填写] 处）。

## 1. 项目概述

h-oj 是一个面向秋招展示的微服务在线判题（OJ）平台。在现有判题框架基础上扩展题单、搜索、分类等业务功能，形成完整可演示的项目。

## 2. 技术栈（已从 pom.xml 确认）

| 类别 | 选型 |
|------|------|
| 语言 / 编译 | Java 17 |
| 核心框架 | Spring Boot 3.0.1 |
| 微服务 | Spring Cloud 2022.0.0 + Spring Cloud Alibaba 2022.0.0.0-RC2 |
| 注册 / 配置中心 | Nacos（namespace 已配置） |
| 网关 | Spring Cloud Gateway（oj-gateway，待开发） |
| 持久层 | MyBatis-Plus 3.5.5 + MySQL（pagehelper 2.0.0） |
| 缓存 | Redis（oj-common-redis，fastjson2 序列化） |
| 消息队列 | RabbitMQ（oj-common-rabbitmq / spring-boot-starter-amqp） |
| 搜索引擎 | Elasticsearch（oj-common-elsticsearch / spring-boot-starter-data-elasticsearch） |
| 判题沙箱 | docker-java 3.3.4 |
| 安全 / 认证 | JWT 0.9.1（oj-common-security） |
| 文件存储 | 阿里云 OSS 3.17.4（oj-common-file） |
| 定时任务 | xxl-job 2.4.0（oj-job 模块） |
| 工具库 | hutool-all 5.8.22、fastjson2 2.0.43 |
| API 文档 | springdoc-openapi 2.2.0 |
| 上下文传递 | transmittable-thread-local 2.14.4 |

## 3. 模块划分（已存在骨架）

```
h-oj
├── oj-gateway        # 网关（待开发）
├── oj-api            # 跨模块 Feign 接口 / DTO（待开发）
├── oj-common         # 公共组件
│   ├── oj-common-core           # 基础工具 / 统一返回 / 异常
│   ├── oj-common-security       # JWT 鉴权
│   ├── oj-common-mybatis        # MyBatis-Plus 配置
│   ├── oj-common-redis          # Redis 封装
│   ├── oj-common-rabbitmq      # MQ 封装
│   ├── oj-common-elsticsearch   # ES 封装
│   ├── oj-common-message        # 消息/SMS
│   ├── oj-common-file           # OSS 文件
│   └── oj-common-swagger        # OpenAPI 文档
└── oj-modules        # 业务模块
    ├── oj-system     # 用户 / 系统管理（待开发）
    ├── oj-judge      # 判题服务（已有 Application + docker-java + RabbitMQ 依赖）
    ├── oj-friend     # 好友 / 社交（已有 Application）
    └── oj-job        # 定时任务（已有 Application）
```

## 4. 项目特定约定 [待填写 — ARCH 根据 PRD 补全]

- 包命名规范：`com.example.<模块名>.<层级>`（如 `com.example.judge.controller`）
- 统一返回结构：[待填写，参考 oj-common-core]
- MQ 交换机 / 队列命名：[待填写]
- ES 索引命名：[待填写]
- Redis key 前缀规范：[待填写]

## 5. 协作约束

- 所有源码位于 `src/main/java` 下，包根 `com.example`
- 业务模块禁止跨库直接表 join，跨模块调用走 oj-api Feign 接口
- 判题隔离：判题任务经 RabbitMQ 下发，oj-judge 通过 docker-java 创建临时容器执行用户代码
- 敏感配置（Nacos 地址 / 密码）当前为占位符，禁止硬编码真实凭据

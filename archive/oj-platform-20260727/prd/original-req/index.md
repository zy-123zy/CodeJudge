# 原始需求正文 — h-oj

## 一、用户原始需求（逐字）

> 这是一个 OJ 的判题框架，要在此基础上进行开发，要有题单、搜索和分类功能，用上 redis、mq、es，做一个完整的适配秋招的项目。

## 二、PM 探明的项目现状（供 BA/ARCH 参考）

### 技术栈（已从 pom.xml 确认）
- 语言：Java 17
- 框架：Spring Boot 3.0.1
- 微服务：Spring Cloud 2022.0.0 + Spring Cloud Alibaba 2022.0.0.0-RC2
- 注册/配置中心：Nacos（namespace 已配置，地址为占位符）
- 网关：Spring Cloud Gateway（oj-gateway，待开发）
- 持久层：MyBatis-Plus 3.5.5 + MySQL
- 缓存：Redis（oj-common-redis，fastjson2 序列化）—— 已建公共模块
- 消息队列：RabbitMQ（oj-common-rabbitmq / spring-boot-starter-amqp）—— 已建公共模块
- 搜索引擎：Elasticsearch（oj-common-elsticsearch / spring-boot-starter-data-elasticsearch）—— 已建公共模块
- 判题沙箱：docker-java 3.3.4
- 安全/认证：JWT 0.9.1（oj-common-security）
- 文件存储：阿里云 OSS 3.17.4（oj-common-file）
- 定时任务：xxl-job 2.4.0（oj-job 模块）
- 工具：hutool-all 5.8.22、fastjson2 2.0.43
- API 文档：springdoc-openapi 2.2.0

### 已有模块骨架
```
h-oj
├── oj-gateway        # 网关（待开发，仅 pom）
├── oj-api            # 跨模块 Feign 接口 / DTO（待开发，仅 pom）
├── oj-common
│   ├── oj-common-core / security / mybatis / redis / rabbitmq
│   └── oj-common-elsticsearch / message / file / swagger
└── oj-modules
    ├── oj-system     # 用户/系统管理（仅 Application + bootstrap.yml）
    ├── oj-judge      # 判题服务（Application + docker-java + RabbitMQ 依赖）
    ├── oj-friend     # 好友/社交（仅 Application）
    └── oj-job        # 定时任务（仅 Application）
```

### 关键现状
1. 项目处于"骨架阶段"：4 个业务模块仅有 Application 启动类 + bootstrap.yml，无业务代码
2. 三个中间件公共模块（redis/rabbitmq/elasticsearch）已建好 pom，待填充配置与封装
3. oj-judge 已选型 docker-java 做判题沙箱，判题链路设计为"MQ 下发任务 → docker 临时容器执行用户代码"
4. Nacos 配置地址/密码当前为占位符，敏感配置禁止硬编码

## 三、需求解读（PM 预判，供 BA 校准）

用户明确提及的功能点：
1. **题单** —— 题目集合的编排（如"每日一题""专题训练""秋招冲刺"等）
2. **搜索** —— 题目/题单的多维检索，是 Elasticsearch 的核心应用场景
3. **分类** —— 题目按标签/难度/算法类型归类

隐含但秋招项目必需的功能点（需 BA 与用户确认）：
- 判题核心流程（提交代码 → 编译运行 → 沙箱隔离 → 结果回传），MQ 异步解耦
- 用户系统（注册登录、个人中心、做题记录）
- 题目管理（题目 CRUD、测试用例）
- 排行榜 / 做题统计（Redis 高频热点）

技术亮点约束：Redis / MQ / ES 三者都要**实质用到**（非仅引入依赖），体现秋招项目技术深度。

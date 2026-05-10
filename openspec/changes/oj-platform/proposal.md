# 方案摘要 — h-oj 秋招 OJ 平台

## Why

构建一个面向秋招展示的微服务在线判题（OJ）平台，在已有的 Spring Cloud 微服务骨架（Nacos + Gateway + 4 业务模块）和 docker-java 判题框架之上，补齐从用户注册、题目浏览、在线编码提交、异步判题、实时结果回显，到刷题统计与排行榜的完整业务闭环。集成 Redis / RabbitMQ / Elasticsearch 三大中间件，体现分布式系统设计能力与技术深度。

## What Changes

- **新增 9 个 common 模块的 Java 源码**：统一返回结构、JWT 鉴权过滤器、MyBatis-Plus 配置、Redis 封装、RabbitMQ 交换机/队列声明、ES 客户端配置、OSS 文件操作封装、SpringDoc 配置
- **新增 oj-system 业务模块**：用户注册/登录、JWT 鉴权、个人信息管理、管理员功能（题目/题单/标签/用户管理）、题目 CRUD 与测试用例管理、题单系统、ES 同步消费者
- **新增 oj-judge 业务模块**：代码提交 API、RabbitMQ 判题消费、docker-java 沙箱执行、WebSocket 结果推送
- **新增 oj-job 业务模块**：xxl-job 定时任务（排行榜持久化、周期榜重置、ES 数据对账）
- **新增 oj-gateway 网关路由**：路由配置、JWT 验证、CORS
- **新增 oj-api Feign 接口层**：跨模块调用 DTO 与 Feign 接口定义
- **新增前端 Vue3 SPA**：首页、题目列表/详情、题单浏览、个人中心、排行榜、管理后台
- **保留 oj-friend 模块骨架**：不做业务实现，标注为后续扩展

## Capabilities

### New Capabilities

- `common-foundation`: 统一返回结构、全局异常处理、基础工具类；JWT 鉴权过滤与角色校验；MyBatis-Plus 自动填充/分页配置；Redis 序列化/缓存操作封装；RabbitMQ 交换机/队列/绑定声明；Elasticsearch 客户端与索引操作；阿里云 OSS 文件上传/下载封装；SpringDoc OpenAPI 文档配置
- `user-system`: 账号密码注册 + JWT 登录/登出；Redis 会话缓存；个人信息 CRUD（昵称/头像 OSS/学校/简介）；管理员管理用户（列表/禁用）；角色区分（普通用户/管理员，同前端菜单级权限）
- `problem-management`: 题目 CRUD（标题/Markdown 描述/输入输出说明/时空限制）；测试用例管理（多组输入输出/批量 OSS 上传/在线编辑）；算法标签 + 难度标签 + 来源标签体系；多维度筛选（难度/算法类型/标签）；ES 索引同步（题目变更 → MQ → Consumer → ES）
- `judge-service`: 代码提交（Java/C++/Python3）；RabbitMQ 异步判题队列；docker-java 容器沙箱执行（CPU/内存/时间限制/网络禁用/文件系统隔离）；判题结果分类（AC/WA/TLE/MLE/RE/CE）；WebSocket 实时推送结果；判题进度查询
- `problem-list-system`: 题单 CRUD（名称/封面 OSS/描述/题目排序）；4 种类型（专题训练/面试高频/秋招冲刺/每日一题）；题单浏览（类型筛选/热度排序）；题单详情（题目列表+完成状态+进度）；热门题单 Redis 缓存
- `search-functionality`: 题目全文搜索（IK 分词+高亮）；高级筛选（难度/标签/通过率区间组合）；搜索建议自动补全（ES Completion Suggester）；题单搜索；热度排序；MQ 数据同步（题目/题单变更 → ES）
- `leaderboard`: 全站通过数排名（Redis Sorted Set）；周榜/月榜（xxl-job 周期重置）；Redis 实时缓存 + 定时持久化 MySQL
- `api-gateway`: Spring Cloud Gateway 路由配置；网关层 JWT 验证；CORS 跨域处理

### Modified Capabilities

_（无已有能力规格，本次为全新构建）_

## Impact

- **代码**：在 oj-common 各子模块新增基础组件源码；在 oj-system/oj-judge/oj-job 新增完整业务源码；在 oj-gateway 新增路由配置；在 oj-api 新增 Feign 接口与 DTO；在 oj-friend 保持 Application 骨架不变
- **数据库**：MySQL 新增 8+ 张业务表（user / problem / test_case / tag / problem_tag / problem_list / problem_list_item / submission / leaderboard_record）
- **中间件**：Redis 新增 key 体系（session / cache / leaderboard / rate-limit）；RabbitMQ 新增交换机与队列（judge 队列 / es-sync 队列 / ws-notify 队列）；Elasticsearch 新增索引（problem / problem_list）
- **运维**：新增 Dockerfile（判题沙箱镜像 Java/C++/Python3）；docker-compose 中间件编排（MySQL/Nacos/Redis/RabbitMQ/ES）
- **前端**：新增 Vue3 + TypeScript SPA 完整项目

## 关键决策（KD）

| ID | 决策 | 理由 |
|----|------|------|
| KD-001 | oj-system 承载题目/题单/用户三域，不拆分独立题目服务 | 初期规模小，拆得太细增加复杂度；oj-system 内按 package 分包隔离即可 |
| KD-002 | MQ 异步判题 + WebSocket 推送，不做同步等待 | 判题耗时不确定（编译+执行），同步阻塞消耗连接资源；异步解耦支持削峰 |
| KD-003 | ES 同步走 MQ（最终一致性），不走事务同步 | 搜索场景容忍短暂延迟（<3s）；MQ 保证变更不丢失（死信队列重试） |
| KD-004 | 排行榜 Redis Sorted Set + xxl-job 持久化 | ZSet 原子操作保证实时排名准确；定时持久化避免 Redis 故障数据丢失 |
| KD-005 | Gateway 集中鉴权 + 业务模块角色校验 | Gateway 拦截未登录请求减少下游压力；角色级权限由业务 Controller 注解控制 |
| KD-006 | 前端 Vue3 + TypeScript（不选 React） | 秋招市场主流，生态完善；团队熟悉度更高 |
| KD-007 | 判题语言仅 Java/C++/Python3 起步 | 覆盖 90%+ 算法练习场景；后续按需扩展，接口预留 language 字段 |

## 风险登记（RISK）

| ID | 风险 | 影响 | 缓解措施 |
|----|------|------|---------|
| RISK-001 | Docker 沙箱安全漏洞导致宿主机被攻破 | 严重 | 限制容器内存/CPU/时间/网络/文件系统；以非 root 用户运行代码；定期更新 docker-java 版本 |
| RISK-002 | 判题 MQ 消息积压（高并发提交峰值） | 中等 | 消息 TTL + 死信队列；oj-judge 支持水平扩展（多实例竞争消费）；前端限制同用户并发提交 |
| RISK-003 | ES 索引同步延迟导致搜索结果不一致 | 低 | 最终一致性可接受（<3s）；MQ 消息持久化保证不丢失；xxl-job 定时对账修复 |
| RISK-004 | Redis 故障导致排行榜/缓存/会话全链路不可用 | 中等 | Redis Sentinel/Cluster 高可用（部署层面）；数据库兜底查询；核心链路降级 |
| RISK-005 | 开发工作量超出秋招时间窗口 | 中等 | 严格按优先级分批交付：P0 核心链路 → P1 体验增强 → P2 锦上添花；oj-friend 保留骨架不实现 |

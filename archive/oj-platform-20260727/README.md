# h-oj 秋招 OJ 平台 — 项目归档

> 归档日期：2026-07-27 | 版本：1.0 | 状态：已签核

## 项目概述

面向秋招展示的微服务在线判题（OJ）平台，在已有 docker-java 判题框架基础上扩展题单、搜索、分类功能，深度集成 Redis / RabbitMQ / Elasticsearch 三大中间件。

## 交付统计

| 维度 | 数据 |
|------|------|
| 开发批次 | 6 批（B01-B06） |
| Tasks | 11 个（T001-T011） |
| Steps | 36 个 |
| Java/TS 文件 | ~179 个 |
| 单元测试 | ~200 用例 |
| CR 轮次 | 12 轮 |
| 问题闭环 | 67 个（Critical 9 / High 15 / Medium 24 / Low 19） |
| 前端页面 | 9 页面 / 14 路由 |
| Docker 镜像 | 3 个（Java/C++/Python3 判题沙箱） |

## 技术栈

Java 17 + Spring Boot 3.0.1 + Spring Cloud Alibaba + Nacos + Gateway + MyBatis-Plus + Redis + RabbitMQ + Elasticsearch + docker-java + JWT + WebSocket + Vue3 + Monaco Editor + xxl-job

## 模块结构

```
oj-common/    — 9 个公共模块（core/security/mybatis/redis/rabbitmq/es/file/message/swagger）
oj-api/       — Feign 接口 + DTO
oj-gateway/   — Spring Cloud Gateway 路由/鉴权/CORS
oj-modules/   — oj-system（用户/题目/题单/搜索/排行榜）+ oj-judge（判题/Docker沙箱/WebSocket）+ oj-job（xxl-job定时任务）+ oj-friend（骨架保留）
oj-frontend/  — Vue3 SPA 前端
docker/       — 判题镜像 Dockerfile
```

## 归档内容

- `prd/` — PRD 草稿 + 正式 PRD
- `prototypes/` — 交互式原型 HTML
- `openspec/` — proposal/design/tasks/boundaries/batches + 8 capability specs
- `steps/` — 36 个精细 step 施工图纸
- `reviews/` — 6 份 CR 审查报告
- `manifest/` — 调度清单 + 执行链日志 + 统计

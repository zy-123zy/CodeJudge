# CodeJudge 在线判题平台

## 项目概述

CodeJudge 支持按题目或题单练习算法。选择一道题，阅读输入输出要求，提交 Java、C++ 或 Python 代码，即可查看判题结果。每道题首次通过时计入排行榜。

## 技术栈

### 后端技术
- **核心框架**: Spring Boot 3.x
- **微服务网关**: Spring Cloud Gateway
- **服务间调用**: OpenFeign
- **数据库**: MySQL 8.0 + MyBatis-Plus
- **缓存**: Redis（会话管理、排行榜缓存、热点数据）
- **搜索引擎**: Elasticsearch 8.x（题目全文搜索）
- **消息队列**: RabbitMQ（异步判题、ES同步）
- **定时任务**: XXL-JOB（排行榜归档、数据同步）
- **对象存储**: 阿里云 OSS（用户头像等文件）
- **Docker**: 判题沙箱运行

### 前端技术
- **框架**: Vue 3 + TypeScript
- **UI 组件库**: Naive UI
- **代码编辑器**: Monaco Editor
- **构建工具**: Vite
- **状态管理**: Pinia
- **路由**: Vue Router
- **HTTP 客户端**: Axios
- **WebSocket**: 支持实时判题结果推送

## 模块架构

| 模块 | 职责 |
| --- | --- |
| [oj-frontend](oj-frontend) | 题库、题单、代码编辑器和排行榜页面 |
| [oj-app](oj-app) | 本地统一启动入口，将业务模块装入同一个 Spring Boot 进程 |
| [oj-gateway](oj-gateway) | 微服务部署时的网关入口 |
| [oj-api](oj-api) / [oj-common](oj-common) | 跨模块接口、数据对象和公共组件 |
| [oj-system](oj-modules/oj-system) | 用户、题库、题单和搜索 |
| [oj-judge](oj-modules/oj-judge) | 接收判题任务，调用 Docker 沙箱并记录结果 |
| [oj-job](oj-modules/oj-job) | 排行榜归档和定时任务 |
| [oj-friend](oj-modules/oj-friend) | 好友服务模块 |

## 核心功能

### 1. 用户系统
- **用户注册与登录**: 支持用户名/密码注册，JWT Token认证
- **个人信息管理**: 查看/编辑个人信息，支持头像上传
- **做题记录**: 查看历史提交记录，支持状态筛选
- **刷题统计**: 统计通过数、提交数、通过率、难度分布
- **管理员功能**: 用户列表查询、禁用/启用用户

### 2. 题目管理
- **题目CRUD**: 创建、编辑、删除题目（软删除）
- **难度分级**: 简单、中等、困难
- **标签体系**: 支持多维度算法标签
- **测试用例管理**: 单个添加、批量上传测试用例
- **多维度筛选**: 按标题、难度、标签筛选，支持排序
- **ES索引同步**: 题目变更自动同步至Elasticsearch

### 3. 判题服务
- **多语言支持**: C++、Java、Python
- **代码提交**: 频率限制、空代码校验、并发控制
- **Docker沙箱**: 安全隔离执行，超时/内存限制
- **异步判题**: RabbitMQ消息队列解耦
- **实时推送**: WebSocket推送判题进度与结果
- **判题结果**: AC（通过）、WA（答案错误）、RE（运行时错误）、TLE（超时）、MLE（超内存）

### 4. 题单系统
- **题单CRUD**: 创建、编辑、删除题单
- **题单类型**: 专题、面试、竞赛、每日一题
- **进度追踪**: 记录用户完成进度
- **收藏功能**: 收藏/取消收藏题单
- **热门缓存**: Redis缓存热门题单列表

### 5. 搜索功能
- **全文搜索**: 题目标题、描述搜索
- **高级筛选**: 难度、标签、通过率区间筛选
- **搜索建议**: 输入补全提示
- **题单搜索**: 搜索题单名称
- **热度排序**: 按搜索热度排序结果

### 6. 排行榜
- **全站排行榜**: 按通过题目数排序
- **周期排行榜**: 周榜（周日归档）、月榜
- **题单排行榜**: 按题单完成进度排序
- **个人排名**: 查询当前排名与击败百分比
- **数据持久化**: 定时持久化至MySQL，重启恢复

## 部署架构

本地模式使用 oj-app，无需单独启动网关或配置 Nacos。Vite 将 /api 和 /ws 请求转发到后端。

```text
浏览器 → Vite (5173) → oj-app (19201)
                       ├── MySQL (3306)          业务数据
                       ├── Redis (16379)         缓存和排名
                       ├── Elasticsearch (19200) 题目检索
                       └── RabbitMQ (15673) → 判题消费者 → Docker 沙箱
```

## 快速开始

准备 JDK 17、Maven、Node.js 和 Docker。以下命令在 PowerShell 中执行。

```powershell
git clone https://github.com/zy-123zy/CodeJudge.git
cd CodeJudge
Copy-Item .env.example .env
```

### 数据库和中间件

在 .env 中填写与现有 Redis、RabbitMQ 容器一致的认证信息。根目录下新建 oj-local.properties，替换账号和密码占位符。两个配置文件仅供本地使用。

```properties
spring.datasource.url=jdbc:mysql://127.0.0.1:3306/h_oj?serverTimezone=Asia/Shanghai&characterEncoding=UTF-8
spring.datasource.username=<数据库账号>
spring.datasource.password=<数据库密码>
```

已有数据库和容器时，用 `docker ps` 确认架构图中的服务端口即可。使用 Compose 中的 MySQL 时，将连接端口改为 13306。

首次初始化空库需自行准备表结构。仓库未附带 Compose 挂载的 schema-local.sql，[演示数据](docs/test-data.sql) 仅适用于已建表的演示库。准备好文件后，可用支持 `!override` 的 Docker Compose 执行 `docker compose up -d --build`。

### 后端启动

```powershell
.\start-stack-local.ps1
```

脚本会构建 oj-app 并启动后端。已有最新 JAR 时，可直接执行 `.\start-app-local.ps1`。

### 前端启动

另开终端，在仓库根目录执行以下命令。

```powershell
cd oj-frontend
npm ci
npm run dev -- --host 127.0.0.1
```

打开[本地首页](http://127.0.0.1:5173/)，或访问[题目列表接口](http://127.0.0.1:5173/api/problem/list) 检查前后端连接。

### Docker 判题沙箱

使用 `docker images` 检查 oj-judge-java、oj-judge-cpp 和 oj-judge-python 镜像。缺少镜像时，在配置好 Docker 的判题环境中，从仓库根目录运行以下命令。

```bash
bash scripts/setup-judge-docker.sh
```

## 项目来源

项目基于 [h-oj](https://gitee.com/h-hmr/h-oj) 开发，本文档沿用原项目的功能分类，并补充 CodeJudge 的本地运行方式。

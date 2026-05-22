

# h-oj 秋招在线判题平台

## 项目概述

h-oj 是一个专为秋招准备的在线判题（Online Judge）平台，提供完整的编程题练习、判题和竞赛排名功能。平台采用前后端分离架构，支持多语言代码判题，并具备完善的题目管理、用户系统和排行榜功能。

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

```
h-oj/
├── oj-common/              # 公共基础模块
│   ├── oj-common-core/     # 核心工具类、常量、异常处理
│   ├── oj-common-security/ # JWT认证、角色权限
│   ├── oj-common-mybatis/  # MyBatis-Plus配置
│   ├── oj-common-redis/    # Redis配置与序列化
│   ├── oj-common-rabbitmq/ # RabbitMQ配置与消息处理
│   ├── oj-common-elasticsearch/ # ES客户端配置
│   ├── oj-common-file/     # OSS文件操作封装
│   └── oj-common-swagger/  # Swagger/OpenAPI配置
│
├── oj-api/                 # Feign接口定义模块
│   └── dto/                # 跨服务数据传输对象
│
├── oj-gateway/             # API网关服务
│   └── filter/             # 全局认证过滤器
│
├── oj-modules/             # 业务功能模块
│   ├── oj-system/          # 用户系统、题目管理、题单系统
│   ├── oj-judge/           # 判题服务、代码执行沙箱
│   ├── oj-job/             # 定时任务服务
│   └── oj-friend/          # 社交功能模块（保留骨架）
│
├── oj-frontend/            # Vue3前端应用
│   ├── src/
│   │   ├── api/            # API接口定义
│   │   ├── components/     # 公共组件
│   │   ├── views/          # 页面视图
│   │   ├── store/          # Pinia状态管理
│   │   └── utils/          # 工具函数
│   └── ...
│
├── docker/                 # Docker镜像构建
│   ├── judge-cpp/          # C++判题环境
│   ├── judge-java/         # Java判题环境
│   └── judge-python/       # Python判题环境
│
└── docs/                   # 项目文档
    ├── prd/                # 产品需求文档
    ├── reviews/            # 代码审查报告
    └── deploy/             # 部署文档
```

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

```
┌─────────────────────────────────────────────────────────────┐
│                        用户访问                              │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                    Nginx / 静态资源服务                       │
│                    (oj-frontend 前端)                        │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                oj-gateway (Spring Cloud Gateway)             │
│           JWT认证、路由转发、CORS处理                         │
└─────────────────────────────────────────────────────────────┘
                    │            │            │
                    ▼            ▼            ▼
        ┌──────────────────┐  ┌───────────┐  ┌───────────┐
        │  oj-system       │  │ oj-judge  │  │ oj-job    │
        │  (题目/用户/搜索) │  │  (判题)   │  │ (定时任务) │
        └──────────────────┘  └───────────┘  └───────────┘
              │     │     │           │
              ▼     ▼     ▼           ▼
        ┌──────────────────────────────────────────────────┐
        │           MySQL (主数据库)                        │
        └──────────────────────────────────────────────────┘
              │     │     │
              ▼     ▼     ▼
        ┌──────────┬──────┴──────┬──────────┐
        │  Redis   │ Elasticsearch│ RabbitMQ │
        │ (缓存/会话)│  (搜索索引) │ (消息队列) │
        └──────────┴─────────────┴──────────┘
                           │
                           ▼
                ┌─────────────────────┐
                │  Docker 判题沙箱    │
                │  (独立VM部署)       │
                └─────────────────────┘
```

## 快速开始

### 环境要求

- JDK 17+
- Node.js 18+
- Docker & Docker Compose
- MySQL 8.0
- Redis 6+
- Elasticsearch 8.x
- RabbitMQ 3.x

### 后端启动

```bash
# 1. 创建数据库
mysql -u root -p < docs/test-data.sql

# 2. 配置环境变量
cp .env.example .env
# 编辑 .env 文件，配置数据库、Redis、ES等连接信息

# 3. Maven 构建
./mvnw clean package -DskipTests

# 4. 启动服务（按依赖顺序）
java -jar oj-gateway/target/oj-gateway.jar
java -jar oj-modules/oj-system/target/oj-system.jar
java -jar oj-modules/oj-judge/target/oj-judge.jar
java -jar oj-modules/oj-job/target/oj-job.jar
```

### 前端启动

```bash
cd oj-frontend

# 安装依赖
npm install

# 启动开发服务器
npm run dev
```

### Docker 部署判题沙箱

```bash
# 构建判题镜像
cd docker/judge-cpp && docker build -t oj-judge-cpp .
cd ../judge-java && docker build -t oj-judge-java .
cd ../judge-python && docker build -t oj-judge-python .

# 或使用一键脚本
bash scripts/setup-judge-docker.sh
```

## API 文档

启动服务后，访问以下地址查看 Swagger API 文档：

- **系统服务**: http://localhost:8081/swagger-ui.html
- **判题服务**: http://localhost:8082/swagger-ui.html

## 项目特点

1. **微服务架构**: 清晰的模块划分，易于扩展和维护
2. **安全设计**: JWT认证、角色权限控制、内部服务鉴权
3. **高性能**: Redis缓存、ES全文搜索、异步判题
4. **高可用**: Docker沙箱隔离、消息队列解耦、死信队列处理
5. **代码质量**: 完整的单元测试覆盖、代码审查流程
6. **可观测性**: Prometheus埋点、健康检查接口

## 开发规范

- **编码规范**: 遵循阿里巴巴Java开发手册
- **提交规范**: 使用语义化提交信息（feat/fix/docs/refactor等）
- **分支策略**: Git Flow工作流
- **代码审查**: 所有代码合入前必须通过审查
- **测试要求**: 核心业务逻辑需有单元测试覆盖

## 许可证

本项目仅供学习和研究使用。

## 贡献者

感谢所有为项目做出贡献的开发者！
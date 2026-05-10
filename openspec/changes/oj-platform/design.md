---
harness:
  doc_id: "openspec/changes/oj-platform/design"
  status: "drafting"
  version: 1
---

# 技术方案设计 — h-oj 秋招 OJ 平台

## 1. Context

### 1.1 背景

h-oj 项目已有完整的 Maven 多模块骨架和中间件依赖配置，但所有 common 模块仅有 pom.xml 无 Java 源码，4 个业务模块仅有 `Application.java` 启动类骨架。需要从零构建公共基础层 + 完整业务模块，形成可演示的微服务 OJ 平台。

### 1.2 当前状态

- **根 POM**：已配置 Spring Boot 3.0.1 + Spring Cloud 2022.0.0 + Spring Cloud Alibaba 2022.0.0.0-RC2 + 全部版本属性
- **oj-common 子模块**（9 个）：pom.xml 依赖已声明，无 Java 源码
- **oj-modules 子模块**（4 个）：oj-system / oj-judge / oj-friend / oj-job 各有 Application.java（仅 `main` + `@SpringBootApplication`）
- **oj-gateway**：pom.xml 依赖已声明（Spring Cloud Gateway + Nacos），无 Java 源码
- **oj-api**：pom.xml 依赖已声明（OpenFeign + LoadBalancer），无 Java 源码
- **配置**：Nacos namespace 已配置，具体服务配置待补充

### 1.3 约束

- 包命名：`com.example.{module}.{layer}`
- 业务模块禁止跨库 JOIN，跨模块调用走 oj-api Feign
- ES 同步：最终一致性（MQ 异步）
- 判题链路：提交 API → MQ → oj-judge → docker-java 沙箱 → WebSocket 推送
- 排行榜：Redis Sorted Set 实时 + xxl-job 定时持久化 MySQL
- oj-friend 仅保留骨架，不实现业务

## 2. Goals / Non-Goals

**Goals:**

- 补齐 9 个 common 模块的 Java 基础源码（统一返回/异常/JWT/MP/Redis/RabbitMQ/ES/OSS/Swagger）
- 实现 oj-system（用户+题目+题单+标签+ES 同步消费）完整业务
- 实现 oj-judge（MQ 消费+docker-java 沙箱+WebSocket）完整判题链路
- 实现 oj-job（排行榜持久化、周期重置、ES 对账）定时任务
- 实现 oj-gateway（路由+JWT 验证+CORS）网关
- 实现 oj-api（跨模块 Feign 接口+DTO）接口层
- 实现 Vue3 + TypeScript 前端 SPA（9 个页面）

**Non-Goals:**

- 不实现竞赛/比赛功能
- 不实现社交功能（题解/评论/好友）—— oj-friend 保留骨架
- 不实现判题语言扩展（Go/JavaScript/C）
- 不实现公开 OJ 批量题目导入
- 不包含 CI/CD 流水线和 k8s 部署配置

## 3. Decisions

### 3.1 架构模式

**决策**：微服务分层架构（Gateway → 业务服务 → 基础设施层）

```
客户端（Vue3 SPA）
    │
    ▼
oj-gateway (:8080)           ← Nacos 服务发现
    ├── /api/system/**  →  oj-system (:8100)
    ├── /api/judge/**   →  oj-judge  (:8200)
    └── /api/job/**     →  oj-job    (:8300)
    
中间件层（外挂）:
    MySQL / Redis / RabbitMQ / Elasticsearch / Nacos / xxl-job / OSS
```

**理由**：符合现有骨架设计，每个业务模块独立部署、独立数据库、独立扩展。

### 3.2 技术选型

| 类别 | 选型 | 理由 | 替代方案 |
|------|------|------|---------|
| 安全 | JWT + Redis 会话 | JWT 无状态 + Redis 控制主动失效（登出/禁用） | 纯 JWT（无法主动失效）、Session Cookie（微服务下共享 Session 复杂） |
| ORM | MyBatis-Plus 3.5.5 | 已配置，Lambda 查询 + 自动填充 + 分页 | JPA（项目未引入，Queries 不够灵活） |
| 序列化 | fastjson2 | 已配置，比 Jackson 快 | Jackson（需要额外配置 but works） |
| 定时任务 | xxl-job 2.4.0 | 分布式调度、可视化管控台、失败重试 | @Scheduled（单机，不可靠）、Quartz（需额外集群协调） |
| 网关 | Spring Cloud Gateway | 响应式非阻塞，与 Nacos 集成内置 | Zuul 1.x（阻塞，已停更） |
| 沙箱 | docker-java 3.3.4 | 直接操作 Docker Daemon，Java 原生调用 | exec 子进程（安全隔离不足） |
| 搜索 | ES + IK 分词 | 中文分词成熟方案 | Solr（社区萎缩） |
| 缓存 | Redis + fastjson2 | 已配置，数据结构多样（String/Hash/ZSet/List） | Caffeine本地缓存（多实例不一致） |
| API 文档 | SpringDoc OpenAPI 2.2.0 | Spring Boot 3 兼容 | Springfox（不兼容 Spring Boot 3） |
| 上下文传递 | TransmittableThreadLocal | 线程池间透传 requestId/userId | 手动传参（易遗漏） |

### 3.3 模块职责拆分

```
oj-api                          # 纯接口+DTO，无实现
├── client                      # Feign 接口
│   ├── SystemClient.java       # oj-system Feign
│   └── JudgeClient.java        # oj-judge Feign
├── dto                         # 跨模块 DTO
│   ├── UserDTO.java
│   ├── ProblemDTO.java
│   └── SubmissionDTO.java
└── fallback                    # 降级实现

oj-common-core                  # 基础
├── result/R.java               # 统一返回结构
├── exception/                  # BusinessException + GlobalExceptionHandler
├── constant/                   # 常量（RedisKey、MQExchange等）
└── utils/                      # 工具（ID生成、MD5等）

oj-common-security              # 鉴权
├── filter/JwtAuthFilter.java   # OncePerRequestFilter
├── annotation/RequireRole.java # 角色校验注解
├── aspect/RoleAspect.java      # AOP 切面
└── util/JwtUtil.java           # JWT 生成/解析

oj-common-mybatis               # 持久层配置
├── config/MybatisPlusConfig.java     # 分页插件 + 自动填充
└── handler/TimeMetaObjectHandler.java # createTime/updateTime 填充

oj-common-redis                 # 缓存
└── config/RedisConfig.java     # RedisTemplate 序列化配置

oj-common-rabbitmq              # 消息队列
└── config/RabbitMqConfig.java  # Queue/Exchange/Binding 声明

oj-common-elsticsearch          # 搜索引擎
└── config/EsConfig.java        # ElasticsearchClient Bean

oj-common-file                  # 文件存储
└── util/OssUtil.java           # OSS 上传/下载/签名URL

oj-common-swagger               # API 文档
└── config/SwaggerConfig.java   # GroupedOpenAPI 分组

oj-gateway                      # 网关
├── config/RouteConfig.java     # 路由定义
├── filter/AuthGlobalFilter.java # 全局 JWT 校验
└── config/CorsConfig.java      # CORS 配置
```

### 3.4 数据模型 (ER)

#### user 表
| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint PK | 用户 ID |
| username | varchar(50) UNIQUE | 用户名 |
| password | varchar(255) | BCrypt 密文 |
| nickname | varchar(50) | 昵称 |
| avatar_url | varchar(255) | 头像 URL |
| school | varchar(100) | 学校 |
| bio | varchar(500) | 个人简介 |
| role | varchar(20) | user/admin |
| status | tinyint | 0禁用/1正常 |
| pass_count | int | 通过题目数（冗余） |
| submit_count | int | 提交总数（冗余） |
| create_time | datetime | |
| update_time | datetime | |

#### problem 表
| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint PK | |
| title | varchar(200) | |
| description | longtext | Markdown |
| input_desc | text | 输入说明 |
| output_desc | text | 输出说明 |
| hint | text | 提示 |
| time_limit | int | ms |
| memory_limit | int | MB |
| difficulty | varchar(10) | easy/medium/hard |
| pass_count | int | 通过人数 |
| submit_count | int | 提交人数 |
| is_public | tinyint | 0私有/1公开 |
| is_deleted | tinyint | 0正常/1删除 |
| create_by | bigint | 创建者 |
| create_time | datetime | |
| update_time | datetime | |

#### test_case 表
| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint PK | |
| problem_id | bigint FK | |
| input | longtext | 输入 |
| expected_output | longtext | 预期输出 |
| sort_order | int | 序号 |
| source | varchar(20) | inline/oss-file |
| create_time | datetime | |

#### tag 表
| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint PK | |
| name | varchar(50) UNIQUE | 标签名 |
| category | varchar(20) | algorithm/difficulty/source |
| create_time | datetime | |

#### problem_tag 表
| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint PK | |
| problem_id | bigint FK | |
| tag_id | bigint FK | |
| UNIQUE(problem_id, tag_id) | |

#### problem_list 表
| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint PK | |
| name | varchar(200) | |
| cover_url | varchar(255) | 封面图 |
| description | varchar(1000) | |
| type | varchar(20) | topic/interview/sprint/daily |
| complete_count | int | 完成人数 |
| is_deleted | tinyint | |
| create_by | bigint | |
| create_time | datetime | |
| update_time | datetime | |

#### problem_list_item 表
| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint PK | |
| list_id | bigint FK | |
| problem_id | bigint FK | |
| sort_order | int | 排序 |
| UNIQUE(list_id, problem_id) | |

#### submission 表
| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint PK | |
| problem_id | bigint FK | |
| user_id | bigint FK | |
| language | varchar(20) | java/cpp/python3 |
| code | longtext | 代码 |
| status | varchar(20) | pending/running/accepted/wa/tle/mle/re/ce |
| time_used | int | 耗时 ms |
| memory_used | int | 内存 KB |
| passed_cases | int | 通过用例数 |
| total_cases | int | 总用例数 |
| error_info | text | 错误信息/编译错误 |
| judger_id | varchar(100) | 判题节点 ID |
| create_time | datetime | |

#### leaderboard_record 表
| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint PK | |
| user_id | bigint FK | |
| type | varchar(20) | all/week/month/problem_list |
| ref_id | bigint | 题单 ID（type=problem_list时） |
| score | int | 通过数 |
| rank_num | int | 排名 |
| record_time | datetime | 记录时间 |

#### problem_list_favorite 表
| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint PK | |
| user_id | bigint FK | |
| list_id | bigint FK | |
| create_time | datetime | |
| UNIQUE(user_id, list_id) | |

### 3.5 接口定义

#### 用户模块 (oj-system)
| 方法 | 路径 | 说明 | 鉴权 |
|------|------|------|:--:|
| POST | `/api/system/user/register` | 注册 | 公开 |
| POST | `/api/system/user/login` | 登录 | 公开 |
| POST | `/api/system/user/logout` | 登出 | JWT |
| GET | `/api/system/user/info` | 个人信息 | JWT |
| PUT | `/api/system/user/info` | 修改信息 | JWT |
| POST | `/api/system/user/avatar` | 上传头像 | JWT |
| GET | `/api/system/user/submissions` | 做题记录 | JWT |
| GET | `/api/system/user/stats` | 刷题统计 | JWT |
| GET | `/api/system/admin/users` | 用户列表 | admin |
| PUT | `/api/system/admin/users/{id}/status` | 禁用/启用 | admin |

#### 题目模块 (oj-system)
| 方法 | 路径 | 说明 | 鉴权 |
|------|------|------|:--:|
| GET | `/api/system/problem/list` | 题目列表 | 公开 |
| GET | `/api/system/problem/{id}` | 题目详情 | 公开 |
| POST | `/api/system/problem` | 创建题目 | admin |
| PUT | `/api/system/problem/{id}` | 编辑题目 | admin |
| DELETE | `/api/system/problem/{id}` | 删除题目 | admin |
| GET | `/api/system/problem/{id}/test-cases` | 测试用例 | admin |
| POST | `/api/system/problem/{id}/test-case` | 添用例 | admin |
| DELETE | `/api/system/problem/test-case/{id}` | 删用例 | admin |
| POST | `/api/system/problem/{id}/test-cases/batch` | 批量上传 | admin |
| POST | `/api/system/tag` | 创建标签 | admin |
| DELETE | `/api/system/tag/{id}` | 删除标签 | admin |

#### 题单模块 (oj-system)
| 方法 | 路径 | 说明 | 鉴权 |
|------|------|------|:--:|
| GET | `/api/system/problem-list` | 题单列表 | 公开 |
| GET | `/api/system/problem-list/hot` | 热门题单(缓存) | 公开 |
| GET | `/api/system/problem-list/{id}` | 题单详情 | 公开 |
| POST | `/api/system/problem-list` | 创建题单 | admin |
| PUT | `/api/system/problem-list/{id}` | 编辑题单 | admin |
| DELETE | `/api/system/problem-list/{id}` | 删除题单 | admin |
| POST | `/api/system/problem-list/{id}/favorite` | 收藏题单 | JWT |
| DELETE | `/api/system/problem-list/{id}/favorite` | 取消收藏 | JWT |
| GET | `/api/system/user/favorites` | 收藏列表 | JWT |

#### 搜索模块 (oj-system)
| 方法 | 路径 | 说明 | 鉴权 |
|------|------|------|:--:|
| GET | `/api/system/search/problem` | 搜索题目 | 公开 |
| GET | `/api/system/search/suggest` | 搜索建议 | 公开 |
| GET | `/api/system/search/problem-list` | 搜索题单 | 公开 |

#### 排行榜模块 (oj-system)
| 方法 | 路径 | 说明 | 鉴权 |
|------|------|------|:--:|
| GET | `/api/system/leaderboard` | 全站榜(Top100) | 公开 |
| GET | `/api/system/leaderboard/{type}` | 周/月榜 | 公开 |
| GET | `/api/system/leaderboard/self` | 个人排名 | JWT |
| GET | `/api/system/leaderboard/problem-list/{id}` | 题单榜 | 公开 |

#### 判题模块 (oj-judge)
| 方法 | 路径 | 说明 | 鉴权 |
|------|------|------|:--:|
| POST | `/api/judge/submit` | 提交代码 | JWT |
| GET | `/api/judge/submission/{id}` | 查询判题结果 | JWT |
| WS | `/ws/judge/{submissionId}` | WebSocket 实时推送 | JWT(token=query) |

### 3.6 RabbitMQ 交换机/队列设计

```
Topic Exchange: oj.exchange

路由键                          → 队列                   说明
judge.submit                   → judge.queue           判题任务
judge.result.notify            → ws.notify.queue       WebSocket 通知推送
es.sync.problem.create         → es.sync.queue         题目创建 → ES
es.sync.problem.update         → es.sync.queue         题目更新 → ES
es.sync.problem.delete         → es.sync.queue         题目删除 → ES
es.sync.problem-list.create    → es.sync.queue         题单创建 → ES
es.sync.problem-list.update    → es.sync.queue         题单更新 → ES
es.sync.problem-list.delete    → es.sync.queue         题单删除 → ES
```

死信队列：
- `judge.dlx` + `judge.dlx.queue`（判题失败重试，TTL=30min，最大重试 3 次）
- `es.sync.dlx` + `es.sync.dlx.queue`（ES 同步失败重试）

### 3.7 Redis Key 设计

| Key Pattern | 类型 | 用途 | TTL |
|-------------|------|------|-----|
| `session:{userId}` | String | 登录会话 | 24h |
| `problem:detail:{id}` | String | 题目详情缓存 | 30min |
| `problem:list:hot:{type}` | String | 热门题单缓存 | 5min |
| `problem-list:progress:{listId}:{userId}` | Hash | 题单进度缓存 | 10min |
| `leaderboard:all` | ZSet | 全站排行榜 | 无 TTL |
| `leaderboard:week:{weekId}` | ZSet | 周榜 | 7d |
| `leaderboard:month:{monthId}` | ZSet | 月榜 | 31d |
| `leaderboard:problem-list:{listId}` | ZSet | 题单榜 | 无 TTL |
| `search:hotword` | ZSet | 搜索热词 | 无 TTL |
| `rate-limit:submit:{userId}` | String | 防重提交 | 5s |
| `user:stats:{userId}` | Hash | 用户统计 | 30min |

### 3.8 ES 索引设计

#### problem 索引
```json
{
  "mappings": {
    "properties": {
      "id": { "type": "long" },
      "title": { "type": "text", "analyzer": "ik_max_word", "search_analyzer": "ik_smart" },
      "description": { "type": "text", "analyzer": "ik_max_word", "search_analyzer": "ik_smart" },
      "difficulty": { "type": "keyword" },
      "tags": { "type": "keyword" },
      "pass_count": { "type": "integer" },
      "submit_count": { "type": "integer" },
      "pass_rate": { "type": "float" },
      "create_time": { "type": "date" },
      "suggest": { "type": "completion", "analyzer": "ik_max_word" }
    }
  }
}
```

#### problem_list 索引
```json
{
  "mappings": {
    "properties": {
      "id": { "type": "long" },
      "name": { "type": "text", "analyzer": "ik_max_word" },
      "description": { "type": "text", "analyzer": "ik_max_word" },
      "type": { "type": "keyword" },
      "complete_count": { "type": "integer" },
      "problem_count": { "type": "integer" },
      "create_time": { "type": "date" }
    }
  }
}
```

## 4. Risks / Trade-offs

| 风险 | 缓解 |
|------|------|
| [Docker 安全] 用户代码逃逸攻击宿主机 | 容器以非 root 运行；seccomp/AppArmor profile；禁用网络和特权模式；限制资源上限 |
| [判题积压] 提交高峰判题队列过长 | MQ 消息 TTL + 死信队列；oj-judge 水平扩展；前端限制同用户并发提交数；判题节点资源池预创建 Docker 实例 |
| [ES 同步延迟] 搜索结果短暂不一致 | 最终一致性可接受（< 3s）；MQ 持久化 + 死信队列保障不丢失；xxl-job 每小时对账修复（对比 MySQL 与 ES 数据差异） |
| [Redis 单点故障] 全链路功能受影响 | 部署层面 Redis Sentinel/Cluster；关键路径降级（搜索直查 MySQL、排行榜查 MySQL 快照） |
| [WebSocket 连接] 大规模连接消耗服务端资源 | 限制单用户单连接；WebSocket 心跳 + 空闲超时断开；oj-judge 节点数按需扩容 |
| [大代码文件] 恶意提交超大代码 | 前端 Monaco Editor 不限制但后端校验代码长度上限（10MB） |
| [OJ 判题语言版本] C++/Java/Python3 环境版本 | 固定 Docker 镜像版本号，不跟随 latest；Dockerfile 锁定 gcc/openjdk/python3 版本 |

## 5. Flow 流程设计

### 5.1 判题主链路

```
User → Vue3 (Monaco Editor)
  │ POST /api/judge/submit {problemId, language, code}
  ▼
oj-judge SubmitController
  │ 1. 校验登录态 + 并发限制
  │ 2. INSERT submission (status=pending)
  │ 3. 发送 MQ 消息 (routingKey: judge.submit)
  ▼
RabbitMQ judge.queue
  │ 消费 → JudgeServiceImpl
  ▼
JudgeConsumer.onMessage(msg)
  │ 1. UPDATE submission SET status='running'
  │ 2. 获取题目详情 + 测试用例（通过 Feign → oj-system）
  │ 3. 创建临时目录，写入代码文件 + 测试用例文件
  │ 4. docker-java: createContainer(镜像, 资源限制, 卷挂载)
  │ 5. container.start() → waitForCompletion(timeout)
  │ 6. 收集 stdout/stderr/exitCode/资源使用
  │ 7. 判题结果分析（对比预期输出）
  │ 8. UPDATE submission SET status/result/time_used/...
  │ 9. 若 AC 且首次通过：ZADD leaderboard:all score userId
  │10. 发送 MQ 消息 (routingKey: judge.result.notify) → WebSocket 推送
  ▼
WebSocket → 前端实时更新判题结果面板
```

### 5.2 ES 同步链路

```
管理员 CRUD 题目/题单
  │
  ▼
ProblemController.save() / ProblemListController.save()
  │ 1. MySQL 写入成功
  │ 2. 发送 MQ (routingKey: es.sync.problem.create/update/delete)
  │ 3. 响应成功（ES 同步异步，不影响主流程响应速度）
  ▼
EsSyncConsumer.onMessage(msg)
  │ 1. 根据操作类型构建 IndexRequest / UpdateRequest / DeleteRequest
  │ 2. elasticsearchClient.index/update/delete
  │ 3. 成功 → ACK
  │ 4. 失败 → NACK → 死信队列 → 重试 → 告警
```

### 5.3 排行榜数据流

```
判题 AC (首次通过)
  │ ZADD leaderboard:all score userId           ← 实时更新 Redis
  │ ZADD leaderboard:week:{id} score userId
  │ ZADD leaderboard:month:{id} score userId
  ▼
前端请求排行榜 → 直接从 Redis ZREVRANGE 取 Top100
  │
  ▼
xxl-job (每小时/每天) → Redis ZRANGE → MySQL upsert   ← 定时持久化
```

## 6. 目录结构

```
h-oj
├── oj-gateway
│   └── src/main/java/com/example/gateway/
│       ├── OjGatewayApplication.java
│       ├── config/RouteConfig.java
│       ├── config/CorsConfig.java
│       └── filter/AuthGlobalFilter.java
│
├── oj-api
│   └── src/main/java/com/example/api/
│       ├── client/SystemClient.java
│       ├── client/JudgeClient.java
│       ├── dto/UserDTO.java
│       ├── dto/ProblemDTO.java
│       ├── dto/SubmissionDTO.java
│       ├── dto/ProblemListDTO.java
│       └── fallback/SystemClientFallback.java
│
├── oj-common
│   ├── oj-common-core/src/main/java/com/example/common/core/
│   │   ├── result/R.java
│   │   ├── exception/BusinessException.java
│   │   ├── exception/GlobalExceptionHandler.java
│   │   ├── constant/Constants.java
│   │   ├── constant/RedisKey.java
│   │   ├── constant/MqExchange.java
│   │   └── utils/IdGenerator.java
│   ├── oj-common-security/src/main/java/com/example/common/security/
│   │   ├── config/SecurityConfig.java
│   │   ├── filter/JwtAuthFilter.java
│   │   ├── annotation/RequireRole.java
│   │   ├── aspect/RoleAspect.java
│   │   └── util/JwtUtil.java
│   ├── oj-common-mybatis/src/main/java/com/example/common/mybatis/
│   │   ├── config/MybatisPlusConfig.java
│   │   └── handler/TimeMetaObjectHandler.java
│   ├── oj-common-redis/src/main/java/com/example/common/redis/
│   │   └── config/RedisConfig.java
│   ├── oj-common-rabbitmq/src/main/java/com/example/common/rabbitmq/
│   │   └── config/RabbitMqConfig.java
│   ├── oj-common-elsticsearch/src/main/java/com/example/common/es/
│   │   └── config/EsConfig.java
│   ├── oj-common-file/src/main/java/com/example/common/file/
│   │   ├── config/OssConfig.java
│   │   └── util/OssUtil.java
│   └── oj-common-swagger/src/main/java/com/example/common/swagger/
│       └── config/SwaggerConfig.java
│
├── oj-modules
│   ├── oj-system/src/main/java/com/example/system/
│   │   ├── OjSystemApplication.java
│   │   ├── controller/
│   │   │   ├── UserController.java
│   │   │   ├── ProblemController.java
│   │   │   ├── ProblemListController.java
│   │   │   ├── SearchController.java
│   │   │   ├── LeaderboardController.java
│   │   │   └── AdminController.java
│   │   ├── service/
│   │   │   ├── UserService.java
│   │   │   ├── ProblemService.java
│   │   │   ├── ProblemListService.java
│   │   │   ├── SearchService.java
│   │   │   ├── LeaderboardService.java
│   │   │   └── impl/
│   │   ├── mapper/
│   │   │   ├── UserMapper.java
│   │   │   ├── ProblemMapper.java
│   │   │   ├── TestCaseMapper.java
│   │   │   ├── TagMapper.java
│   │   │   ├── ProblemTagMapper.java
│   │   │   ├── ProblemListMapper.java
│   │   │   ├── ProblemListItemMapper.java
│   │   │   ├── SubmissionMapper.java
│   │   │   └── LeaderboardRecordMapper.java
│   │   ├── entity/
│   │   │   ├── User.java
│   │   │   ├── Problem.java
│   │   │   ├── TestCase.java
│   │   │   ├── Tag.java
│   │   │   ├── ProblemTag.java
│   │   │   ├── ProblemList.java
│   │   │   ├── ProblemListItem.java
│   │   │   ├── Submission.java
│   │   │   ├── ProblemListFavorite.java
│   │   │   └── LeaderboardRecord.java
│   │   ├── mq/
│   │   │   ├── EsSyncProducer.java
│   │   │   └── consumer/EsSyncConsumer.java
│   │   ├── config/
│   │   │   └── SystemConfig.java
│   │   └── enums/
│   │       ├── DifficultyEnum.java
│   │       ├── JudgeStatusEnum.java
│   │       └── ProblemListTypeEnum.java
│   │
│   ├── oj-judge/src/main/java/com/example/judge/
│   │   ├── OjJudgeApplication.java
│   │   ├── controller/
│   │   │   ├── SubmitController.java
│   │   │   └── WebSocketController.java
│   │   ├── service/
│   │   │   ├── JudgeService.java
│   │   │   └── impl/JudgeServiceImpl.java
│   │   ├── sandbox/
│   │   │   ├── DockerSandbox.java
│   │   │   ├── JavaSandbox.java
│   │   │   ├── CppSandbox.java
│   │   │   └── PythonSandbox.java
│   │   ├── mq/
│   │   │   └── JudgeConsumer.java
│   │   ├── ws/
│   │   │   ├── WebSocketConfig.java
│   │   │   └── JudgeWebSocketHandler.java
│   │   ├── mapper/
│   │   │   └── SubmissionMapper.java
│   │   ├── entity/Submission.java
│   │   └── config/JudgeConfig.java
│   │
│   ├── oj-job/src/main/java/com/example/job/
│   │   ├── OjJobApplication.java
│   │   ├── handler/
│   │   │   ├── LeaderboardPersistHandler.java
│   │   │   ├── LeaderboardResetHandler.java
│   │   │   └── EsReconciliationHandler.java
│   │   └── config/XxlJobConfig.java
│   │
│   └── oj-friend
│       └── src/main/java/com/example/friend/OjFriendApplication.java  (保留骨架)
│
└── oj-frontend/                   (Vue3 + TypeScript, 独立目录)
    ├── src/
    │   ├── views/
    │   │   ├── Home.vue
    │   │   ├── ProblemList.vue
    │   │   ├── ProblemDetail.vue
    │   │   ├── ProblemListBrowse.vue
    │   │   ├── ProblemListDetail.vue
    │   │   ├── PersonalCenter.vue
    │   │   ├── Leaderboard.vue
    │   │   └── admin/
    │   │       ├── ProblemManage.vue
    │   │       ├── ProblemListManage.vue
    │   │       ├── TagManage.vue
    │   │       └── UserManage.vue
    │   ├── components/
    │   │   ├── MonacoEditor.vue
    │   │   ├── ProblemTable.vue
    │   │   ├── JudgeResultPanel.vue
    │   │   ├── TagTree.vue
    │   │   └── SearchBar.vue
    │   ├── api/
    │   │   ├── user.ts
    │   │   ├── problem.ts
    │   │   ├── judge.ts
    │   │   ├── search.ts
    │   │   └── leaderboard.ts
    │   ├── store/
    │   │   └── user.ts
    │   ├── router/
    │   │   └── index.ts
    │   └── utils/
    │       ├── request.ts
    │       └── websocket.ts
    └── package.json
```

## 7. Prometheus 埋点方案

### 7.1 指标定义

| 指标名 | 类型 | 标签 | 说明 |
|--------|------|------|------|
| `oj_submit_total` | Counter | language, status | 代码提交总数 |
| `oj_judge_duration_seconds` | Histogram | language, status | 判题耗时分布 |
| `oj_judge_queue_size` | Gauge | | 判题队列堆积量 |
| `oj_active_websocket_connections` | Gauge | | 活跃 WS 连接数 |
| `oj_es_sync_duration_seconds` | Histogram | operation | ES 同步耗时 |
| `oj_es_sync_errors_total` | Counter | operation | ES 同步失败数 |
| `oj_api_requests_total` | Counter | method, path, status | API 请求总数 |
| `oj_api_request_duration_seconds` | Histogram | method, path | API 响应时间 |
| `oj_leaderboard_query_duration_seconds` | Histogram | type | 排行榜查询耗时 |
| `oj_cache_hit_ratio` | Gauge | cache_name | 缓存命中率 |
| `oj_docker_container_active` | Gauge | language | 活跃判题容器数 |

### 7.2 埋点方案

- `oj-api_requests_total` + `oj_api_request_duration_seconds`：在 Gateway 层通过 GlobalFilter 或在各服务通过 Spring Boot Actuator + Micrometer 自动采集，使用 `@Timed` 注解或 Filter 记录
- `oj_submit_total`：在 oj-judge SubmitController 中 `Counter.increment(language, "pending")`；在 JudgeConsumer 中增加 status 标签（accepted/wa/tle/...）
- `oj_judge_duration_seconds`：在 JudgeConsumer 判题执行前后记录 `System.nanoTime()` 差值
- `oj_judge_queue_size`：在 JudgeConsumer 中通过 `rabbitTemplate.execute(channel -> channel.queueDeclarePassive("judge.queue").getMessageCount())` 获取；或通过 RabbitMQ Management API 采集
- `oj_es_sync_duration_seconds` + `oj_es_sync_errors_total`：在 EsSyncConsumer 中记录
- `oj_cache_hit_ratio`：在 Redis 工具类中，每次查询记录 hit/miss，通过 AtomicLong 计数后暴露为 Gauge

### 7.3 暴露方式

- Spring Boot Actuator 暴露 `/actuator/prometheus` 端点
- 各模块 `application.yml` 中启用 `management.endpoints.web.exposure.include=health,info,prometheus`
- Prometheus Server 通过 Nacos 服务发现动态拉取目标

## 8. Open Questions

1. Nacos 配置中心的 namespace 和 group 命名规范待确认（当前骨架使用占位符）
2. 判题 Docker 镜像版本锁定的具体版本号（Java: openjdk 17 / C++: gcc 11 / Python3: python 3.10）
3. 前端项目是否与后端在同一 Git 仓库（建议 `oj-frontend/` 同级目录）
4. MySQL 分库策略：oj-system（用户/题目/题单）和 oj-judge（提交记录）是否共用一个库（建议共用，初期数据量小；表前缀区分 owner 模块）

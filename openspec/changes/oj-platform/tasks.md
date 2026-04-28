---
harness:
  doc_id: "openspec/changes/oj-platform/tasks"
  status: "approved"
  version: 1
  tasks:
    - task_id: "T001"
      status: "completed"
    - task_id: "T002"
      status: "pending"
    - task_id: "T003"
      status: "pending"
    - task_id: "T004"
      status: "pending"
    - task_id: "T005"
      status: "pending"
    - task_id: "T006"
      status: "pending"
    - task_id: "T007"
      status: "pending"
    - task_id: "T008"
      status: "pending"
    - task_id: "T009"
      status: "pending"
    - task_id: "T010"
      status: "completed"
    - task_id: "T011"
      status: "completed"
---

# 任务清单 — oj-platform

## 1. T001 公共基础层（oj-common 模块 Java 源码）

- [ ] 1.1 oj-common-core: 统一返回 `R<T>`、`BusinessException`、`GlobalExceptionHandler`、常量类 `Constants`/`RedisKey`/`MqExchange`
- [ ] 1.2 oj-common-security: `JwtUtil`（生成/解析 Token）、`JwtAuthFilter`（OncePerRequestFilter）、`@RequireRole` 注解、`RoleAspect` AOP 切面
- [ ] 1.3 oj-common-mybatis: `MybatisPlusConfig`（分页插件 PaginationInnerInterceptor）、`TimeMetaObjectHandler`（createTime/updateTime 自动填充）
- [ ] 1.4 oj-common-redis: `RedisConfig`（RedisTemplate fastjson2 序列化）; oj-common-rabbitmq: `RabbitMqConfig`（TopicExchange + Queue + Binding 声明 + 死信队列）
- [ ] 1.5 oj-common-elsticsearch: `EsConfig`（ElasticsearchClient Bean）; oj-common-file: `OssConfig` + `OssUtil`（上传/下载/签名URL）; oj-common-swagger: `SwaggerConfig`（GroupedOpenAPI 分组）

## 2. T002 接口层与网关（oj-api + oj-gateway）

- [ ] 2.1 oj-api: DTO 定义（`UserDTO`/`ProblemDTO`/`SubmissionDTO`/`ProblemListDTO`）、Feign 接口（`SystemClient`/`JudgeClient`）、降级实现
- [ ] 2.2 oj-gateway: `RouteConfig`（路由规则 `/api/system/**` → oj-system、`/api/judge/**` → oj-judge）、`CorsConfig`、`AuthGlobalFilter`（JWT 验证 + X-User-Id/X-User-Role Header 转发）

## 3. T003 用户系统（oj-system 注册/登录/个人/统计）

- [ ] 3.1 Entity 定义：`User`（含所有字段 + @TableField fill=INSERT_UPDATE）; Mapper: `UserMapper`（继承 BaseMapper）
- [ ] 3.2 注册/登录/登出: `AuthController` + `AuthService`（BCrypt 加密、JWT 生成、Redis session 缓存、登出清除 session）
- [ ] 3.3 个人信息: `UserController` + `UserService`（查看/编辑昵称/学校/简介、头像 OSS 上传、做题记录分页查询含状态筛选）
- [ ] 3.4 管理员功能: `AdminController` + `AdminService`（用户列表分页搜索、禁用/启用用户并清除会话）; 刷题统计: `StatsService`（Redis 热点缓存 + MySQL 回填、通过数/提交数/AC率/难度分布）

## 4. T004 题目管理（oj-system 题目 CRUD/标签/筛选/ES 同步）

- [ ] 4.1 Entity 定义: `Problem`/`TestCase`/`Tag`/`ProblemTag`/`Submission`; Mapper: 对应 BaseMapper
- [ ] 4.2 题目 CRUD: `ProblemController` + `ProblemService`（管理员创建/编辑/软删除、公开/私有、按标题/难度/标签多维度筛选分页、按提交数/通过数排序）
- [ ] 4.3 题目详情: 返回完整信息（题面 Markdown/限制/标签/通过率/用户历史提交摘要）; 测试用例管理: 在线增删改、批量 OSS ZIP 上传解析
- [ ] 4.4 标签体系: `TagController` + `TagService`（管理员增删标签、三类标签 algorithm/difficulty/source、题目多标签关联）
- [ ] 4.5 判题结果持久化: 提交记录 `Submission` 表读写; 热度计数器: 题目 `pass_count`/`submit_count` 原子更新（首次 AC 时通过数+1）

## 5. T005 题单系统（oj-system 题单 CRUD/进度/收藏/缓存）

- [ ] 5.1 Entity 定义: `ProblemList`/`ProblemListItem`/`ProblemListFavorite`; Mapper: 对应 BaseMapper
- [ ] 5.2 题单 CRUD: `ProblemListController` + `ProblemListService`（管理员创建/编辑/删除、四种类型、题目列表排序调整、题单浏览按类型+热度排序分页）
- [ ] 5.3 题单详情 + 收藏: 题目列表含用户完成状态标记、整体进度条（已通过/总题数）; 收藏/取消收藏、个人收藏列表

## 6. T006 搜索功能（ES 索引/搜索/建议/MQ 同步）

- [ ] 6.1 ES 索引管理: `problem` 索引 + `problem_list` 索引创建（含 IK 分词/Completion Suggester mapping）; MQ Producer: `EsSyncProducer`（题目/题单变更时发送消息）
- [ ] 6.2 搜索服务: `SearchController` + `SearchService`（ES Bool Query 全文搜索+高亮、难度/标签/通过率组合筛选、Completion Suggester 搜索建议、题单搜索、热度排序）
- [ ] 6.3 ES 同步 Consumer: `EsSyncConsumer`（消费 es.sync.* 消息，创建/更新/删除 ES 索引，失败→NACK→死信队列重试）; 监听 oj-system 题目/题单变更事件自动发 MQ

## 7. T007 排行榜（Redis Sorted Set + API）

- [ ] 7.1 排行榜服务: `LeaderboardController` + `LeaderboardService`（全站榜 ZREVRANGE Top100、周榜/月榜按周期 key 查询、题单榜按 listId 查询、个人排名查询含击败百分比）
- [ ] 7.2 判题 AC 触发排行榜更新: 在 JudgeConsumer 中判题 AC 且首次通过时 ZINCRBY/ZADD 更新全站/周/月/题单榜 Redis

## 8. T008 判题服务（oj-judge 提交/MQ 消费/沙箱/WebSocket）

- [ ] 8.1 Submit API: `SubmitController`（JWT 校验、同用户并发提交限制、空代码校验、保存 Submission status=pending、发送 MQ）
- [ ] 8.2 JudgeConsumer: 消费 `judge.queue` → 更新 status=running → Feign 获取题目+测试用例 → docker-java 创建容器编译执行 → 判题结果分析（对比预期输出）
- [ ] 8.3 DockerSandbox 实现: DockerJava 客户端配置、通用执行模板 `execute(code, language, timeLimit, memoryLimit, testCases)` → 返回结果列表; 子类: `JavaSandbox`（javac 编译+jvm 执行）/ `CppSandbox`（g++ 编译+执行）/ `PythonSandbox`（直接解释执行）
- [ ] 8.4 WebSocket 推送: `JudgeWebSocketHandler`（接收 judge.result.notify 消息 → 通过 WebSocket Session 推送到对应前端连接）; 判题结果查询接口（按 submissionId 查询）

## 9. T009 定时任务（oj-job xxl-job）

- [ ] 9.1 xxl-job Handler: `LeaderboardPersistHandler`（每小时 Redis ZRANGE → MySQL upsert leaderboard_record）、`LeaderboardResetHandler`（每周日/每月1日 重置对应周期榜 Redis key 并先持久化）、`EsReconciliationHandler`（每小时对比 MySQL 与 ES 数据差异、自动修复）

## 10. T010 前端 SPA（Vue3 + TypeScript + Monaco Editor）

- [x] 10.1 项目初始化: Vite + Vue3 + TypeScript + Vue Router + Pinia + Axios + Monaco Editor; 全局布局（导航栏 + 侧边栏 + 路由配置）、统一请求封装（Axios 拦截器 JWT Token 自动附带 + 401 跳转登录）
- [x] 10.2 首页: 搜索入口、推荐题单卡片流、热门题目列表、排行榜入口; 用户系统页面（登录/注册表单、个人中心/做题统计图表、做题记录列表）
- [x] 10.3 题目相关页面: 题目列表页（左侧标签树筛选 + 右侧表格分页/排序 + 顶部搜索栏）、题目详情页（Markdown 渲染、Monaco Editor 代码编辑器、语言选择器、提交按钮、WebSocket 判题结果面板实时更新）
- [x] 10.4 题单 + 搜索 + 排行榜页面: 题单列表（分类 Tab + 卡片流）、题单详情（题目表格含完成状态+进度条）、搜索页（结果高亮+筛选面板+排序）、排行榜（排名表格+周期切换）
- [x] 10.5 管理后台: 题目管理（表格+编辑表单+测试用例管理）、题单管理（表格+编辑表单+题目列表排序）、标签管理（分类+增删）、用户管理（列表+禁用/启用）

## 11. T011 Docker 判题镜像与集成验证

- [x] 11.1 判题 Docker 镜像 Dockerfile 编写（Java: openjdk 17-slim + 安全限制、C++: gcc 11 + g++、Python3: python 3.10-slim）; docker-compose.yml 中间件编排（MySQL 8 / Nacos / Redis 7 / RabbitMQ 3-management / ES 8 + IK）
- [x] 11.2 集成验证: 端到端测试（注册→登录→浏览题目→提交代码→判题结果 WebSocket 推送→排行榜更新→搜索验证）; API 文档检查（各服务 /swagger-ui.html 可访问）; 前端检查（Vue3 SPA 编译通过 + 9 页面路由正确）

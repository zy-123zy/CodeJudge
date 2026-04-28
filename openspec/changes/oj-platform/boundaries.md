---
harness:
  doc_id: "openspec/changes/oj-platform/boundaries"
  status: "drafting"
  version: 1
---

# 任务边界定义 — oj-platform

## Task 边界

### T001: 公共基础层（oj-common 模块 Java 源码）
- **包含**：oj-common-core（R/异常/常量）、oj-common-security（JWT/鉴权/角色）、oj-common-mybatis（分页/自动填充）、oj-common-redis（序列化配置）、oj-common-rabbitmq（交换机/队列/死信声明）、oj-common-elsticsearch（ES 客户端）、oj-common-file（OSS 工具）、oj-common-swagger（SpringDoc 配置）
- **不包含**：业务逻辑代码；不包含数据库 DDL（DDL 由各业务模块自行管理）
- **完成标准**：所有 9 个 common 模块有完整 Java 源码，IDE 编译通过
- **验收基准**：参见 `specs/common-foundation/spec.md` 中所有 Requirements
- **预估 Step 数**：5

### T002: 接口层与网关（oj-api + oj-gateway）
- **包含**：oj-api DTO 定义（User/Problem/Submission/ProblemList）、Feign 接口（SystemClient/JudgeClient）+ 降级实现；oj-gateway 路由配置、CORS、JWT 全局过滤器、用户信息 Header 转发
- **不包含**：业务实现代码；不包含限流/熔断（Sentinel 后续接入）
- **完成标准**：Gateway 能正确路由到各服务，无 Token 的受保护请求返回 401
- **验收基准**：参见 `specs/api-gateway/spec.md` 中所有 Requirements
- **预估 Step 数**：2

### T003: 用户系统（注册/登录/个人/统计/管理）
- **包含**：User Entity + Mapper、注册/登录/登出（BCrypt + JWT + Redis session）、个人信息 CRUD + 头像 OSS、做题记录查询含状态筛选、刷题统计（Redis 缓存 + MySQL）、管理员用户管理（列表/禁用/启用）
- **不包含**：第三方登录（OAuth/GitHub）；不包含 RBAC 多角色体系（仅 user/admin 两种）
- **完成标准**：用户可注册→登录→查看个人信息→查看做题记录→查看统计；管理员可禁用/启用用户
- **验收基准**：参见 `specs/user-system/spec.md` 中所有 Requirements
- **预估 Step 数**：4

### T004: 题目管理（CRUD/标签/筛选/ES 同步触发）
- **包含**：Problem/TestCase/Tag/ProblemTag/Submission Entity + Mapper、题目 CRUD（软删除/公开私有）、测试用例管理（在线编辑 + OSS 批量上传）、标签体系（三类标签 + 多对多关联）、分类浏览（难度/标签组合筛选+分页+排序）、题目详情（含用户历史提交）、提交记录持久化
- **不包含**：判题执行逻辑（由 T008 负责）；不包含 ES 索引写入（由 T006 Consumer 负责，T004 仅发送 MQ 消息）
- **完成标准**：管理员可创建/编辑/删除题目 + 测试用例 + 标签；用户可按多维度浏览题目
- **验收基准**：参见 `specs/problem-management/spec.md` 中所有 Requirements
- **预估 Step 数**：5

### T005: 题单系统（CRUD/进度/收藏/缓存）
- **包含**：ProblemList/ProblemListItem/ProblemListFavorite Entity + Mapper、题单 CRUD（含题目排序）、四种类型、题单浏览（类型筛选+热度排序）、题单详情（含用户完成状态+进度条）、收藏/取消收藏、热门题单 Redis 缓存
- **不包含**：题单排行榜（由 T007 负责）；不包含 ES 索引（关联 T006）
- **完成标准**：管理员可创建/编辑不同类型题单；用户可浏览/查看题单详情含完成状态/收藏题单
- **验收基准**：参见 `specs/problem-list-system/spec.md` 中所有 Requirements
- **预估 Step 数**：3

### T006: 搜索功能（ES 索引/搜索/建议/MQ 同步）
- **包含**：ES 索引 mapping 定义（problem + problem_list）、MQ Producer（EsSyncProducer）、SearchService（Bool Query 全文搜索+高亮、组合筛选、Completion Suggester、题单搜索、分页+排序）、EsSyncConsumer（消费同步消息→ES 索引更新、失败→死信队列）
- **不包含**：日志分析 ELK 平台搭建；不包含 ES 集群运维配置
- **完成标准**：用户可搜索题目（全文+高亮+筛选+排序）；搜索建议可自动补全；题目变更后 3s 内 ES 可查到
- **验收基准**：参见 `specs/search-functionality/spec.md` 中所有 Requirements
- **预估 Step 数**：3

### T007: 排行榜（Redis Sorted Set + API）
- **包含**：LeaderboardService（全站/周/月/题单榜 ZREVRANGE 查询、个人排名）、判题 AC 触发 ZINCRBY/ZADD 更新、API 接口（查询各类型排行榜 + 个人排名含击败百分比）
- **不包含**：排行榜持久化到 MySQL（由 T009 xxl-job 负责）；不包含题单进度榜 UI（由 T010 前端负责）
- **完成标准**：用户可查看全站榜/周榜/月榜 Top100 + 个人排名；判题 AC 后排行榜实时更新
- **验收基准**：参见 `specs/leaderboard/spec.md` 中所有 Requirements
- **预估 Step 数**：2

### T008: 判题服务（提交/MQ 消费/沙箱/WebSocket）
- **包含**：SubmitController（JWT + 并发限制 + 空代码校验）、JudgeConsumer（MQ 消费→status 流转→Feign 取题→docker-java 沙箱执行→结果分析）、DockerSandbox（Java/Cpp/Python 三种语言、CPU/内存/时间限制、网络禁用、非 root 运行）、WebSocket 实时推送、判题结果查询 API
- **不包含**：判题语言扩展（Go/JavaScript/C）；不包含分布式判题调度（仅单节点消费者，水平扩展由 MQ 竞争消费支持）
- **完成标准**：用户提交代码后可收到判题结果（AC/WA/TLE/MLE/RE/CE）并通过 WebSocket 实时看到状态变化
- **验收基准**：参见 `specs/judge-service/spec.md` 中所有 Requirements
- **预估 Step 数**：4

### T009: 定时任务（xxl-job）
- **包含**：xxl-job 配置 + Handler 实现（排行榜持久化每小时、周榜/月榜周期重置、ES 数据对账修复）
- **不包含**：xxl-job 管理台部署（运维层面）；不包含其他业务定时任务（后续扩展）
- **完成标准**：排行榜数据每小时持久化到 MySQL；周期榜按时重置；ES 对账任务可手动触发
- **验收基准**：参见 `specs/leaderboard/spec.md` 中"缓存策略"和"定时持久化"相关 Requirements
- **预估 Step 数**：1

### T010: 前端 SPA（Vue3 + TypeScript + Monaco Editor）
- **包含**：Vite 项目初始化、Vue Router + Pinia + Axios 封装、Monaco Editor 集成、全局布局（导航栏含角色菜单+路由配置）、首页/登录注册/个人中心/题目列表/题目详情/题单浏览/题单详情/搜索/排行榜/管理后台（题管理/题单管理/标签管理/用户管理）共 12 个页面
- **不包含**：SSR/SEO；不包含移动端适配（仅桌面端）；不包含竞赛/社交页面
- **完成标准**：所有 12 个页面可正常访问和交互，Monaco Editor 可编辑提交代码，WebSocket 实时接收判题结果，管理后台可 CRUD 题目/题单/标签/用户
- **验收基准**：参见 PRD 2.8 前端界面章节中所有页面定义；判题结果推送参考 `specs/judge-service/spec.md` WebSocket 场景
- **预估 Step 数**：5

### T011: Docker 判题镜像与集成验证
- **包含**：Java/C++/Python3 判题镜像 Dockerfile、docker-compose.yml（MySQL/Nacos/Redis/RabbitMQ/ES）、端到端集成测试（注册→登录→浏览→提交→判题→排行榜→搜索）、API 文档检查、前端编译检查
- **不包含**：CI/CD pipeline（Jenkins/GitHub Actions）；不包含生产环境 k8s 部署配置；不包含性能/压力测试
- **完成标准**：docker-compose up 后所有中间件可用；端到端流程走通；前端编译通过
- **验收基准**：参见各 spec 中对应场景，集成测试覆盖核心判题链路
- **预估 Step 数**：2

## 全局验证标准

- 所有接口须通过对应单元测试
- 代码覆盖率 >= 80%
- 所有模块编译通过（mvn clean compile）
- 判题核心链路（提交→判题→WebSocket 推送）端到端通过
- 搜索可查到新建题目（延迟 < 3s）
- 前端所有页面路由可正常访问

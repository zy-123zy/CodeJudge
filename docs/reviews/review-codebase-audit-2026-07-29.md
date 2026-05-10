# 代码审查报告 — 跨模块整体审计

| 项目 | 内容 |
|------|------|
| 审查日期 | 2026-07-29 |
| 审查范围 | 全项目逻辑与 Bug 排查(网关 / 鉴权 / 判题 / 排行榜 / 题单 / MQ / 沙箱) |
| 审查方式 | 静态代码阅读,未运行 |
| 分支 | dev |
| 问题总数 | 13(严重 3 / 中等 7 / 轻微 3) |

## 总体评价

整体架构完整:网关 JWT 鉴权 → 微服务 → MQ 异步判题 → Redis 排行榜 → ES 同步,分层清晰。存在 **1 个安全漏洞**(测试用例数据泄露)、**1 个会直接造成线上客诉的缺陷**(提交永久卡死)以及若干判题准确性问题。建议按文末「修复优先级」顺序处理。

---

## 🔴 严重问题(必须优先修复)

### ISSUE-001 内部判题接口泄露测试用例(数据泄露 / 越权)

- **文件**: `oj-modules/oj-system/src/main/java/com/example/system/controller/ProblemController.java:190-209`
- **关联**: `oj-gateway/src/main/java/com/example/gateway/filter/AuthGlobalFilter.java:47-48`
- **类别**: security / 越权

**问题**

`GET /api/problem/{id}/judge` 返回完整题目信息 + **全部测试用例(含预期输出)**,且未标注 `@RequireRole`:

```java
@GetMapping("/{id}/judge")          // 无 @RequireRole
public R<Map<String, Object>> getProblemForJudge(@PathVariable String id) {
    ...
    result.put("testCases", testCases);   // 泄露答案!
```

而网关白名单对 problem 路径采用 **前缀匹配** 放行:

```java
private static final List<String> PUBLIC_PATH_PREFIXES = Arrays.asList(
    "/api/problem/",   // ← /api/problem/{id}/judge 以此前缀开头 → 被判为公开路径
```

`isPublicPath("/api/problem/xxx/judge")` → `startsWith("/api/problem/")` 为 true → **跳过鉴权**。任意未登录用户访问 `GET /api/problem/任意ID/judge` 即可拿到所有测试用例的预期输出。同样地,`PUT/DELETE /api/problem/{id}` 等管理员接口也会被网关直接透传(虽有 `RoleAspect` 兜底,但分层设计本身已破损)。

**修复建议**

- 内部接口改用独立前缀(如 `/internal/problem/{id}/judge`),网关对 `/internal/**` 强制校验内部调用凭据或仅允许内网访问。
- 或网关白名单改为精确匹配公开接口,problem 的公开接口仅保留 `/api/problem/list`、`/api/problem/{id}`(GET 详情)。
- 即便保留原路径,也应在 `getProblemForJudge` 上加 `@RequireRole("admin")` 或单独的内部调用鉴权,不能裸暴露。

---

### ISSUE-002 logout 实际无效(会话未真正注销)

- **文件**: `oj-modules/oj-system/src/main/java/com/example/system/service/impl/AuthServiceImpl.java:115-120`
- **关联**: `oj-gateway/.../AuthGlobalFilter.java`、`oj-common/.../JwtAuthFilter.java`
- **类别**: logic / 安全语义

**问题**

`logout()` 删除了 Redis session,但整条鉴权链路只校验 JWT 签名 + 过期,**从不校验 Redis session 是否存在**。`login`/`register` 写入的 session 也从未被任何过滤器读取(死代码)。结果:用户登出后,旧 token 在 24 小时有效期内依然可用。

**修复建议** 二选一:
- 若需要「可主动登出」语义:在 `AuthGlobalFilter` 或 `JwtAuthFilter` 中增加 session 存在性校验(`redisTemplate.hasKey(RedisKey.sessionKey(userId))`)。
- 若采用纯无状态 JWT(不做 session 校验):删除 `login`/`register`/`logout` 中无用的 Redis session 读写,改为纯黑名单 / 不支持主动登出,并更新文档说明。

---

### ISSUE-003 JWT 密钥硬编码在源码中

- **文件**: `oj-common/oj-common-security/src/main/java/com/example/common/security/util/JwtUtil.java:31`
- **关联**: `oj-gateway/src/main/java/com/example/gateway/util/GatewayJwtUtil.java:21`
- **类别**: security / 凭据管理(违反 AGENTS.md「禁止硬编码真实凭据」)

**问题**

```java
private static final String DEFAULT_SECRET =
    "h-oj-jwt-secret-key-2024-summer-campus-recruitment-platform-64B";
```

`@Value("${jwt.secret:...}")` 的默认值同样是这个公开字符串。若生产环境未配置 `jwt.secret`,将回落到此公开密钥,任何人可伪造任意用户 / 管理员的 JWT(配合 ISSUE-001 可直接拿管理员权限)。

**修复建议**

- 移除源码中的默认密钥,启动时若 `jwt.secret` 未配置应**直接 fail-fast**,而非使用弱默认值。
- 密钥仅通过 Nacos / 环境变量注入。

---

## 🟠 中等问题(影响功能正确性)

### ISSUE-004 判题重试耗尽后,提交永久卡在 running

- **文件**: `oj-modules/oj-judge/src/main/java/com/example/judge/mq/JudgeConsumer.java:81-119`
- **关联**: `oj-common/oj-common-rabbitmq/.../RabbitMqConfig.java`(judgeDlxQueue 无消费者)
- **类别**: logic / 判题核心

**问题**

当 `judge()` 抛异常(如 Feign 取题目失败),重试 3 次后执行 `basicNack(..., false, false)` 进入死信队列 `judge.dlx`。但:

- `JudgeServiceImpl.judge()` 第 45 行每次进入都把状态置为 `running`;
- **全项目没有任何消费者监听 `judge.dlx`**(仅 `@RabbitListener(queues = JUDGE_QUEUE)`);
- `RabbitMqConfig` 也未给 `judgeDlxQueue` 配消费者。

结果:重试耗尽后 submission 永久停留在 `running`,用户侧表现为「提交一直判题中」。

**修复建议**

新增 `judge.dlx` 消费者,把 submission 兜底标记为 `error` / `system_error`,并通过 WebSocket / MQ 通知前端。

---

### ISSUE-005 判题队列 30min TTL 与手动重试机制冲突

- **文件**: `oj-common/oj-common-rabbitmq/.../RabbitMqConfig.java:43`
- **类别**: logic / MQ 配置

**问题**

`judgeQueue` 配置了 `x-message-ttl = 30 分钟`。消息在队列中积压超过 30 分钟会自动转投死信,而死信无人消费(见 ISSUE-004)。高峰积压时判题任务会静默丢失,且与 `JudgeConsumer` 的手动重试机制语义重叠。

**修复建议**

去掉队列级 `x-message-ttl`,TTL 语义交由 `JudgeConsumer` 的手动重试 + 死信统一管理;或显式区分「消息存活 TTL」与「重试上限」两种策略。

---

### ISSUE-006 沙箱 memoryUsed 恒为 0,MLE 永不触发

- **文件**: `oj-modules/oj-judge/src/main/java/com/example/judge/sandbox/DockerSandbox.java:183`(初始化)、`runInDocker` 全程未写入
- **关联**: `oj-modules/oj-judge/.../JudgeServiceImpl.java:107,119-122,138`
- **类别**: logic / 判题准确性

**问题**

`runInDocker` 初始化 `memoryUsed=0L` 后从未真正测量内存峰值。后果链:

- `JudgeServiceImpl` 的 `maxMemory` 恒为 0;
- 内存超限走的是容器 OOM Kill → `exitCode != 0` → 被判成 `re`(运行时错误);
- `JudgeServiceImpl.java:119-122` 的 `mle` 分支**永远不会命中**。

**修复建议**

通过 `docker stats` 采样或 cgroup memory.max_usage_inbytes 读取峰值内存,在 `runInDocker` 中真正写入 `memoryUsed`,并据此判 `mle`。

---

### ISSUE-007 超时阈值偏松 + timeUsed 被截断,显示与判定矛盾

- **文件**: `oj-modules/oj-judge/.../DockerSandbox.java:205,239`
- **类别**: logic / 判题准确性

**问题**

- `timeoutSeconds = timeLimitMs/1000 + 2`(向下取整再 +2s buffer)。对 `timeLimit=2000ms`,`timeout` 命令实际给 4 秒,一个跑 3 秒的代码不会被 kill → 报 AC(本应是 TLE)。
- `timeUsed = Math.min(timeUsed, timeLimitMs)` 把显示时间截断到时限值,导致「显示 2000ms 却 AC」的矛盾结果。

**修复建议**

`timeout` 用 `timeLimitMs` 向上取整(不加 2s 或仅加极小 buffer);展示的 `timeUsed` 不应截断,应反映真实墙上时间,TLE 判定基于真实耗时 vs 时限。

---

### ISSUE-008 用例循环 break 导致 maxTime 漏统计

- **文件**: `oj-modules/oj-judge/.../JudgeServiceImpl.java:111-141`
- **类别**: logic / 判题准确性

**问题**

遇到 `tle`/`mle`/`ce`/`re` 即 `break`,但 `maxTime`/`maxMemory` 的累加(137-140 行)在 break 之后**不执行**,出错用例及后续时间不计入。而 `wa` 分支不 break(行为不一致)。

**修复建议**

统一语义:若 OJ 惯例为「首个错误即终止」,则所有非 AC 状态 break 且不再累加;若需反映全程峰值,则不 break。当前实现两种语义混用。

---

### ISSUE-009 ProblemListServiceImpl.getProblemListDetail 存在死代码

- **文件**: `oj-modules/oj-system/.../ProblemListServiceImpl.java:218-247`
- **类别**: maintainability

**问题**

方法内局部变量 `passedCount` 计算后从未使用(方法只返回 `problemList`)。实际进度由 Controller 另调 `getProgress()`。冗余逻辑易误导后续维护者。

**修复建议**

删除该方法中未使用的进度计算逻辑,或将其合并到 `getProgress` 避免重复查询。

---

### ISSUE-010 跨服务分页 total 不可靠

- **文件**: `oj-modules/oj-system/.../UserServiceImpl.java:92-116`
- **类别**: logic / 数据一致性

**问题**

通过 Feign 拉提交记录后**估算** total:

```java
if (submissions.size() < pageSize) { /* 尾页精确 */ }
else { page.setTotal((long) pageNum * pageSize + 1); }   // 仅"至少"值
```

非尾页时 total 永远是 `pageNum*pageSize+1`,前端分页器会一直显示「还有下一页」,直到翻到真正尾页才收敛。

**修复建议**

在 `JudgeClient` 提供真实 count 接口,或返回带 total 的分页 DTO,避免估算。

---

## 🟡 轻微问题(代码质量)

### ISSUE-011 tagIds 空集合判断冗余

- **文件**: `oj-modules/oj-system/.../ProblemServiceImpl.java:126-127`
- 三元判空 + 随即 `if (isEmpty) = null`,可简化为一次判断。

### ISSUE-012 @Transactional 内混入 Redis 写入

- **文件**: `oj-modules/oj-system/.../AuthServiceImpl.java:44-79`(register)
- Redis `set` 不在事务回滚范围内,若 `insert` 后 Redis 写失败会留下脏数据。建议将 Redis 操作移出事务边界,或接受该弱一致并注释说明。

### ISSUE-013 JwtUtil.isExpired 逻辑冗余

- **文件**: `oj-common/oj-common-security/.../JwtUtil.java:136-143`
- `parseToken` 成功后再判 `expiration.before(now)` 是多余的(jjwt 已校验过期),且对非过期类异常会向上抛出。建议直接 `try/catch` 返回布尔。

---

## 修复优先级

| 优先级 | 问题编号 | 理由 |
|--------|----------|------|
| P0 | ISSUE-001 | 安全漏洞,测试用例(答案)对未登录用户裸暴露 |
| P0 | ISSUE-003 | 配合 001 可伪造管理员 JWT,放大危害 |
| P1 | ISSUE-004 | 会直接造成线上客诉(提交永久卡死) |
| P1 | ISSUE-006 / 007 / 008 | 判题准确性,对 OJ 属核心功能缺陷 |
| P2 | ISSUE-002 / 005 / 010 | 安全语义 / 资源丢失 / 体验问题 |
| P3 | ISSUE-009 / 011 / 012 / 013 | 代码质量,不影响功能 |

---

## 附:本次审查涉及的文件清单

- `oj-gateway/src/main/java/com/example/gateway/filter/AuthGlobalFilter.java`
- `oj-gateway/src/main/java/com/example/gateway/util/GatewayJwtUtil.java`
- `oj-common/oj-common-security/src/main/java/com/example/common/security/util/JwtUtil.java`
- `oj-common/oj-common-security/src/main/java/com/example/common/security/filter/JwtAuthFilter.java`
- `oj-common/oj-common-core/src/main/java/com/example/common/core/exception/GlobalExceptionHandler.java`
- `oj-common/oj-common-rabbitmq/src/main/java/com/example/common/rabbitmq/config/RabbitMqConfig.java`
- `oj-modules/oj-system/src/main/java/com/example/system/controller/ProblemController.java`
- `oj-modules/oj-system/src/main/java/com/example/system/controller/ProblemListController.java`
- `oj-modules/oj-system/src/main/java/com/example/system/service/impl/AuthServiceImpl.java`
- `oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemServiceImpl.java`
- `oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemListServiceImpl.java`
- `oj-modules/oj-system/src/main/java/com/example/system/service/impl/UserServiceImpl.java`
- `oj-modules/oj-judge/src/main/java/com/example/judge/mq/JudgeConsumer.java`
- `oj-modules/oj-judge/src/main/java/com/example/judge/service/impl/JudgeServiceImpl.java`
- `oj-modules/oj-judge/src/main/java/com/example/judge/sandbox/DockerSandbox.java`
- `oj-modules/oj-judge/src/main/java/com/example/judge/controller/SubmitController.java`

---

## 修复状态 (2026-07-29)

### 本轮新修复 (3 项)

| 编号 | 问题 | 修复动作 |
|------|------|----------|
| ISSUE-002 | logout 无效 | ✅ 实现 JWT Session 版本机制：JwtUtil 签发时嵌入 `jwt_version`，AuthServiceImpl.logout() 在 Redis 更新版本号，AuthGlobalFilter 校验 token 版本与 Redis 一致。Redis 故障时下行宽容。 |
| ISSUE-004 | 提交永久卡在 running | ✅ 发现已有 `JudgeDlxConsumer` 监听 `judge.dlx.queue`，为其补充状态校验（仅 running 状态覆盖为 system_error），删除误创建的重复 `DeadLetterConsumer.java`。 |
| ISSUE-010 | 跨服务分页 total 不可靠 | ✅ `SubmissionMapper` 新增 `countByUserId`，`JudgeResultController` 新增 `/user/{userId}/count` 内部接口，`JudgeClient` 新增 `countUserSubmissions` Feign 方法，`UserServiceImpl` 改为调用真实 count。 |

### 此前已修复 (10 项)

| 编号 | 问题 | 修复动作 |
|------|------|----------|
| ISSUE-001 | 内部接口泄露测试用例 | ✅ 已改为 `/internal/problem/{id}/judge`，网关精确匹配 `/api/problem/{id}` 放行详情，`/api/internal/**` 黑名单拦截 |
| ISSUE-003 | JWT 密钥硬编码 | ✅ 启动时 fail-fast：`requireSecretKey()` 若 `jwt.secret` 为空或不安全默认值直接抛 `IllegalStateException` |
| ISSUE-005 | 判题队列 30min TTL 冲突 | ✅ `RabbitMqConfig` 已移除 `x-message-ttl`，TTL 交由手动重试 + 死信统一管理 |
| ISSUE-006 | sandbox memoryUsed 恒为 0 | ✅ `DockerSandbox.java` 已通过 `docker stats --no-stream` 读取容器运行时峰值内存 |
| ISSUE-007 | 超时阈值偏松 + timeUsed 截断 | ✅ 超时改为 `ceil(ms/1000) + 1s` buffer，`timeUsed` 反映真实墙上时间不截断 |
| ISSUE-008 | break 导致 maxTime 漏统计 | ✅ `maxTime`/`maxMemory` 累加移至 `break` 之前，所有非 AC 状态统一 break |
| ISSUE-009 | ProblemListServiceImpl 死代码 | ✅ `ProblemListServiceImpl.getProblemListDetail` 已精简，移除无用 `passedCount` 逻辑 |
| ISSUE-011 | tagIds 空集合判断冗余 | ✅ `ProblemServiceImpl` 已简化为一次判空 |
| ISSUE-012 | @Transactional 混入 Redis 写入 | ✅ `AuthServiceImpl.register()` 已移除 Redis session 写入，改为纯无状态 JWT |
| ISSUE-013 | JwtUtil.isExpired 逻辑冗余 | ✅ 已改为 `parseToken` + `catch` 返回布尔，移除多余到期判断 |

### 修复统计

- 总问题数：13
- 本轮修复：3 项
- 此前已修复：10 项
- 剩余未修复：0 项 ✅

---

## 独立补充审查 (2026-07-29)

在全量代码审查过程中发现以下额外问题并修复：

### 新发现 + 已修复

| 编号 | 严重度 | 问题 | 修复动作 |
|------|--------|------|----------|
| R-01 | **HIGH** | `DeadLetterConsumer` 与已有 `JudgeDlxConsumer` 同时监听 `JUDGE_DLX_QUEUE`，消息被轮流消费 | ✅ 删除 `DeadLetterConsumer.java`，保留已有且更完善的 `JudgeDlxConsumer` |
| R-02 | **MEDIUM** | `JudgeDlxConsumer` 无状态校验，可能覆盖已完成判题的 submission | ✅ 新增 `selectById` + `status == "running"` 检查，仅 running 状态才覆盖 |
| R-03 | **MEDIUM** | `AdminServiceImpl.updateUserStatus` 中 `@Transactional` 内混入 Redis 删除操作 | ✅ Redis `delete` 改为 `TransactionSynchronization.afterCommit()` 回调 |
| R-04 | **MEDIUM** | `ProblemListServiceImpl` 的 `createProblemList`/`updateProblemList`/`deleteProblemList` 在 `@Transactional` 内发送 ES MQ 消息 + Redis 缓存清除 | ✅ 全部改为 `TransactionSynchronization.afterCommit()` 回调，避免事务回滚导致 ES/缓存脏数据 |
| R-05 | **LOW** | `ProblemListController.getProblemListDetail` 对同一 `problemListItem` 表查询 3 次 + N+1 加载题目 | ✅ 新增 `getProblemListDetailAggregated` 方法：单次查询 items → 批量加载 problems → 批量查 AC 状态 → 一次遍历构建完整结果 |
| R-06 | **LOW** | `UserMapper.selectPageByStatus` 使用 `#{status} IS NULL` hack 实现条件筛选 | ✅ 改为 MyBatis `<script>` + `<if>` 动态 SQL，更安全可读 |

### 复查未发现问题 (已验证正确)

| 编号 | 疑点 | 验证结论 |
|------|------|----------|
| V-01 | `EsSyncConsumer` switch 语句是否 fall-through | ✅ Java 14+ `case "x" -> {}` 箭头语法不穿透，每个分支独立 |
| V-02 | `DockerSandbox.waitContainerCmd` 超时是否生效 | ✅ `ResultCallback.awaitCompletion(timeout)` 方法生效 |
| V-03 | `JudgeDlxConsumer.onJudgeComplete(language=null)` 是否影响逻辑 | ✅ `onJudgeComplete` 内部不使用 language 参数 |
| V-04 | `SecurityConfig` 公开 `/api/problem/**` 是否有安全风险 | ✅ Gateway 层已做鉴权，微服务层为二次防线 |
| V-05 | `ProblemMapper.selectPageWithFilter` `$` 占位符 SQL 注入 | ✅ `orderBy`/`orderDir` 已通过白名单 `ALLOWED_ORDER_FIELDS`/`ALLOWED_ORDER_DIRS` 校验 |

### 已知不改的权衡

| 编号 | 问题 | 不改原因 |
|------|------|----------|
| KN-01 | WebSocket JWT 校验不检查 `jwtVersion`（登出后 WebSocket 仍有效） | WebSocket 为短连接（连接→等待结果→断开），过期风险极低 |
| KN-02 | `DockerSandbox` 使用 `StatsCollectedException` 异常控流 | docker-java API 局限，属于 pragmat 的已知方案 |

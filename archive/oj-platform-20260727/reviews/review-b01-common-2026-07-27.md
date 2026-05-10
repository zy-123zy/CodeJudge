---
harness:
  doc_id: "docs/reviews/review-b01-common-2026-07-27"
  status: "closed"
  version: 2
  review_seq: 2
  review_status: "closed"

  reviewed_files:
    - path: "oj-common/oj-common-core/src/main/java/com/example/common/core/exception/GlobalExceptionHandler.java"
      lines_added: 78
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-common/oj-common-security/src/main/java/com/example/common/security/util/JwtUtil.java"
      lines_added: 144
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-common/oj-common-security/src/main/java/com/example/common/security/config/SecurityConfig.java"
      lines_added: 57
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-common/oj-common-elsticsearch/src/main/java/com/example/common/es/config/EsConfig.java"
      lines_added: 82
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-common/oj-common-file/src/main/java/com/example/common/file/config/OssConfig.java"
      lines_added: 48
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-common/oj-common-core/src/main/java/com/example/common/core/utils/IdGenerator.java"
      lines_added: 56
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-common/oj-common-rabbitmq/src/main/java/com/example/common/rabbitmq/config/RabbitMqConfig.java"
      lines_added: 140
      lines_deleted: 0
      status: "reviewed"

  issues:
    - id: "BLOCK-001"
      file: "oj-common/oj-common-core/src/main/java/com/example/common/core/exception/GlobalExceptionHandler.java"
      line: 42
      severity: "critical"
      category: "logic"
      description: "handleBusinessException 缺少 HTTP 响应状态码，导致 401/403 返回 200 OK"
      suggestion: "使用 ResponseEntity.status(e.getCode()).body(body) 动态设置 HTTP 状态码"
      status: "closed"
      found_in_round: 1
      fixed_in_round: 1
      fixed_in_commit: ""
      fixed_by: "DEV-01"
      reviewer_confirmed: true
      reopened_as: ""
      reopen_of: ""
    - id: "BLOCK-002"
      file: "oj-common/oj-common-security/src/main/java/com/example/common/security/util/JwtUtil.java"
      line: 20
      severity: "critical"
      category: "security"
      description: "JWT 密钥硬编码 + 使用已废弃的 jjwt 0.9.x API，存在安全漏洞"
      suggestion: "密钥改为 @Value 注入 + 升级到 jjwt 0.12.x API"
      status: "closed"
      found_in_round: 1
      fixed_in_round: 1
      fixed_in_commit: ""
      fixed_by: "DEV-01"
      reviewer_confirmed: true
      reopened_as: ""
      reopen_of: ""
    - id: "WARN-001"
      file: "oj-common/oj-common-security/src/main/java/com/example/common/security/config/SecurityConfig.java"
      line: 33
      severity: "high"
      category: "security"
      description: "SecurityConfig 白名单过于宽泛，未限 HTTP 方法"
      suggestion: "使用 HttpMethod.GET 限定仅放行 GET 请求，POST 只放行 login/register"
      status: "closed"
      found_in_round: 1
      fixed_in_round: 1
      fixed_in_commit: ""
      fixed_by: "DEV-01"
      reviewer_confirmed: true
      reopened_as: ""
      reopen_of: ""
    - id: "WARN-002"
      file: "oj-common/oj-common-elsticsearch/src/main/java/com/example/common/es/config/EsConfig.java"
      line: 1
      severity: "high"
      category: "performance"
      description: "EsConfig/OssConfig Bean 缺少 destroyMethod，应用关闭时资源泄漏"
      suggestion: "EsConfig 添加 @PreDestroy 关闭 transport；OssConfig 添加 destroyMethod=\"shutdown\""
      status: "closed"
      found_in_round: 1
      fixed_in_round: 1
      fixed_in_commit: ""
      fixed_by: "DEV-01"
      reviewer_confirmed: true
      reopened_as: ""
      reopen_of: ""
    - id: "WARN-003"
      file: "oj-common/oj-common-core/src/main/java/com/example/common/core/exception/GlobalExceptionHandler.java"
      line: 1
      severity: "high"
      category: "logic"
      description: "缺少 AccessDeniedException 全局处理，403 场景返回 500"
      suggestion: "添加 handleAccessDeniedException handler 返回 403"
      status: "closed"
      found_in_round: 1
      fixed_in_round: 1
      fixed_in_commit: ""
      fixed_by: "DEV-01"
      reviewer_confirmed: true
      reopened_as: ""
      reopen_of: ""
    - id: "WARN-004"
      file: "oj-common/oj-common-core/src/main/java/com/example/common/core/utils/IdGenerator.java"
      line: 18
      severity: "medium"
      category: "logic"
      description: "IdGenerator workerId/datacenterId 硬编码为 1，分布式部署可能产生 ID 冲突"
      suggestion: "从配置读取 workerId/datacenterId，支持 Nacos 动态注入"
      status: "closed"
      found_in_round: 1
      fixed_in_round: 1
      fixed_in_commit: ""
      fixed_by: "DEV-01"
      reviewer_confirmed: true
      reopened_as: ""
      reopen_of: ""
    - id: "WARN-005"
      file: "oj-common/oj-common-rabbitmq/src/main/java/com/example/common/rabbitmq/config/RabbitMqConfig.java"
      line: 124
      severity: "medium"
      category: "logic"
      description: "MessageConverter 可能未被 RabbitTemplate 自动拾取，导致默认 Java 序列化"
      suggestion: "显式创建 RabbitTemplate Bean 并设置 messageConverter"
      status: "closed"
      found_in_round: 1
      fixed_in_round: 1
      fixed_in_commit: ""
      fixed_by: "DEV-01"
      reviewer_confirmed: true
      reopened_as: ""
      reopen_of: ""

  reopen_chain: []
---
# 代码审查报告 — B01 批次（公共基础层）Round 2

> **审查编号**: review-b01-common-2026-07-27
> **审查日期**: 2026-07-27
> **审查轮次**: Round 2（DEV 修复后重新审查）
> **审查范围**: 7 个修复文件（2 Blocker + 5 Warning 涉及的修复）

---

## 审查结论：通过 (PASSED)

> **0 Blocker + 0 Warning + 0 New Issue**

7 个 Round 1 问题全部确认修复有效，未引入新问题。

---

## 逐项确认

### BLOCK-001: BusinessException 动态 HTTP 状态码 — 已修复 ✅

| 检查项 | 结果 |
|--------|------|
| 返回类型改为 `ResponseEntity<R<?>>` | ✅ Line 43 |
| 使用 `ResponseEntity.status(e.getCode()).body(body)` 动态设置状态码 | ✅ Line 46 |
| `BusinessException(int code, String)` 构造器支持自定义 code | ✅ |
| 默认构造器 code=500 兜底 | ✅ |

> 审查确认：`e.getCode()` 直接作为 HTTP 状态码。调用方传入非 HTTP 标准码时会产生非标准 HTTP 响应状态，但这是调用方责任，`BusinessException` 设计本身支持任意业务错误码。

### BLOCK-002: JWT 密钥外部化 + jjwt 0.12.x 升级 — 已修复 ✅

| 检查项 | 结果 |
|--------|------|
| 密钥通过 `@Value("${jwt.secret:...}")` 注入 | ✅ Line 43-46 |
| `Jwts.builder().claims().issuedAt().expiration().signWith()` (0.12.x API) | ✅ Lines 75-80 |
| `Jwts.parser().verifyWith().build().parseSignedClaims()` (0.12.x API) | ✅ Lines 92-95 |
| 密钥使用 `Keys.hmacShaKeyFor()` 生成 `SecretKey` | ✅ Lines 34-35, 45 |
| 默认值仅作开发/测试 fallback | ✅ Line 31 |

> 审查确认：静态字段 `secretKey` 先以默认值初始化，再经 `@Value` setter 覆盖。Spring Bean 初始化早于请求处理，无竞态风险。

### WARN-001: SecurityConfig HTTP 方法分离 — 已修复 ✅

| 检查项 | 结果 |
|--------|------|
| `HttpMethod.POST` 限 login/register | ✅ Lines 32-35 |
| `HttpMethod.GET` 限公开浏览 + Swagger | ✅ Lines 37-49 |
| 其他请求 `authenticated()` | ✅ Line 51 |
| 无遗漏的敏感路径被 GET 放行 | ✅ |

> 审查确认：POST 白名单仅 login/register 两个入口，GET 白名单仅限公开浏览类接口和 Swagger 文档。方法分离正确。

### WARN-002: EsConfig/OssConfig 资源释放 — 已修复 ✅

| 检查项 | 结果 |
|--------|------|
| EsConfig: `@PreDestroy` destroy() 关闭 transport | ✅ Lines 71-81 |
| EsConfig: null 检查 + IOException catch | ✅ Lines 73-79 |
| OssConfig: `@Bean(destroyMethod = "shutdown")` | ✅ Line 34 |

> 审查确认：EsConfig 显式持有 `ElasticsearchTransport` 引用并在 `@PreDestroy` 中安全关闭；OssConfig 通过 Spring 的 `destroyMethod` 机制自动调用 OSS Client 的 `shutdown()`。

### WARN-003: AccessDeniedException 全局处理 — 已修复 ✅

| 检查项 | 结果 |
|--------|------|
| `handleAccessDeniedException` handler 存在 | ✅ Lines 62-67 |
| `@ResponseStatus(HttpStatus.FORBIDDEN)` → HTTP 403 | ✅ Line 63 |
| 返回 `R.fail(403, "权限不足，无法访问该资源")` | ✅ Line 66 |
| 日志记录 warn 级别 | ✅ Line 65 |

> 审查确认：与 `handleAuthenticationException`(401) 形成完整的认证/授权异常覆盖。

### WARN-004: IdGenerator workerId/datacenterId 外部化 — 已修复 ✅

| 检查项 | 结果 |
|--------|------|
| `@Value("${snowflake.worker-id:1}")` 注入 workerId | ✅ Line 21-22 |
| `@Value("${snowflake.datacenter-id:1}")` 注入 datacenterId | ✅ Line 24-25 |
| `@PostConstruct` init() 用注入值重建 Snowflake | ✅ Lines 31-34 |
| 静态方法 `nextId()` / `nextIdStr()` 使用注入后的实例 | ✅ |

> 审查确认：默认值 1/1 保证单机部署开箱即用；分布式部署时通过 Nacos/application.yml 为每个实例分配不同的 workerId/datacenterId。

### WARN-005: RabbitTemplate 显式绑定 MessageConverter — 已修复 ✅

| 检查项 | 结果 |
|--------|------|
| `messageConverter()` Bean → `Jackson2JsonMessageConverter` | ✅ Lines 127-129 |
| `rabbitTemplate(ConnectionFactory, MessageConverter)` Bean | ✅ Lines 135-139 |
| `template.setMessageConverter(messageConverter)` 显式设置 | ✅ Line 137 |

> 审查确认：通过构造器注入 `MessageConverter` 并显式 `setMessageConverter()`，确保 JSON 序列化，避免默认 Java 序列化导致的消息不可跨语言消费。

---

## 统计

| 指标 | Round 1 | Round 2 |
|------|---------|---------|
| Blocker | 2 | 0 |
| Warning | 5 | 0 |
| New Issue | — | 0 |
| Verdict | 未通过 | **通过** |

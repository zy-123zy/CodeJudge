# Common Foundation 能力规格

## ADDED Requirements

### Requirement: 统一返回结构
系统 SHALL 提供统一 API 返回结构 `R<T>`，包含 `code`（状态码）、`message`（消息）、`data`（泛型数据）、`timestamp`（时间戳）四个字段。

#### Scenario: 成功响应返回200与数据
- **WHEN** API 调用成功
- **THEN** 返回 `code=200`，`message="success"`，`data` 包含业务数据

#### Scenario: 业务异常返回对应错误码
- **WHEN** 发生业务异常（如参数校验失败）
- **THEN** 返回对应业务错误码、描述信息，`data=null`

#### Scenario: 系统异常返回500
- **WHEN** 发生未捕获的系统异常
- **THEN** 全局异常处理器捕获，返回 `code=500`，`message="系统内部错误"`

### Requirement: 全局异常处理
系统 SHALL 通过 `@RestControllerAdvice` 全局异常处理器统一处理所有异常，返回统一结构 `R`；SHALL 覆盖参数校验异常 `MethodArgumentNotValidException`、业务异常 `BusinessException`、认证异常 `AuthenticationException`。

#### Scenario: 参数校验失败返回400
- **WHEN** 请求参数不符合 `@Valid` 校验规则
- **THEN** 返回 `code=400`，`message` 包含具体字段校验错误信息

#### Scenario: 自定义业务异常携带错误码
- **WHEN** 业务层抛出 `BusinessException(code, message)`
- **THEN** 返回对应的自定义错误码和消息

### Requirement: JWT 鉴权过滤器
oj-common-security 模块 SHALL 提供 JWT 鉴权过滤器，解析请求头 `Authorization: Bearer <token>`，验证签名与有效期；验证通过后将用户 ID 与角色信息写入 `SecurityContextHolder`。

#### Scenario: 有效 Token 放行
- **WHEN** 请求携带有效 JWT Token
- **THEN** 过滤器解析 Token，设置 SecurityContext，请求继续传递

#### Scenario: 无效或过期 Token 返回401
- **WHEN** 请求携带无效签名或已过期的 Token
- **THEN** 返回 `code=401`，`message="未授权"`

#### Scenario: 缺少 Token 返回401
- **WHEN** 请求没有 `Authorization` 头
- **THEN** 返回 `code=401`，`message="未授权"`

### Requirement: 角色权限校验
系统 SHALL 提供 `@RequireRole` 注解，标记在 Controller 方法上声明所需角色；通过 AOP 切面在方法执行前校验当前用户角色，不满足则返回 403。

#### Scenario: 管理员访问管理接口
- **WHEN** 用户角色为 `admin` 且接口声明 `@RequireRole("admin")`
- **THEN** 允许访问

#### Scenario: 普通用户访问管理接口返回403
- **WHEN** 用户角色为 `user` 且接口声明 `@RequireRole("admin")`
- **THEN** 返回 `code=403`，`message="无权限"`

### Requirement: MyBatis-Plus 自动填充
oj-common-mybatis 模块 SHALL 配置 `MetaObjectHandler`，自动填充实体 `createTime`（插入时当前时间）和 `updateTime`（插入/更新时当前时间）字段。

#### Scenario: 插入记录自动填充时间
- **WHEN** 插入一条实体记录
- **THEN** `createTime` 和 `updateTime` 自动设置为当前时间

#### Scenario: 更新记录自动刷新updateTime
- **WHEN** 更新一条实体记录
- **THEN** `updateTime` 自动更新为当前时间，`createTime` 不变

### Requirement: MyBatis-Plus 分页配置
系统 SHALL 配置 MyBatis-Plus 分页插件 `PaginationInnerInterceptor`，支持物理分页查询。

#### Scenario: 分页查询题目列表
- **WHEN** 调用 `Page<T>` 分页查询
- **THEN** 返回指定页的数据，包含 `total`、`pages`、`current`、`size` 等分页信息

### Requirement: Redis 序列化封装
oj-common-redis 模块 SHALL 配置 `RedisTemplate<String, Object>`，使用 fastjson2 进行 JSON 序列化/反序列化。

#### Scenario: 缓存对象到Redis
- **WHEN** 调用 `redisTemplate.opsForValue().set(key, object, duration)`
- **THEN** 对象以 fastjson2 JSON 格式存入 Redis，过期后自动删除

#### Scenario: 从Redis读取缓存对象
- **WHEN** 调用 `redisTemplate.opsForValue().get(key)`
- **THEN** 返回反序列化后的 Java 对象，key 不存在时返回 null

### Requirement: RabbitMQ 配置封装
oj-common-rabbitmq 模块 SHALL 声明项目所需交换机（Topic Exchange）、队列、绑定关系；SHALL 配置 Jackson 消息序列化；SHALL 配置死信队列用于消费失败重试。

#### Scenario: 发送判题消息到队列
- **WHEN** 业务模块发送判题消息到 `oj.judge.submit` Topic Exchange
- **THEN** 消息路由到 `judge.queue`，消费者收到消息后执行判题

#### Scenario: 消费失败消息进入死信队列
- **WHEN** 消费者处理消息失败（抛出异常或 NACK）
- **THEN** 消息进入死信队列 `judge.dlx`，用于人工排查或定时重试

### Requirement: ES 客户端配置
oj-common-elsticsearch 模块 SHALL 配置 `ElasticsearchClient` 连接 ES 集群；SHALL 提供索引操作工具类。

#### Scenario: 连接ES并执行搜索
- **WHEN** 业务模块调用 ES 客户端搜索
- **THEN** 返回匹配结果，包含分页和高亮信息

### Requirement: OSS 文件操作封装
oj-common-file 模块 SHALL 封装阿里云 OSS 上传/下载/删除操作；SHALL 支持生成带签名的临时访问 URL。

#### Scenario: 上传头像图片到OSS
- **WHEN** 调用上传方法传入文件流和路径
- **THEN** 文件上传到 OSS 指定路径，返回可访问的 URL

#### Scenario: 生成临时签名URL
- **WHEN** 调用方法生成签名 URL（有效期可配置）
- **THEN** 返回带签名的临时访问链接

### Requirement: SpringDoc OpenAPI 配置
oj-common-swagger 模块 SHALL 配置 SpringDoc OpenAPI 3.0，按模块分组生成 API 文档。

#### Scenario: 访问Swagger UI
- **WHEN** 访问服务 `/swagger-ui.html`
- **THEN** 展示该服务所有 API 接口文档，支持在线测试

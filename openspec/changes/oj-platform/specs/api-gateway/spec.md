# API 网关 能力规格

## ADDED Requirements

### Requirement: 路由转发
oj-gateway SHALL 配置 Spring Cloud Gateway 路由规则，将不同路径前缀转发到对应微服务：`/api/system/**` → oj-system、`/api/judge/**` → oj-judge。

#### Scenario: 请求路由到正确服务
- **WHEN** 客户端请求 `/api/system/user/login`
- **THEN** Gateway 将请求转发到 oj-system 服务的 `/user/login` 接口

#### Scenario: 服务不可用时返回503
- **WHEN** 目标微服务不可达（如 oj-judge 宕机）
- **THEN** Gateway 返回 503 给客户端，提示服务暂不可用

### Requirement: JWT 验证
Gateway SHALL 对需要认证的路径（非公开接口如登录/注册/搜索/题目浏览）进行 JWT Token 验证；未携带有效 Token 的请求 SHALL 返回 401。

#### Scenario: 公开接口放行
- **WHEN** 客户端请求 `/api/system/user/login` 或 `/api/system/problem/search`
- **THEN** Gateway 不校验 JWT，直接转发

#### Scenario: 受保护接口需 Token
- **WHEN** 客户端请求 `/api/judge/submit` 且携带有效 Token
- **THEN** Gateway 验证通过，将 userId 通过 Header 转发给下游服务

#### Scenario: 受保护接口无 Token 返回401
- **WHEN** 客户端请求 `/api/judge/submit` 且无 Token
- **THEN** Gateway 返回 401

### Requirement: CORS 处理
Gateway SHALL 配置 CORS 跨域访问策略，允许前端域名（如 `http://localhost:5173`）的请求。

#### Scenario: 前端跨域预检
- **WHEN** 前端发送 OPTIONS 预检请求
- **THEN** Gateway 返回允许的 CORS 头（Access-Control-Allow-Origin / Methods / Headers），允许正式请求通过

### Requirement: 请求转发增强
Gateway SHALL 在转发请求时将解析后的用户信息（userId、role）通过自定义 Header（`X-User-Id`、`X-User-Role`）传递给下游服务，下游服务可直接使用不重复解析 JWT。

#### Scenario: 下游服务获取用户信息
- **WHEN** Gateway 转发携带用户 ID 的请求
- **THEN** 下游服务从 `X-User-Id` Header 获取当前用户 ID，业务逻辑中直接使用

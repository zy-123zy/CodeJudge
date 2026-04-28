---
harness:
  doc_id: "docs/steps/oj-platform/T002-02-gateway"
  status: "completed"
  version: 1
  task_id: "T002"
  step_index: 2
  step_name: "oj-gateway 路由/CORS/全局鉴权过滤器"
  developer: ""
  scope:
    allowed_dirs:
      - "oj-gateway/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-gateway/src/main/java/com/example/gateway/config/RouteConfig.java"
        - "oj-gateway/src/main/java/com/example/gateway/config/CorsConfig.java"
        - "oj-gateway/src/main/java/com/example/gateway/filter/AuthGlobalFilter.java"
      modify: []
      delete: []
    forbidden_dirs:
      - "oj-modules/"
      - "oj-api/"
      - "oj-common/"
  thresholds:
    max_files: 3
    max_lines: 250
  todo_list:
    - id: "TODO-01"
      content: "创建 RouteConfig：定义路由规则 /api/system/** -> oj-system、/api/judge/** -> oj-judge、/api/job/** -> oj-job，使用 Nacos 服务发现 lb:// 负载均衡"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-gateway/src/main/java/com/example/gateway/config/RouteConfig.java"
      unit_test_todo_ids: []
    - id: "TODO-02"
      content: "创建 CorsConfig：配置跨域允许的来源/方法/头、允许携带凭证 Access-Control-Allow-Credentials、CORS 预检请求处理"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-gateway/src/main/java/com/example/gateway/config/CorsConfig.java"
      unit_test_todo_ids: []
    - id: "TODO-03"
      content: "创建 AuthGlobalFilter（GlobalFilter）：校验 Authorization: Bearer <token>、调用 JwtUtil 验证与解析、提取 userId 和 role、添加到 X-User-Id/X-User-Role Header 转发到下游服务，公开路径（注册/登录/公开浏览/搜索）跳过鉴权直接透传"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-gateway/src/main/java/com/example/gateway/filter/AuthGlobalFilter.java"
      unit_test_todo_ids: ["TODO-03-UT"]
    - id: "TODO-04"
      content: "编写单元测试覆盖网关路由断言与过滤器逻辑"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: ["TODO-03-UT"]
  checkpoint:
    last_completed_todo_idx: 3
    generated_files:
      - "oj-gateway/src/main/java/com/example/gateway/config/RouteConfig.java"
      - "oj-gateway/src/main/java/com/example/gateway/config/CorsConfig.java"
      - "oj-gateway/src/main/java/com/example/gateway/filter/AuthGlobalFilter.java"
      - "oj-gateway/src/test/java/com/example/gateway/filter/AuthGlobalFilterTest.java"
---

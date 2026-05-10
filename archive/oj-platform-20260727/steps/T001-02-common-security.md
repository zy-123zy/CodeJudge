---
harness:
  doc_id: "docs/steps/oj-platform/T001-02-common-security"
  status: "completed"
  version: 3
  task_id: "T001"
  step_index: 2
  step_name: "oj-common-security JWT 鉴权与角色校验"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-common/oj-common-security/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-common/oj-common-security/src/main/java/com/example/common/security/util/JwtUtil.java"
        - "oj-common/oj-common-security/src/main/java/com/example/common/security/filter/JwtAuthFilter.java"
        - "oj-common/oj-common-security/src/main/java/com/example/common/security/annotation/RequireRole.java"
        - "oj-common/oj-common-security/src/main/java/com/example/common/security/aspect/RoleAspect.java"
        - "oj-common/oj-common-security/src/main/java/com/example/common/security/config/SecurityConfig.java"
      modify: []
      delete: []
    forbidden_dirs:
      - "oj-modules/"
      - "oj-gateway/"
      - "oj-api/"
  thresholds:
    max_files: 5
    max_lines: 250
  todo_list:
    - id: "TODO-01"
      content: "创建 JwtUtil：生成 Token（含 userId/role/expireAt）、解析 Token 返回 Claims、验证签名与过期"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-common/oj-common-security/src/main/java/com/example/common/security/util/JwtUtil.java"
      unit_test_todo_ids: ["TODO-01-UT"]
    - id: "TODO-02"
      content: "创建 JwtAuthFilter（OncePerRequestFilter）：解析 Authorization: Bearer <token>、验证 JWT、设置 SecurityContextHolder（含 userId 和 role）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-common/oj-common-security/src/main/java/com/example/common/security/filter/JwtAuthFilter.java"
      unit_test_todo_ids: ["TODO-02-UT"]
    - id: "TODO-03"
      content: "创建 RequireRole 注解 + RoleAspect AOP 切面：校验 SecurityContext 中的 role 是否匹配注解声明值，不匹配返回 403"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-common/oj-common-security/src/main/java/com/example/common/security/annotation/RequireRole.java"
        - "oj-common/oj-common-security/src/main/java/com/example/common/security/aspect/RoleAspect.java"
      unit_test_todo_ids: ["TODO-03-UT"]
    - id: "TODO-04"
      content: "创建 SecurityConfig：注册 JwtAuthFilter 到 FilterChain、配置公开路径白名单（登录/注册/搜索/题目浏览）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-common/oj-common-security/src/main/java/com/example/common/security/config/SecurityConfig.java"
      unit_test_todo_ids: []
    - id: "TODO-05"
      content: "编写单元测试覆盖 JWT 生成/解析/过期/角色校验"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: ["TODO-01-UT", "TODO-02-UT", "TODO-03-UT"]
  checkpoint:
    last_completed_todo_idx: 4
    generated_files:
      - "oj-common/oj-common-security/src/main/java/com/example/common/security/util/JwtUtil.java"
      - "oj-common/oj-common-security/src/main/java/com/example/common/security/filter/JwtAuthFilter.java"
      - "oj-common/oj-common-security/src/main/java/com/example/common/security/annotation/RequireRole.java"
      - "oj-common/oj-common-security/src/main/java/com/example/common/security/aspect/RoleAspect.java"
      - "oj-common/oj-common-security/src/main/java/com/example/common/security/config/SecurityConfig.java"
      - "oj-common/oj-common-security/src/test/java/com/example/common/security/util/JwtUtilTest.java"
      - "oj-common/oj-common-security/src/test/java/com/example/common/security/filter/JwtAuthFilterTest.java"
      - "oj-common/oj-common-security/src/test/java/com/example/common/security/aspect/RoleAspectTest.java"
---

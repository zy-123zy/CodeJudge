---
harness:
  doc_id: "docs/steps/oj-platform/T003-02-auth-controller-service"
  status: "completed"
  version: 1
  task_id: "T003"
  step_index: 2
  step_name: "注册/登录/登出 Controller 与 Service"
  developer: ""
  scope:
    allowed_dirs:
      - "oj-modules/oj-system/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-modules/oj-system/src/main/java/com/example/system/controller/AuthController.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/AuthService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/AuthServiceImpl.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/config/SystemConfig.java"
      modify: []
      delete: []
    forbidden_dirs:
      - "oj-modules/oj-judge/"
      - "oj-modules/oj-job/"
      - "oj-modules/oj-friend/"
      - "oj-gateway/"
      - "oj-api/"
      - "oj-common/"
  thresholds:
    max_files: 4
    max_lines: 250
  todo_list:
    - id: "TODO-01"
      content: "创建 AuthService 接口 + AuthServiceImpl：register（用户名唯一校验/BCrypt 加密/默认角色 user/保存 User）、login（用户名+密码验证/BCrypt 匹配/生成 JWT/Redis session 缓存 key=session:{userId} TTL=24h/返回 token+userInfo）、logout（Redis delete session key）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/service/AuthService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/AuthServiceImpl.java"
      unit_test_todo_ids: ["TODO-01-UT"]
    - id: "TODO-02"
      content: "创建 AuthController：POST /user/register（接收 RegisterReq）、POST /user/login（接收 LoginReq 返回 LoginResp 含 token+userInfo）、POST /user/logout（校验 JWT + 清除 Redis session）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/controller/AuthController.java"
      unit_test_todo_ids: ["TODO-02-UT"]
    - id: "TODO-03"
      content: "创建 SystemConfig：注入 BCryptPasswordEncoder Bean、配置 TransmittableThreadLocal 上下文传递 userId/requestId"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/config/SystemConfig.java"
      unit_test_todo_ids: []
    - id: "TODO-04"
      content: "编写单元测试覆盖注册（成功/用户名重复）、登录（成功/错误密码/不存在用户）、登出"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: ["TODO-01-UT", "TODO-02-UT"]
  checkpoint:
    last_completed_todo_idx: 3
    generated_files:
      - "oj-modules/oj-system/src/main/java/com/example/system/service/AuthService.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/AuthServiceImpl.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/controller/AuthController.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/config/SystemConfig.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/dto/RegisterReq.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/dto/LoginReq.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/dto/LoginResp.java"
      - "oj-modules/oj-system/src/test/java/com/example/system/service/impl/AuthServiceImplTest.java"
---

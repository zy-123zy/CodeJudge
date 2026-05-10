---
harness:
  doc_id: "docs/steps/oj-platform/T003-04-admin-user-management"
  status: "completed"
  version: 1
  task_id: "T003"
  step_index: 4
  step_name: "管理员用户管理功能"
  developer: ""
  scope:
    allowed_dirs:
      - "oj-modules/oj-system/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-modules/oj-system/src/main/java/com/example/system/controller/AdminController.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/AdminService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/AdminServiceImpl.java"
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
    max_files: 3
    max_lines: 200
  todo_list:
    - id: "TODO-01"
      content: "创建 AdminService + AdminServiceImpl：listUsers（用户名/角色/状态组合筛选分页查询）、updateUserStatus（禁用→Redis delete session 清除会话、启用状态切换）、getUserDetail（管理员查看完整用户信息）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/service/AdminService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/AdminServiceImpl.java"
      unit_test_todo_ids: ["TODO-01-UT"]
    - id: "TODO-02"
      content: "创建 AdminController：GET /admin/users（分页查询）、GET /admin/users/{id}（查看详情）、PUT /admin/users/{id}/status（禁用/启用），所有方法标注 @RequireRole(\"admin\")"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/controller/AdminController.java"
      unit_test_todo_ids: ["TODO-02-UT"]
    - id: "TODO-03"
      content: "编写单元测试覆盖管理员用户列表查询/禁用启用/角色校验（非 admin 返回 403）"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: ["TODO-01-UT", "TODO-02-UT"]
  checkpoint:
    last_completed_todo_idx: 2
    generated_files:
      - "oj-modules/oj-system/src/main/java/com/example/system/service/AdminService.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/AdminServiceImpl.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/controller/AdminController.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/dto/AdminUserListReq.java"
      - "oj-modules/oj-system/src/test/java/com/example/system/service/impl/AdminServiceImplTest.java"
---

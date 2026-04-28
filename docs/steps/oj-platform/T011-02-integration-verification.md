---
harness:
  doc_id: "docs/steps/oj-platform/T011-02-integration-verification"
  status: "completed"
  version: 1
  task_id: "T011"
  step_index: 2
  step_name: "集成验证与端到端测试"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "tests/"
    allowed_files:
      create: []
      modify: []
      delete: []
    forbidden_dirs:
      - "oj-common/"
      - "oj-modules/"
      - "oj-gateway/"
      - "oj-api/"
  thresholds:
    max_files: 0
    max_lines: 0
  todo_list:
    - id: "TODO-01"
      content: "执行端到端测试流程验证：注册新用户 → 登录获取 Token → 浏览题目列表（筛选+搜索+分页）→ 查看题目详情 → 提交代码 → WebSocket 实时接收判题结果（pending→running→accepted/wa/tle）→ 查看排行榜更新 → 搜索验证新建题目 3s 内可查到 → 管理员创建/编辑题目+测试用例+标签 → 创建题单 → 用户收藏题单"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: []
    - id: "TODO-02"
      content: "API 文档检查：各服务 Swagger UI 可访问检查（oj-system /swagger-ui.html、oj-judge /swagger-ui.html、oj-job /swagger-ui.html）"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: []
    - id: "TODO-03"
      content: "前端检查：npm run build 编译通过无 Error/Warning、所有 12 个路由页面可通过 URL 正常访问、管理后台页面 admin 可见/normal user 不可见"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: []
  checkpoint:
    last_completed_todo_idx: 2
    generated_files: []
---

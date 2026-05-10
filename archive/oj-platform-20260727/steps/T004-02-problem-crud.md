---
harness:
  doc_id: "docs/steps/oj-platform/T004-02-problem-crud"
  status: "completed"
  version: 1
  task_id: "T004"
  step_index: 2
  step_name: "题目 CRUD 与多维度筛选"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-modules/oj-system/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-modules/oj-system/src/main/java/com/example/system/service/ProblemService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemServiceImpl.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/controller/ProblemController.java"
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
    max_lines: 300
  todo_list:
    - id: "TODO-01"
      content: "创建 ProblemService + ProblemServiceImpl：createProblem（管理员创建/设置 isPublic/保存）、updateProblem（管理员编辑/更新字段）、deleteProblem（软删除设置 is_deleted=1）、listProblems（公开+未删除、按 title 模糊搜索/difficulty 筛选/tags 组合筛选、分页 Page<Problem>、按 passCount/submitCount/createTime 动态排序）、getProblemById（查询详情含标签列表）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/service/ProblemService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemServiceImpl.java"
      unit_test_todo_ids: ["TODO-01-UT"]
    - id: "TODO-02"
      content: "创建 ProblemController：GET /problem/list（题目列表分页+筛选）、GET /problem/{id}（题目详情）、POST /problem（管理员创建）、PUT /problem/{id}（管理员编辑）、DELETE /problem/{id}（管理员软删除），创建/编辑/删除标注 @RequireRole(\"admin\")"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/controller/ProblemController.java"
      unit_test_todo_ids: ["TODO-02-UT"]
    - id: "TODO-03"
      content: "编写单元测试覆盖题目 CRUD（创建/编辑/删除/列表筛选/排序/软删除后列表不可见）"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: ["TODO-01-UT", "TODO-02-UT"]
  checkpoint:
    last_completed_todo_idx: 3
    generated_files:
      - "oj-modules/oj-system/src/main/java/com/example/system/service/ProblemService.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemServiceImpl.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/controller/ProblemController.java"
      - "oj-modules/oj-system/src/test/java/com/example/system/service/impl/ProblemServiceImplTest.java"
---

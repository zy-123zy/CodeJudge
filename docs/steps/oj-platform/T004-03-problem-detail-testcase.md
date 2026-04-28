---
harness:
  doc_id: "docs/steps/oj-platform/T004-03-problem-detail-testcase"
  status: "completed"
  version: 1
  task_id: "T004"
  step_index: 3
  step_name: "题目详情与测试用例管理"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-modules/oj-system/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-modules/oj-system/src/main/java/com/example/system/service/TestCaseService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/TestCaseServiceImpl.java"
      modify:
        - "oj-modules/oj-system/src/main/java/com/example/system/service/ProblemService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemServiceImpl.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/controller/ProblemController.java"
      delete: []
    forbidden_dirs:
      - "oj-modules/oj-judge/"
      - "oj-modules/oj-job/"
      - "oj-modules/oj-friend/"
      - "oj-gateway/"
      - "oj-api/"
      - "oj-common/"
  thresholds:
    max_files: 5
    max_lines: 250
  todo_list:
    - id: "TODO-01"
      content: "扩充 ProblemService：getProblemDetail（返回完整信息：题面 Markdown/限制条件/标签列表/通过率 passCount/submitCount/用户历史提交摘要（最近 5 次 status+timeUsed））"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/service/ProblemService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemServiceImpl.java"
      unit_test_todo_ids: ["TODO-01-UT"]
    - id: "TODO-02"
      content: "创建 TestCaseService + TestCaseServiceImpl：getTestCasesByProblemId（按 sortOrder 排序）、addTestCase（在线单个新增 input/expectedOutput）、updateTestCase（编辑）、deleteTestCase（删除）、batchUploadTestCases（接收 OSS ZIP 文件 URL 下载解压解析 input/output 文件对批量入库）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/service/TestCaseService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/TestCaseServiceImpl.java"
      unit_test_todo_ids: ["TODO-02-UT"]
    - id: "TODO-03"
      content: "扩充 ProblemController：GET /problem/{id}/test-cases（管理员获取测试用例列表）、POST /problem/{id}/test-case（新增用例）、PUT /problem/test-case/{id}（编辑用例）、DELETE /problem/test-case/{id}（删除用例）、POST /problem/{id}/test-cases/batch（批量上传，接收 OSS URL），均标注 @RequireRole(\"admin\")"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/controller/ProblemController.java"
      unit_test_todo_ids: []
    - id: "TODO-04"
      content: "编写单元测试覆盖题目详情含用户提交摘要、测试用例增删改查、批量上传解析"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: ["TODO-01-UT", "TODO-02-UT"]
  checkpoint:
    last_completed_todo_idx: 4
    generated_files:
      - "oj-modules/oj-system/src/main/java/com/example/system/service/TestCaseService.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/TestCaseServiceImpl.java"
      - "oj-modules/oj-system/src/test/java/com/example/system/service/impl/TestCaseServiceImplTest.java"
---

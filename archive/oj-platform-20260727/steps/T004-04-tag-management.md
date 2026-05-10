---
harness:
  doc_id: "docs/steps/oj-platform/T004-04-tag-management"
  status: "completed"
  version: 1
  task_id: "T004"
  step_index: 4
  step_name: "标签体系管理"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-modules/oj-system/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-modules/oj-system/src/main/java/com/example/system/controller/TagController.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/TagService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/TagServiceImpl.java"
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
      content: "创建 TagService + TagServiceImpl：createTag（管理员新增标签 name+category 三类 algorithm/difficulty/source）、deleteTag（删除标签及关联的 problem_tag 记录）、listAllTags（按 category 分组返回所有标签树结构供前端筛选）、addProblemTag（给题目添加标签关联）、removeProblemTag（移除题目标签关联）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/service/TagService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/TagServiceImpl.java"
      unit_test_todo_ids: ["TODO-01-UT"]
    - id: "TODO-02"
      content: "创建 TagController：POST /tag（管理员创建标签）、DELETE /tag/{id}（管理员删除标签）、GET /tags（所有标签树结构），创建/删除标注 @RequireRole(\"admin\")"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/controller/TagController.java"
      unit_test_todo_ids: ["TODO-02-UT"]
    - id: "TODO-03"
      content: "编写单元测试覆盖标签增删、分类分组、题目多标签关联"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: ["TODO-01-UT", "TODO-02-UT"]
  checkpoint:
    last_completed_todo_idx: 3
    generated_files:
      - "oj-modules/oj-system/src/main/java/com/example/system/service/TagService.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/TagServiceImpl.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/controller/TagController.java"
      - "oj-modules/oj-system/src/test/java/com/example/system/service/impl/TagServiceImplTest.java"
---

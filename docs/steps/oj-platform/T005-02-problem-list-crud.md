---
harness:
  doc_id: "docs/steps/oj-platform/T005-02-problem-list-crud"
  status: "completed"
  version: 1
  task_id: "T005"
  step_index: 2
  step_name: "题单 CRUD 与浏览功能"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-modules/oj-system/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-modules/oj-system/src/main/java/com/example/system/service/ProblemListService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemListServiceImpl.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/controller/ProblemListController.java"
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
      content: "创建 ProblemListService + ProblemListServiceImpl：createProblemList（管理员创建/设置 type/name/description/coverUrl）、updateProblemList（管理员编辑字段）、deleteProblemList（软删除）、browseProblemLists（按 type 分类筛选、按 completeCount 热度降序、分页）、getHotProblemLists（Redis 缓存 key=problem:list:hot:{type}，未命中查 MySQL 并回填缓存 TTL=5min）、updateProblemListItems（调整题目列表中的题目和排序: 先删旧关联后批量 Insert sortOrder）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/service/ProblemListService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemListServiceImpl.java"
      unit_test_todo_ids: ["TODO-01-UT"]
    - id: "TODO-02"
      content: "创建 ProblemListController：GET /problem-list（题单列表浏览）、GET /problem-list/hot（热门题单缓存接口）、POST /problem-list（管理员创建）、PUT /problem-list/{id}（管理员编辑含题目列表排序）、DELETE /problem-list/{id}（管理员软删除），创建/编辑/删除标注 @RequireRole(\"admin\")"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/controller/ProblemListController.java"
      unit_test_todo_ids: ["TODO-02-UT"]
    - id: "TODO-03"
      content: "编写单元测试覆盖题单 CRUD/类型筛选/热度排序/热门缓存/题目列表排序调整"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: ["TODO-01-UT", "TODO-02-UT"]
  checkpoint:
    last_completed_todo_idx: 2
    generated_files:
      - "oj-modules/oj-system/src/main/java/com/example/system/service/ProblemListService.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemListServiceImpl.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/controller/ProblemListController.java"
      - "oj-modules/oj-system/src/test/java/com/example/system/service/impl/ProblemListServiceImplTest.java"
---

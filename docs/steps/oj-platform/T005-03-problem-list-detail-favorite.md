---
harness:
  doc_id: "docs/steps/oj-platform/T005-03-problem-list-detail-favorite"
  status: "completed"
  version: 1
  task_id: "T005"
  step_index: 3
  step_name: "题单详情/进度/收藏功能"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-modules/oj-system/src/main/java/"
      - "tests/"
    allowed_files:
      create: []
      modify:
        - "oj-modules/oj-system/src/main/java/com/example/system/service/ProblemListService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemListServiceImpl.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/controller/ProblemListController.java"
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
      content: "扩充 ProblemListService：getProblemListDetail（返回题单基本信息和题目列表，每道题目附带当前登录用户完成状态标记 hasSolved，Redis 缓存 key=problem-list:progress:{listId}:{userId} 计算整体进度条 passedCount/totalCount）、favoriteProblemList（用户收藏，先查唯一索引防重复）、unfavoriteProblemList（取消收藏）、getUserFavorites（分页查询用户收藏题单列表）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/service/ProblemListService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemListServiceImpl.java"
      unit_test_todo_ids: ["TODO-01-UT"]
    - id: "TODO-02"
      content: "扩充 ProblemListController：GET /problem-list/{id}（题单详情含用户完成状态+进度）、POST /problem-list/{id}/favorite（收藏，标注 JWT 鉴权）、DELETE /problem-list/{id}/favorite（取消收藏）、GET /user/favorites（收藏列表）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/controller/ProblemListController.java"
      unit_test_todo_ids: ["TODO-02-UT"]
    - id: "TODO-03"
      content: "编写单元测试覆盖题单详情+用户完成状态标记、收藏/取消收藏/收藏列表、进度条计算"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: ["TODO-01-UT", "TODO-02-UT"]
  checkpoint:
    last_completed_todo_idx: 2
    generated_files:
      - "oj-modules/oj-system/src/main/java/com/example/system/service/ProblemListService.java (modified)"
      - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemListServiceImpl.java (modified)"
      - "oj-modules/oj-system/src/main/java/com/example/system/controller/ProblemListController.java (modified)"
      - "oj-modules/oj-system/src/test/java/com/example/system/service/impl/ProblemListServiceImplTest.java (modified)"
---

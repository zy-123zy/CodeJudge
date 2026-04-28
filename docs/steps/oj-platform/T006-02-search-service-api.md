---
harness:
  doc_id: "docs/steps/oj-platform/T006-02-search-service-api"
  status: "completed"
  version: 1
  task_id: "T006"
  step_index: 2
  step_name: "搜索服务 API"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-modules/oj-system/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-modules/oj-system/src/main/java/com/example/system/controller/SearchController.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/SearchService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/SearchServiceImpl.java"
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
      content: "创建 SearchService + SearchServiceImpl：searchProblems（ES Bool Query 处理 keyword 全文搜索（matchQuery title+description IK 分词）、高亮 highlight（title/description + preTags/postTags）、组合筛选 filter（difficulty term、tags term、passRate range）、分页 from+size、多字段排序 score/passCount/createTime）；searchSuggest（Completion Suggester prefix 匹配 title.suggest 字段返回 Top10 建议词）；searchProblemLists（bool query name+description + type filter + completeCount 排序）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/service/SearchService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/SearchServiceImpl.java"
      unit_test_todo_ids: ["TODO-01-UT"]
    - id: "TODO-02"
      content: "创建 SearchController：GET /search/problem（keyword/difficulty/tags/pageNum/pageSize/sortBy 参数）、GET /search/suggest（keyword prefix 搜索建议）、GET /search/problem-list（keyword/type/pageNum/pageSize 参数），均为公开访问"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/controller/SearchController.java"
      unit_test_todo_ids: []
    - id: "TODO-03"
      content: "编写单元测试覆盖 ES Bool Query 搜索、筛选+排序、高亮返回、Completion Suggester 建议词"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: ["TODO-01-UT"]
  checkpoint:
    last_completed_todo_idx: 2
    generated_files:
      - "oj-modules/oj-system/src/main/java/com/example/system/service/SearchService.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/SearchServiceImpl.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/controller/SearchController.java"
      - "oj-modules/oj-system/src/test/java/com/example/system/service/impl/SearchServiceImplTest.java"
---

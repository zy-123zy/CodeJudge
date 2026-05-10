---
harness:
  doc_id: "docs/steps/oj-platform/T003-03-user-profile-stats"
  status: "completed"
  version: 1
  task_id: "T003"
  step_index: 3
  step_name: "个人信息与刷题统计"
  developer: ""
  scope:
    allowed_dirs:
      - "oj-modules/oj-system/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-modules/oj-system/src/main/java/com/example/system/controller/UserController.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/UserService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/UserServiceImpl.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/StatsService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/StatsServiceImpl.java"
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
    max_files: 5
    max_lines: 300
  todo_list:
    - id: "TODO-01"
      content: "创建 UserService + UserServiceImpl：获取个人信息 getById、修改昵称/学校/简介 updateInfo、头像 OSS 上传 updateAvatar（调用 OssUtil.upload 返回 URL）、做题记录分页查询 getUserSubmissions（支持按 status 筛选）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/service/UserService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/UserServiceImpl.java"
      unit_test_todo_ids: ["TODO-01-UT"]
    - id: "TODO-02"
      content: "创建 UserController：GET /user/info、PUT /user/info、POST /user/avatar（multipart/form-data 上传）、GET /user/submissions（分页+status 筛选）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/controller/UserController.java"
      unit_test_todo_ids: ["TODO-02-UT"]
    - id: "TODO-03"
      content: "创建 StatsService + StatsServiceImpl：getUserStats（先从 Redis key=user:stats:{userId} 查询 Hash 缓存、未命中则查 MySQL 用户统计汇总并回填缓存 TTL=30min）、统计指标：passCount/submitCount/acRate(通过数/提交数)/difficultyDistribution(三种难度各自通过数)"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/service/StatsService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/StatsServiceImpl.java"
      unit_test_todo_ids: ["TODO-03-UT"]
    - id: "TODO-04"
      content: "编写单元测试覆盖个人信息查询/修改、做题记录分页查询、统计缓存命中与回填"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: ["TODO-01-UT", "TODO-02-UT", "TODO-03-UT"]
  checkpoint:
    last_completed_todo_idx: 3
    generated_files:
      - "oj-modules/oj-system/src/main/java/com/example/system/service/UserService.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/UserServiceImpl.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/controller/UserController.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/service/StatsService.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/StatsServiceImpl.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/dto/UserUpdateReq.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/dto/UserStatsResp.java"
      - "oj-modules/oj-system/src/test/java/com/example/system/service/impl/UserServiceImplTest.java"
      - "oj-modules/oj-system/src/test/java/com/example/system/service/impl/StatsServiceImplTest.java"
---

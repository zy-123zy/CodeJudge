---
harness:
  doc_id: "docs/steps/oj-platform/T007-01-leaderboard-api"
  status: "completed"
  version: 1
  task_id: "T007"
  step_index: 1
  step_name: "排行榜 Redis Sorted Set + API"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-modules/oj-system/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-modules/oj-system/src/main/java/com/example/system/controller/LeaderboardController.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/LeaderboardService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/LeaderboardServiceImpl.java"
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
    max_lines: 250
  todo_list:
    - id: "TODO-01"
      content: "创建 LeaderboardService + LeaderboardServiceImpl：getAllLeaderboard（Redis ZREVRANGE leaderboard:all 0 99 WITHSCORES 返回 Top100 含 userId+score，批量查询 UserMapper 补全 nickname/avatarUrl）、getPeriodLeaderboard(type=week/month，计算 weekId/monthId 拼接 key ZREVRANGE 查询）、getProblemListLeaderboard(listId, ZREVRANGE leaderboard:problem-list:{listId})、getSelfRank(userId, 查各榜 ZREVRANK 返回排名+ZSCORE 返回分数，计算击败百分比=100*(ZCOUNT(score, -inf, myScore)-1)/ZCOUNT(总人数))"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/service/LeaderboardService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/LeaderboardServiceImpl.java"
      unit_test_todo_ids: ["TODO-01-UT"]
    - id: "TODO-02"
      content: "创建 LeaderboardController：GET /leaderboard（全站榜 Top100）、GET /leaderboard/{type}（week/month 周期榜）、GET /leaderboard/self（个人排名含击败百分比，JWT 鉴权）、GET /leaderboard/problem-list/{id}（题单榜），前三个公开访问"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/controller/LeaderboardController.java"
      unit_test_todo_ids: ["TODO-02-UT"]
    - id: "TODO-03"
      content: "编写单元测试覆盖全站榜/周榜/月榜/题单榜查询、个人排名计算、击败百分比"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: ["TODO-01-UT", "TODO-02-UT"]
  checkpoint:
    last_completed_todo_idx: 2
    generated_files:
      - "oj-modules/oj-system/src/main/java/com/example/system/service/LeaderboardService.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/LeaderboardServiceImpl.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/controller/LeaderboardController.java"
      - "oj-modules/oj-system/src/test/java/com/example/system/service/impl/LeaderboardServiceImplTest.java"
---

---
harness:
  doc_id: "docs/steps/oj-platform/T009-01-xxl-job-handlers"
  status: "completed"
  version: 1
  task_id: "T009"
  step_index: 1
  step_name: "xxl-job 定时任务 Handler 实现"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-modules/oj-job/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-modules/oj-job/src/main/java/com/example/job/config/XxlJobConfig.java"
        - "oj-modules/oj-job/src/main/java/com/example/job/handler/LeaderboardPersistHandler.java"
        - "oj-modules/oj-job/src/main/java/com/example/job/handler/LeaderboardResetHandler.java"
        - "oj-modules/oj-job/src/main/java/com/example/job/handler/EsReconciliationHandler.java"
      modify: []
      delete: []
    forbidden_dirs:
      - "oj-modules/oj-system/"
      - "oj-modules/oj-judge/"
      - "oj-modules/oj-friend/"
      - "oj-gateway/"
      - "oj-api/"
      - "oj-common/"
  thresholds:
    max_files: 4
    max_lines: 250
  todo_list:
    - id: "TODO-01"
      content: "创建 XxlJobConfig：配置 XxlJobSpringExecutor Bean（adminAddresses/appname/accessToken/port/logPath/logRetentionDays）注入配置项"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-job/src/main/java/com/example/job/config/XxlJobConfig.java"
      unit_test_todo_ids: []
    - id: "TODO-02"
      content: "创建 LeaderboardPersistHandler（@XxlJob(\"leaderboardPersistHandler\")，Cron 每小时）：ZRANGE leaderboard:all/leaderboard:week:{id}/leaderboard:month:{id}/leaderboard:problem-list:{id} → UPSERT leaderboard_record（ON DUPLICATE KEY UPDATE score,rank_num,record_time），失败重试 3 次 + 告警日志"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-job/src/main/java/com/example/job/handler/LeaderboardPersistHandler.java"
      unit_test_todo_ids: ["TODO-02-UT"]
    - id: "TODO-03"
      content: "创建 LeaderboardResetHandler（@XxlJob(\"leaderboardResetHandler\")，Cron 每周日 23:59 + 每月最后一天 23:59）：先调用 persist 持久化当前周期榜数据 → DEL leaderboard:week:{oldId} 或 DEL leaderboard:month:{oldId} → 初始化新的空 Sorted Set 等待新周期数据写入"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-job/src/main/java/com/example/job/handler/LeaderboardResetHandler.java"
      unit_test_todo_ids: ["TODO-03-UT"]
    - id: "TODO-04"
      content: "创建 EsReconciliationHandler（@XxlJob(\"esReconciliationHandler\")，Cron 每小时）：对比 MySQL problem 表与 ES problem 索引数据差异（分页遍历 MySQL IDs vs ES scroll 扫描 IDs），发现差异自动同步修复（ES 缺失则补索引、ES 多余则删索引、不一致则更新），记录差异数量到日志并可通过 xxl-job 管控台手动触发"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-job/src/main/java/com/example/job/handler/EsReconciliationHandler.java"
      unit_test_todo_ids: ["TODO-04-UT"]
    - id: "TODO-05"
      content: "编写单元测试覆盖排行榜持久化（Redis→MySQL）、周期重置、ES 对账修复"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: ["TODO-02-UT", "TODO-03-UT", "TODO-04-UT"]
  checkpoint:
    last_completed_todo_idx: 4
    generated_files:
      - "oj-modules/oj-job/src/main/java/com/example/job/config/XxlJobConfig.java"
      - "oj-modules/oj-job/src/main/java/com/example/job/handler/LeaderboardPersistHandler.java"
      - "oj-modules/oj-job/src/main/java/com/example/job/handler/LeaderboardResetHandler.java"
      - "oj-modules/oj-job/src/main/java/com/example/job/handler/EsReconciliationHandler.java"
      - "oj-modules/oj-job/src/test/java/com/example/job/handler/LeaderboardPersistHandlerTest.java"
      - "oj-modules/oj-job/src/test/java/com/example/job/handler/LeaderboardResetHandlerTest.java"
---

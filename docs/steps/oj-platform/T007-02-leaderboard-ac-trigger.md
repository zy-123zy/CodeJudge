---
harness:
  doc_id: "docs/steps/oj-platform/T007-02-leaderboard-ac-trigger"
  status: "completed"
  version: 1
  task_id: "T007"
  step_index: 2
  step_name: "判题 AC 触发排行榜更新"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-modules/oj-judge/src/main/java/"
      - "tests/"
    allowed_files:
      create: []
      modify:
        - "oj-modules/oj-judge/src/main/java/com/example/judge/mq/JudgeConsumer.java"
        - "oj-modules/oj-judge/src/main/java/com/example/judge/service/impl/JudgeServiceImpl.java"
      delete: []
    forbidden_dirs:
      - "oj-modules/oj-system/"
      - "oj-modules/oj-job/"
      - "oj-modules/oj-friend/"
      - "oj-gateway/"
      - "oj-api/"
      - "oj-common/"
  thresholds:
    max_files: 2
    max_lines: 100
  todo_list:
    - id: "TODO-01"
      content: "扩充 JudgeConsumer/JudgeServiceImpl：判题结果为 AC 且确认首次通过后（查 oj-system Feign 或本地 Submission 记录确认无历史 AC）→ ZINCRBY leaderboard:all 1 userId、ZINCRBY leaderboard:week:{weekId} 1 userId、ZINCRBY leaderboard:month:{monthId} 1 userId；若题目属于题单则 ZINCRBY leaderboard:problem-list:{listId} 1 userId"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-judge/src/main/java/com/example/judge/mq/JudgeConsumer.java"
        - "oj-modules/oj-judge/src/main/java/com/example/judge/service/impl/JudgeServiceImpl.java"
      unit_test_todo_ids: ["TODO-01-UT"]
    - id: "TODO-02"
      content: "编写单元测试覆盖 AC 触发 ZINCRBY/ZADD 更新各榜、非首次 AC 不重复计数、题单关联更新"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: ["TODO-01-UT"]
  checkpoint:
    last_completed_todo_idx: 1
    generated_files:
      - "oj-modules/oj-judge/src/test/java/com/example/judge/mq/JudgeConsumerAcTriggerTest.java"
---

---
harness:
  doc_id: "docs/steps/oj-platform/T006-03-es-sync-consumer"
  status: "completed"
  version: 1
  task_id: "T006"
  step_index: 3
  step_name: "ES 同步 Consumer"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-modules/oj-system/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-modules/oj-system/src/main/java/com/example/system/mq/consumer/EsSyncConsumer.java"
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
    max_files: 1
    max_lines: 200
  todo_list:
    - id: "TODO-01"
      content: "创建 EsSyncConsumer（@RabbitListener 监听 queues=es.sync.queue）：onMessage 解析消息体（操作类型 create/update/delete + 实体类型 problem/problem_list + 实体 ID）、create→根据 ID 查询 MySQL Problem/ProblemList 完整信息构建 IndexRequest 写入 ES、update→构建 UpdateRequest 增量更新、delete→构建 DeleteRequest 删除 ES 文档；成功→手动 ACK、失败→NACK requeue 重试（或进入 es.sync.dlx 死信队列）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/mq/consumer/EsSyncConsumer.java"
      unit_test_todo_ids: ["TODO-01-UT"]
    - id: "TODO-02"
      content: "编写单元测试覆盖 Consumer 消费三种操作类型（create/update/delete）+ 失败重试/NACK 逻辑"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: ["TODO-01-UT"]
  checkpoint:
    last_completed_todo_idx: 1
    generated_files:
      - "oj-modules/oj-system/src/main/java/com/example/system/mq/consumer/EsSyncConsumer.java"
      - "oj-modules/oj-system/src/test/java/com/example/system/mq/consumer/EsSyncConsumerTest.java"
---

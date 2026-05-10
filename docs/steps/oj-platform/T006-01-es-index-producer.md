---
harness:
  doc_id: "docs/steps/oj-platform/T006-01-es-index-producer"
  status: "completed"
  version: 1
  task_id: "T006"
  step_index: 1
  step_name: "ES 索引管理 + MQ Producer"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-modules/oj-system/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-modules/oj-system/src/main/java/com/example/system/config/EsIndexConfig.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/mq/EsSyncProducer.java"
      modify:
        - "oj-modules/oj-system/src/main/java/com/example/system/service/ProblemService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemServiceImpl.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/ProblemListService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemListServiceImpl.java"
      delete: []
    forbidden_dirs:
      - "oj-modules/oj-judge/"
      - "oj-modules/oj-job/"
      - "oj-modules/oj-friend/"
      - "oj-gateway/"
      - "oj-api/"
      - "oj-common/"
  thresholds:
    max_files: 6
    max_lines: 250
  todo_list:
    - id: "TODO-01"
      content: "创建 EsIndexConfig：定义 problem 索引 mapping（title/description IK 分词+completion suggester、difficulty/tags keyword、passCount/submitCount/passRate/createTime）+ problem_list 索引 mapping（name/description IK 分词、type keyword、completeCount/problemCount/createTime），应用启动时检查索引不存在则自动创建"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/config/EsIndexConfig.java"
      unit_test_todo_ids: []
    - id: "TODO-02"
      content: "创建 EsSyncProducer：发送 MQ 消息方法 sendProblemCreate/sendProblemUpdate/sendProblemDelete/sendProblemListCreate/sendProblemListUpdate/sendProblemListDelete，使用 RabbitTemplate.convertAndSend（exchange=oj.exchange, routingKey=es.sync.*），消息体包含操作类型+实体 ID+变更时间戳"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/mq/EsSyncProducer.java"
      unit_test_todo_ids: ["TODO-02-UT"]
    - id: "TODO-03"
      content: "扩充 ProblemService 和 ProblemListService：在 create/update/delete 方法中 MySQL 写入成功后调用 EsSyncProducer 发送对应 MQ 消息（异步不阻塞主流程），软删除时发送 delete 消息"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/service/ProblemService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemServiceImpl.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/ProblemListService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemListServiceImpl.java"
      unit_test_todo_ids: []
    - id: "TODO-04"
      content: "编写单元测试覆盖 MQ 消息发送、ES 索引创建、集成 MQ mock 验证消息体正确"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: ["TODO-02-UT"]
  checkpoint:
    last_completed_todo_idx: 3
    generated_files:
      - "oj-modules/oj-system/src/main/java/com/example/system/config/EsIndexConfig.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/mq/EsSyncProducer.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/service/ProblemService.java (modified)"
      - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemServiceImpl.java (modified)"
      - "oj-modules/oj-system/src/main/java/com/example/system/service/ProblemListService.java (modified)"
      - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemListServiceImpl.java (modified)"
      - "oj-modules/oj-system/src/test/java/com/example/system/mq/EsSyncProducerTest.java"
      - "oj-modules/oj-system/pom.xml (modified)"
---

---
harness:
  doc_id: "docs/steps/oj-platform/T001-04-common-redis-rabbitmq"
  status: "completed"
  version: 3
  task_id: "T001"
  step_index: 4
  step_name: "oj-common-redis 与 oj-common-rabbitmq 配置"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-common/oj-common-redis/src/main/java/"
      - "oj-common/oj-common-rabbitmq/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-common/oj-common-redis/src/main/java/com/example/common/redis/config/RedisConfig.java"
        - "oj-common/oj-common-rabbitmq/src/main/java/com/example/common/rabbitmq/config/RabbitMqConfig.java"
      modify: []
      delete: []
    forbidden_dirs:
      - "oj-modules/"
      - "oj-gateway/"
      - "oj-api/"
  thresholds:
    max_files: 2
    max_lines: 200
  todo_list:
    - id: "TODO-01"
      content: "创建 RedisConfig：配置 RedisTemplate<String, Object> 使用 fastjson2 JSON 序列化（FastJson2JsonRedisSerializer）、设置 key/value/hash 序列化方式"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-common/oj-common-redis/src/main/java/com/example/common/redis/config/RedisConfig.java"
      unit_test_todo_ids: ["TODO-01-UT"]
    - id: "TODO-02"
      content: "创建 RabbitMqConfig：声明 Topic Exchange (oj.exchange)、声明所有队列（judge.queue/judge.dlx.queue/es.sync.queue/es.sync.dlx.queue/ws.notify.queue）、声明死信交换机、队列绑定 + routing key；配置 Jackson 消息序列化"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-common/oj-common-rabbitmq/src/main/java/com/example/common/rabbitmq/config/RabbitMqConfig.java"
      unit_test_todo_ids: []
    - id: "TODO-03"
      content: "编写集成测试：Redis 读写对象验证 fastjson2 序列化；RabbitMQ 发送/消费消息验证队列绑定"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: ["TODO-01-UT"]
  checkpoint:
    last_completed_todo_idx: 2
    generated_files:
      - "oj-common/oj-common-redis/src/main/java/com/example/common/redis/config/RedisConfig.java"
      - "oj-common/oj-common-rabbitmq/src/main/java/com/example/common/rabbitmq/config/RabbitMqConfig.java"
      - "oj-common/oj-common-redis/src/test/java/com/example/common/redis/config/RedisConfigTest.java"
      - "oj-common/oj-common-rabbitmq/src/test/java/com/example/common/rabbitmq/config/RabbitMqConfigTest.java"
---

---
harness:
  doc_id: "docs/steps/oj-platform/T001-01-common-core"
  status: "completed"
  version: 3
  task_id: "T001"
  step_index: 1
  step_name: "oj-common-core 统一返回/异常/常量"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-common/oj-common-core/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-common/oj-common-core/src/main/java/com/example/common/core/result/R.java"
        - "oj-common/oj-common-core/src/main/java/com/example/common/core/exception/BusinessException.java"
        - "oj-common/oj-common-core/src/main/java/com/example/common/core/exception/GlobalExceptionHandler.java"
        - "oj-common/oj-common-core/src/main/java/com/example/common/core/constant/Constants.java"
        - "oj-common/oj-common-core/src/main/java/com/example/common/core/constant/RedisKey.java"
        - "oj-common/oj-common-core/src/main/java/com/example/common/core/constant/MqExchange.java"
        - "oj-common/oj-common-core/src/main/java/com/example/common/core/utils/IdGenerator.java"
      modify: []
      delete: []
    forbidden_dirs:
      - "oj-modules/"
      - "oj-gateway/"
      - "oj-api/"
  thresholds:
    max_files: 7
    max_lines: 250
  todo_list:
    - id: "TODO-01"
      content: "创建 R<T> 统一返回结构：code/message/data/timestamp 字段 + 静态工厂方法 ok()/fail()"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-common/oj-common-core/src/main/java/com/example/common/core/result/R.java"
      unit_test_todo_ids: ["TODO-01-UT"]
    - id: "TODO-02"
      content: "创建 BusinessException（含 code/enum），创建全局异常处理器 GlobalExceptionHandler（@RestControllerAdvice）覆盖 MethodArgumentNotValidException/BusinessException/AuthenticationException/Exception"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-common/oj-common-core/src/main/java/com/example/common/core/exception/BusinessException.java"
        - "oj-common/oj-common-core/src/main/java/com/example/common/core/exception/GlobalExceptionHandler.java"
      unit_test_todo_ids: ["TODO-02-UT"]
    - id: "TODO-03"
      content: "创建常量类 Constants（通用）、RedisKey（key 前缀模板）、MqExchange（交换机/队列/路由名）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-common/oj-common-core/src/main/java/com/example/common/core/constant/Constants.java"
        - "oj-common/oj-common-core/src/main/java/com/example/common/core/constant/RedisKey.java"
        - "oj-common/oj-common-core/src/main/java/com/example/common/core/constant/MqExchange.java"
      unit_test_todo_ids: []
    - id: "TODO-04"
      content: "创建工具类 IdGenerator（雪花 ID 生成）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-common/oj-common-core/src/main/java/com/example/common/core/utils/IdGenerator.java"
      unit_test_todo_ids: ["TODO-04-UT"]
    - id: "TODO-05"
      content: "编写单元测试覆盖 R 结构/异常处理器 核心场景"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: ["TODO-01-UT", "TODO-02-UT", "TODO-04-UT"]
  checkpoint:
    last_completed_todo_idx: 4
    generated_files:
      - "oj-common/oj-common-core/src/main/java/com/example/common/core/result/R.java"
      - "oj-common/oj-common-core/src/main/java/com/example/common/core/exception/BusinessException.java"
      - "oj-common/oj-common-core/src/main/java/com/example/common/core/exception/GlobalExceptionHandler.java"
      - "oj-common/oj-common-core/src/main/java/com/example/common/core/constant/Constants.java"
      - "oj-common/oj-common-core/src/main/java/com/example/common/core/constant/RedisKey.java"
      - "oj-common/oj-common-core/src/main/java/com/example/common/core/constant/MqExchange.java"
      - "oj-common/oj-common-core/src/main/java/com/example/common/core/utils/IdGenerator.java"
      - "oj-common/oj-common-core/src/test/java/com/example/common/core/result/RTest.java"
      - "oj-common/oj-common-core/src/test/java/com/example/common/core/exception/GlobalExceptionHandlerTest.java"
      - "oj-common/oj-common-core/src/test/java/com/example/common/core/utils/IdGeneratorTest.java"
---

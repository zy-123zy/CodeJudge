---
harness:
  doc_id: "docs/steps/oj-platform/T008-02-judge-consumer"
  status: "completed"
  version: 1
  task_id: "T008"
  step_index: 2
  step_name: "JudgeConsumer MQ 消费与判题逻辑"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-modules/oj-judge/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-modules/oj-judge/src/main/java/com/example/judge/mq/JudgeConsumer.java"
        - "oj-modules/oj-judge/src/main/java/com/example/judge/service/JudgeService.java"
        - "oj-modules/oj-judge/src/main/java/com/example/judge/service/impl/JudgeServiceImpl.java"
        - "oj-modules/oj-judge/src/main/java/com/example/judge/config/JudgeConfig.java"
      modify: []
      delete: []
    forbidden_dirs:
      - "oj-modules/oj-system/"
      - "oj-modules/oj-job/"
      - "oj-modules/oj-friend/"
      - "oj-gateway/"
      - "oj-api/"
      - "oj-common/"
  thresholds:
    max_files: 4
    max_lines: 300
  todo_list:
    - id: "TODO-01"
      content: "创建 JudgeConsumer（@RabbitListener queues=judge.queue）：接收消息（submissionId/problemId/language/code/userId）、调用 JudgeService.judge() 执行判题；异常处理：判题失败→NACK→死信队列 judge.dlx（TTL=30min），最大重试次数 3 次检查 x-retry-count header"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-judge/src/main/java/com/example/judge/mq/JudgeConsumer.java"
      unit_test_todo_ids: []
    - id: "TODO-02"
      content: "创建 JudgeService + JudgeServiceImpl.judge()：Step1 更新 Submission status=running、Step2 通过 Feign SystemClient 调用 oj-system 获取题目详情+测试用例列表（DTO 含 input/expected/output）、Step3 根据 language 选择对应 Sandbox 子类→execute() 执行代码、Step4 收集执行结果列表，对比每个用例 expected vs actual output 判定 AC/WA、Step5 收集资源使用（maxTime/maxMemory）判定 TLE/MLE、Step6 编译错误判定 CE、运行时异常判定 RE、Step7 更新 Submission 全部字段 status/timeUsed/memoryUsed/passedCases/totalCases/errorInfo、Step8 若 AC 且首次通过 → 调用 Feign SystemClient 更新 problem.passCount/user.passCount 通过 MQ 或直接调用"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-judge/src/main/java/com/example/judge/service/JudgeService.java"
        - "oj-modules/oj-judge/src/main/java/com/example/judge/service/impl/JudgeServiceImpl.java"
      unit_test_todo_ids: ["TODO-02-UT"]
    - id: "TODO-03"
      content: "创建 JudgeConfig：注入 RestTemplate Bean（用于 Feign 调用回退）、配置 ObjectMapper、判题临时目录路径配置"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-judge/src/main/java/com/example/judge/config/JudgeConfig.java"
      unit_test_todo_ids: []
    - id: "TODO-04"
      content: "编写单元测试覆盖 MQ 消费→判题流程（Mock Feign 返回题目+测试用例+Sandbox）、状态流转 pending→running→accepted/wa/tle、失败重试/死信"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: ["TODO-02-UT"]
  checkpoint:
    last_completed_todo_idx: 3
    generated_files:
      - "oj-modules/oj-judge/src/main/java/com/example/judge/mq/JudgeConsumer.java"
      - "oj-modules/oj-judge/src/main/java/com/example/judge/service/JudgeService.java"
      - "oj-modules/oj-judge/src/main/java/com/example/judge/service/impl/JudgeServiceImpl.java"
      - "oj-modules/oj-judge/src/main/java/com/example/judge/config/JudgeConfig.java"
      - "oj-modules/oj-judge/src/test/java/com/example/judge/service/impl/JudgeServiceImplTest.java"
---

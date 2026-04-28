---
harness:
  doc_id: "docs/steps/oj-platform/T008-01-submit-api"
  status: "completed"
  version: 1
  task_id: "T008"
  step_index: 1
  step_name: "Submit API 提交接口"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-modules/oj-judge/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-modules/oj-judge/src/main/java/com/example/judge/controller/SubmitController.java"
        - "oj-modules/oj-judge/src/main/java/com/example/judge/entity/Submission.java"
        - "oj-modules/oj-judge/src/main/java/com/example/judge/mapper/SubmissionMapper.java"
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
    max_files: 3
    max_lines: 200
  todo_list:
    - id: "TODO-01"
      content: "创建 Submission Entity（oj-judge 模块本地）与 SubmissionMapper：映射 submission 表，继承 BaseMapper<Submission>，定义 insert/updateResult 方法"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-judge/src/main/java/com/example/judge/entity/Submission.java"
        - "oj-modules/oj-judge/src/main/java/com/example/judge/mapper/SubmissionMapper.java"
      unit_test_todo_ids: []
    - id: "TODO-02"
      content: "创建 SubmitController：POST /submit（@RequestHeader Authorization 解析 JWT 获取 userId，校验代码非空且长度不超过 10MB；同用户并发提交限制 Redis key=rate-limit:submit:{userId} 5s 过期 SETNX 防抖；校验 problemId 存在性；插入 Submission status=pending；发送 MQ routingKey=judge.submit 消息体含 submissionId+problemId+language+code+userId；返回 submissionId）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-judge/src/main/java/com/example/judge/controller/SubmitController.java"
      unit_test_todo_ids: ["TODO-02-UT"]
    - id: "TODO-03"
      content: "编写单元测试覆盖提交校验（空代码/超长代码/并发限制/创建 Submission/发送 MQ）"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: ["TODO-02-UT"]
  checkpoint:
    last_completed_todo_idx: 2
    generated_files:
      - "oj-modules/oj-judge/src/main/java/com/example/judge/entity/Submission.java"
      - "oj-modules/oj-judge/src/main/java/com/example/judge/mapper/SubmissionMapper.java"
      - "oj-modules/oj-judge/src/main/java/com/example/judge/controller/SubmitController.java"
      - "oj-modules/oj-judge/src/test/java/com/example/judge/controller/SubmitControllerTest.java"
---

---
harness:
  doc_id: "docs/steps/oj-platform/T004-05-submission-persistence"
  status: "completed"
  version: 1
  task_id: "T004"
  step_index: 5
  step_name: "判题结果持久化与热度计数"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-modules/oj-system/src/main/java/"
      - "tests/"
    allowed_files:
      create: []
      modify:
        - "oj-modules/oj-system/src/main/java/com/example/system/service/ProblemService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemServiceImpl.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/mapper/SubmissionMapper.java"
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
    max_lines: 150
  todo_list:
    - id: "TODO-01"
      content: "扩充 ProblemService：incrementSubmitCount（原子更新 problem.submit_count +1 每次提交调用）、incrementPassCount（首次 AC 时 problem.pass_count +1，使用乐观锁或 UPDATE SET pass_count=pass_count+1 原子操作）、同时更新 user.pass_count 和 user.submit_count"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/service/ProblemService.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemServiceImpl.java"
      unit_test_todo_ids: ["TODO-01-UT"]
    - id: "TODO-02"
      content: "扩充 SubmissionMapper：insertSubmission、updateSubmissionResult（更新 status/timeUsed/memoryUsed/passedCases/totalCases/errorInfo）、findByUserIdAndProblemId（查询用户是否已有 AC 记录用于判断首次通过）、countAcceptedByProblemId（统计通过数）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/mapper/SubmissionMapper.java"
      unit_test_todo_ids: []
    - id: "TODO-03"
      content: "编写单元测试覆盖提交记录读写、原子计数更新（并发安全）、首次 AC 判定逻辑"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: ["TODO-01-UT"]
  checkpoint:
    last_completed_todo_idx: 3
    generated_files:
      - "oj-modules/oj-system/src/test/java/com/example/system/service/impl/SubmissionPersistenceTest.java"
---

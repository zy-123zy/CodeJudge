---
harness:
  doc_id: "docs/steps/oj-platform/T002-01-api-feign"
  status: "completed"
  version: 1
  task_id: "T002"
  step_index: 1
  step_name: "oj-api DTO 与 Feign 接口定义"
  developer: ""
  scope:
    allowed_dirs:
      - "oj-api/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-api/src/main/java/com/example/api/dto/UserDTO.java"
        - "oj-api/src/main/java/com/example/api/dto/ProblemDTO.java"
        - "oj-api/src/main/java/com/example/api/dto/SubmissionDTO.java"
        - "oj-api/src/main/java/com/example/api/dto/ProblemListDTO.java"
        - "oj-api/src/main/java/com/example/api/client/SystemClient.java"
        - "oj-api/src/main/java/com/example/api/client/JudgeClient.java"
        - "oj-api/src/main/java/com/example/api/fallback/SystemClientFallback.java"
        - "oj-api/src/main/java/com/example/api/fallback/JudgeClientFallback.java"
      modify: []
      delete: []
    forbidden_dirs:
      - "oj-modules/"
      - "oj-gateway/"
      - "oj-common/"
  thresholds:
    max_files: 8
    max_lines: 300
  todo_list:
    - id: "TODO-01"
      content: "创建 DTO 类：UserDTO（id/username/nickname/avatarUrl/role/passCount）、ProblemDTO（id/title/difficulty/passCount/submitCount）、SubmissionDTO（id/problemId/userId/language/code/status/timeUsed/memoryUsed）、ProblemListDTO（id/name/type/completeCount/coverUrl）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-api/src/main/java/com/example/api/dto/UserDTO.java"
        - "oj-api/src/main/java/com/example/api/dto/ProblemDTO.java"
        - "oj-api/src/main/java/com/example/api/dto/SubmissionDTO.java"
        - "oj-api/src/main/java/com/example/api/dto/ProblemListDTO.java"
      unit_test_todo_ids: []
    - id: "TODO-02"
      content: "创建 Feign 接口：SystemClient（获取题目详情+测试用例/更新热度计数）+ JudgeClient（获取提交信息/更新判题结果）; 创建对应 Fallback 降级实现类"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-api/src/main/java/com/example/api/client/SystemClient.java"
        - "oj-api/src/main/java/com/example/api/client/JudgeClient.java"
        - "oj-api/src/main/java/com/example/api/fallback/SystemClientFallback.java"
        - "oj-api/src/main/java/com/example/api/fallback/JudgeClientFallback.java"
      unit_test_todo_ids: []
  checkpoint:
    last_completed_todo_idx: 1
    generated_files:
      - "oj-api/src/main/java/com/example/api/dto/UserDTO.java"
      - "oj-api/src/main/java/com/example/api/dto/ProblemDTO.java"
      - "oj-api/src/main/java/com/example/api/dto/SubmissionDTO.java"
      - "oj-api/src/main/java/com/example/api/dto/ProblemListDTO.java"
      - "oj-api/src/main/java/com/example/api/client/SystemClient.java"
      - "oj-api/src/main/java/com/example/api/client/JudgeClient.java"
      - "oj-api/src/main/java/com/example/api/fallback/SystemClientFallback.java"
      - "oj-api/src/main/java/com/example/api/fallback/JudgeClientFallback.java"
---

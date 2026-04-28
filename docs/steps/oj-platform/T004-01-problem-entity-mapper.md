---
harness:
  doc_id: "docs/steps/oj-platform/T004-01-problem-entity-mapper"
  status: "completed"
  version: 1
  task_id: "T004"
  step_index: 1
  step_name: "题目相关 Entity 与 Mapper 定义"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-modules/oj-system/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-modules/oj-system/src/main/java/com/example/system/entity/Problem.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/entity/TestCase.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/entity/Tag.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/entity/ProblemTag.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/entity/Submission.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/enums/DifficultyEnum.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/enums/JudgeStatusEnum.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/mapper/ProblemMapper.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/mapper/TestCaseMapper.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/mapper/TagMapper.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/mapper/ProblemTagMapper.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/mapper/SubmissionMapper.java"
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
    max_files: 12
    max_lines: 350
  todo_list:
    - id: "TODO-01"
      content: "创建 Problem Entity：@TableName problem 表映射，所有字段（id/title/description/inputDesc/outputDesc/hint/timeLimit/memoryLimit/difficulty/passCount/submitCount/isPublic/isDeleted/createBy）、createTime/updateTime 自动填充"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/entity/Problem.java"
      unit_test_todo_ids: []
    - id: "TODO-02"
      content: "创建 TestCase Entity（id/problemId/input/expectedOutput/sortOrder/source）+ Tag Entity（id/name/category）+ ProblemTag Entity（id/problemId/tagId 联合唯一索引）+ Submission Entity（id/problemId/userId/language/code/status/timeUsed/memoryUsed/passedCases/totalCases/errorInfo/judgerId/createTime）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/entity/TestCase.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/entity/Tag.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/entity/ProblemTag.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/entity/Submission.java"
      unit_test_todo_ids: []
    - id: "TODO-03"
      content: "创建枚举类：DifficultyEnum（easy/medium/hard）、JudgeStatusEnum（pending/running/accepted/wa/tle/mle/re/ce）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/enums/DifficultyEnum.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/enums/JudgeStatusEnum.java"
      unit_test_todo_ids: []
    - id: "TODO-04"
      content: "创建 Mapper 接口：ProblemMapper（继承 BaseMapper<Problem>，自定义按标题/难度/标签组合筛选分页查询）、TestCaseMapper、TagMapper、ProblemTagMapper、SubmissionMapper（继承 BaseMapper，按 userId/problemId 查询）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/mapper/ProblemMapper.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/mapper/TestCaseMapper.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/mapper/TagMapper.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/mapper/ProblemTagMapper.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/mapper/SubmissionMapper.java"
      unit_test_todo_ids: []
  checkpoint:
    last_completed_todo_idx: 4
    generated_files:
      - "oj-modules/oj-system/src/main/java/com/example/system/entity/Problem.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/entity/TestCase.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/entity/Tag.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/entity/ProblemTag.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/entity/Submission.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/enums/DifficultyEnum.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/enums/JudgeStatusEnum.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/mapper/ProblemMapper.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/mapper/TestCaseMapper.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/mapper/TagMapper.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/mapper/ProblemTagMapper.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/mapper/SubmissionMapper.java"
---

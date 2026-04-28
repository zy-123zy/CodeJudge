---
harness:
  doc_id: "docs/steps/oj-platform/T003-01-user-entity-mapper"
  status: "completed"
  version: 1
  task_id: "T003"
  step_index: 1
  step_name: "User Entity 与 Mapper 定义"
  developer: ""
  scope:
    allowed_dirs:
      - "oj-modules/oj-system/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-modules/oj-system/src/main/java/com/example/system/entity/User.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/mapper/UserMapper.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/entity/LeaderboardRecord.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/mapper/LeaderboardRecordMapper.java"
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
    max_files: 4
    max_lines: 200
  todo_list:
    - id: "TODO-01"
      content: "创建 User Entity：@TableName user 表映射，包含 id/username/password/nickname/avatarUrl/school/bio/role/status/passCount/submitCount，createTime/updateTime 标注 @TableField(fill=INSERT_UPDATE)，主键 @TableId(type=IdType.ASSIGN_ID)"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/entity/User.java"
      unit_test_todo_ids: []
    - id: "TODO-02"
      content: "创建 UserMapper 继承 BaseMapper<User>，定义按 username 查询方法、分页查询用户列表、按状态筛选"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/mapper/UserMapper.java"
      unit_test_todo_ids: []
    - id: "TODO-03"
      content: "创建 LeaderboardRecord Entity 与 Mapper：映射 leaderboard_record 表（user_id/type/ref_id/score/rank_num/record_time）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/entity/LeaderboardRecord.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/mapper/LeaderboardRecordMapper.java"
      unit_test_todo_ids: []
  checkpoint:
    last_completed_todo_idx: 2
    generated_files:
      - "oj-modules/oj-system/src/main/java/com/example/system/entity/User.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/mapper/UserMapper.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/entity/LeaderboardRecord.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/mapper/LeaderboardRecordMapper.java"
---

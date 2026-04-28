---
harness:
  doc_id: "docs/steps/oj-platform/T005-01-problem-list-entity"
  status: "completed"
  version: 1
  task_id: "T005"
  step_index: 1
  step_name: "题单 Entity/Mapper 与枚举定义"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-modules/oj-system/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-modules/oj-system/src/main/java/com/example/system/entity/ProblemList.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/entity/ProblemListItem.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/entity/ProblemListFavorite.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/mapper/ProblemListMapper.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/mapper/ProblemListItemMapper.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/mapper/ProblemListFavoriteMapper.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/enums/ProblemListTypeEnum.java"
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
    max_files: 7
    max_lines: 200
  todo_list:
    - id: "TODO-01"
      content: "创建 ProblemList Entity（@TableName problem_list，字段 id/name/coverUrl/description/type/completeCount/isDeleted/createBy）+ ProblemListItem Entity（id/listId/problemId/sortOrder，联合唯一索引）+ ProblemListFavorite Entity（id/userId/listId/createTime，联合唯一索引），createTime/updateTime 自动填充"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/entity/ProblemList.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/entity/ProblemListItem.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/entity/ProblemListFavorite.java"
      unit_test_todo_ids: []
    - id: "TODO-02"
      content: "创建枚举 ProblemListTypeEnum（topic/interview/sprint/daily）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/enums/ProblemListTypeEnum.java"
      unit_test_todo_ids: []
    - id: "TODO-03"
      content: "创建 Mapper：ProblemListMapper（继承 BaseMapper<ProblemList>，按 type 筛选+热度排序+分页）、ProblemListItemMapper（继承 BaseMapper<ProblemListItem>，按 listId 查询排序）、ProblemListFavoriteMapper（继承 BaseMapper<ProblemListFavorite>，按 userId/listId 查询）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-system/src/main/java/com/example/system/mapper/ProblemListMapper.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/mapper/ProblemListItemMapper.java"
        - "oj-modules/oj-system/src/main/java/com/example/system/mapper/ProblemListFavoriteMapper.java"
      unit_test_todo_ids: []
  checkpoint:
    last_completed_todo_idx: 2
    generated_files:
      - "oj-modules/oj-system/src/main/java/com/example/system/entity/ProblemList.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/entity/ProblemListItem.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/entity/ProblemListFavorite.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/enums/ProblemListTypeEnum.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/mapper/ProblemListMapper.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/mapper/ProblemListItemMapper.java"
      - "oj-modules/oj-system/src/main/java/com/example/system/mapper/ProblemListFavoriteMapper.java"
---

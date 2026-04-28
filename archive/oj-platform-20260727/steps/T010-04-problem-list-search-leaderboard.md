---
harness:
  doc_id: "docs/steps/oj-platform/T010-04-problem-list-search-leaderboard"
  status: "completed"
  version: 1
  task_id: "T010"
  step_index: 4
  step_name: "题单/搜索/排行榜页面"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-frontend/src/"
      - "tests/"
    allowed_files:
      create:
        - "oj-frontend/src/views/ProblemListBrowse.vue"
        - "oj-frontend/src/views/ProblemListDetail.vue"
        - "oj-frontend/src/views/Leaderboard.vue"
        - "oj-frontend/src/api/search.ts"
        - "oj-frontend/src/api/leaderboard.ts"
      modify: []
      delete: []
    forbidden_dirs:
      - "oj-common/"
      - "oj-modules/"
      - "oj-gateway/"
      - "oj-api/"
  thresholds:
    max_files: 5
    max_lines: 400
  todo_list:
    - id: "TODO-01"
      content: "创建 API 层 api/search.ts（searchProblems/searchSuggest/searchProblemLists）+ api/leaderboard.ts（getAllLeaderboard/getPeriodLeaderboard/getProblemListLeaderboard/getSelfRank）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-frontend/src/api/search.ts"
        - "oj-frontend/src/api/leaderboard.ts"
      unit_test_todo_ids: []
    - id: "TODO-02"
      content: "创建 ProblemListBrowse.vue 题单列表页：分类 Tab（全部/topic/interview/sprint/daily 切换）、题单卡片流（封面图/名称/简介/类型标签/完成人数）、分页+类型热度排序、收藏按钮（已收藏实心/未收藏空心）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-frontend/src/views/ProblemListBrowse.vue"
      unit_test_todo_ids: []
    - id: "TODO-03"
      content: "创建 ProblemListDetail.vue 题单详情页：题单信息头（名称/描述/封面/完成人数）、题目表格 ProblemTable（每题含用户完成状态绿色勾/未完成图标、题目名称链接到 ProblemDetail）、顶部进度条（passedCount/totalCount 百分比+条形图）、收藏按钮"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-frontend/src/views/ProblemListDetail.vue"
      unit_test_todo_ids: []
    - id: "TODO-04"
      content: "创建搜索页（通过 SearchBar 搜索跳转结果页或在 ProblemList 复用）：搜索结果列表（题目 title 高亮+description 片段、difficulty tag、passRate、题目 entry 点击跳转 ProblemDetail）、筛选面板（难度/标签/通过率范围过滤）、排序选择器（相关度/passCount/createTime）、题单搜索结果（名称/类型/完成人数），实际搜索页作为 SearchPage.vue 或嵌入 ProblemList.vue 通过 query 参数 route 复用；搜索建议下拉 SearchBar 集成）
Leaderboard.vue 排行榜页：Tab 切换（全站/周榜/月榜/题单选择器）、排名表格（rank 序号第1-3金银铜徽标、avatar+nickname、passCount score 列）、个人排名区块（用户自己的排名+分数+击败百分比））
      type: "code"
      status: "completed"
      files_touched:
        - "oj-frontend/src/views/Leaderboard.vue"
      unit_test_todo_ids: []
  checkpoint:
    last_completed_todo_idx: 3
    generated_files:
      - "oj-frontend/src/views/ProblemListBrowse.vue"
      - "oj-frontend/src/views/ProblemListDetail.vue"
      - "oj-frontend/src/views/Leaderboard.vue"
      - "oj-frontend/src/api/search.ts"
      - "oj-frontend/src/api/leaderboard.ts"
---

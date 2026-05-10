---
harness:
  doc_id: "docs/steps/oj-platform/T010-03-problem-pages"
  status: "completed"
  version: 1
  task_id: "T010"
  step_index: 3
  step_name: "题目列表与题目详情页"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-frontend/src/"
      - "tests/"
    allowed_files:
      create:
        - "oj-frontend/src/views/ProblemList.vue"
        - "oj-frontend/src/views/ProblemDetail.vue"
        - "oj-frontend/src/api/problem.ts"
        - "oj-frontend/src/components/MonacoEditor.vue"
        - "oj-frontend/src/components/JudgeResultPanel.vue"
        - "oj-frontend/src/components/TagTree.vue"
        - "oj-frontend/src/components/SearchBar.vue"
        - "oj-frontend/src/components/ProblemTable.vue"
      modify: []
      delete: []
    forbidden_dirs:
      - "oj-common/"
      - "oj-modules/"
      - "oj-gateway/"
      - "oj-api/"
  thresholds:
    max_files: 8
    max_lines: 500
  todo_list:
    - id: "TODO-01"
      content: "创建 API 层 api/problem.ts：封装题目相关接口（getProblemList/getProblemDetail/createProblem/updateProblem/deleteProblem/getTestCases/addTestCase/deleteTestCase/batchUploadTestCases/getTags/createTag/deleteTag）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-frontend/src/api/problem.ts"
      unit_test_todo_ids: []
    - id: "TODO-02"
      content: "创建公共组件：MonacoEditor.vue（monaco-editor 集成、代码编辑器包装、language 切换 java/cpp/python、主题 vs-dark、onChange 暴露 v-model）、JudgeResultPanel.vue（实时展示判题状态 pending/running badge 动画/accepted 绿色/wa 红色/tle 橙色 + 耗时/内存/通过用例数/总用例数）、TagTree.vue（标签树结构按 category 分组展开、复选框多选联动筛选）、SearchBar.vue（搜索输入框+搜索建议下拉 Completion Suggester）、ProblemTable.vue（题目表格复用之）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-frontend/src/components/MonacoEditor.vue"
        - "oj-frontend/src/components/JudgeResultPanel.vue"
        - "oj-frontend/src/components/TagTree.vue"
        - "oj-frontend/src/components/SearchBar.vue"
        - "oj-frontend/src/components/ProblemTable.vue"
      unit_test_todo_ids: []
    - id: "TODO-03"
      content: "创建 ProblemList.vue 题目列表页：左侧 TagTree 标签树筛选、右侧 ProblemTable（title 链接/difficulty 彩色 tag/passRate 百分比进度条/passCount）、顶部 SearchBar 搜索+难度下拉复合筛选、表格支持按 passCount/submitCount/createTime 点击列头排序、分页器"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-frontend/src/views/ProblemList.vue"
      unit_test_todo_ids: []
    - id: "TODO-04"
      content: "创建 ProblemDetail.vue 题目详情页：左侧 Markdown 渲染题面（含输入/输出说明/提示/hint/限制 timeLimit+memoryLimit）、标签展示、通过率统计；右侧 MonacoEditor 代码编辑器（语言选择器 java/cpp/python3）+ 提交按钮；下方 JudgeResultPanel 通过 WebSocket 实时更新判题结果面板（连接 ws://host/ws/judge/{submissionId}?token=xxx → 展示 pending→running→result 状态流）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-frontend/src/views/ProblemDetail.vue"
      unit_test_todo_ids: []
  checkpoint:
    last_completed_todo_idx: 3
    generated_files:
      - "oj-frontend/src/views/ProblemList.vue"
      - "oj-frontend/src/views/ProblemDetail.vue"
      - "oj-frontend/src/api/problem.ts"
      - "oj-frontend/src/components/MonacoEditor.vue"
      - "oj-frontend/src/components/JudgeResultPanel.vue"
      - "oj-frontend/src/components/TagTree.vue"
      - "oj-frontend/src/components/SearchBar.vue"
      - "oj-frontend/src/components/ProblemTable.vue"
---

---
harness:
  doc_id: "docs/steps/oj-platform/T010-05-admin-pages"
  status: "completed"
  version: 1
  task_id: "T010"
  step_index: 5
  step_name: "管理后台页面"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-frontend/src/"
      - "tests/"
    allowed_files:
      create:
        - "oj-frontend/src/views/admin/ProblemManage.vue"
        - "oj-frontend/src/views/admin/ProblemListManage.vue"
        - "oj-frontend/src/views/admin/TagManage.vue"
        - "oj-frontend/src/views/admin/UserManage.vue"
      modify: []
      delete: []
    forbidden_dirs:
      - "oj-common/"
      - "oj-modules/"
      - "oj-gateway/"
      - "oj-api/"
  thresholds:
    max_files: 4
    max_lines: 400
  todo_list:
    - id: "TODO-01"
      content: "创建 ProblemManage.vue 题目管理页：题目表格（搜索+筛选+分页）、新建/编辑题目 Dialog 表单（title/description Markdown editor/inputDesc/outputDesc/hint/timeLimit/memoryLimit/difficulty 下拉/公开私有开关/tags 多选）、测试用例管理子面板（表格展示 input/expectedOutput/sortOrder/source、新增/编辑/删除 Dialog、批量上传组件选文件 OSS URL）、软删除按钮"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-frontend/src/views/admin/ProblemManage.vue"
      unit_test_todo_ids: []
    - id: "TODO-02"
      content: "创建 ProblemListManage.vue 题单管理页：题单表格（搜索+类型筛选+分页）、新建/编辑题单 Dialog（name/description/coverUrl 上传/type 下拉）、题目列表排序管理（弹出子面板 drag-and-drop 排序/添加题目搜索选择器/移除题目）、删除按钮"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-frontend/src/views/admin/ProblemListManage.vue"
      unit_test_todo_ids: []
    - id: "TODO-03"
      content: "创建 TagManage.vue 标签管理页：按 category 分组展示标签列表、新增标签 Dialog（name+category 下拉）、删除标签（确认弹窗），分别展示三组 algorithm/difficulty/source"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-frontend/src/views/admin/TagManage.vue"
      unit_test_todo_ids: []
    - id: "TODO-04"
      content: "创建 UserManage.vue 用户管理页：用户表格（username/nickname/role/status/passCount/submitCount + 分页+搜索）、查看详情侧边面板、禁用/启用按钮（调用 Admin API，确认弹窗），status 列显示彩色 badge（正常绿色/禁用红色)"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-frontend/src/views/admin/UserManage.vue"
      unit_test_todo_ids: []
  checkpoint:
    last_completed_todo_idx: 3
    generated_files:
      - "oj-frontend/src/views/admin/ProblemManage.vue"
      - "oj-frontend/src/views/admin/ProblemListManage.vue"
      - "oj-frontend/src/views/admin/TagManage.vue"
      - "oj-frontend/src/views/admin/UserManage.vue"
---

---
harness:
  doc_id: "docs/steps/oj-platform/T010-02-home-user-pages"
  status: "completed"
  version: 1
  task_id: "T010"
  step_index: 2
  step_name: "首页与用户系统页面"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-frontend/src/"
      - "tests/"
    allowed_files:
      create:
        - "oj-frontend/src/views/Home.vue"
        - "oj-frontend/src/views/Login.vue"
        - "oj-frontend/src/views/Register.vue"
        - "oj-frontend/src/views/PersonalCenter.vue"
        - "oj-frontend/src/api/user.ts"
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
      content: "创建 API 层 api/user.ts：封装用户相关接口（register/login/logout/getUserInfo/updateUserInfo/uploadAvatar/getSubmissions/getStats）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-frontend/src/api/user.ts"
      unit_test_todo_ids: []
    - id: "TODO-02"
      content: "创建 Home.vue：搜索入口（输入框+跳转按钮）、热门题单卡片流（Grid 布局展示封面/名称/完成人数）、热门题目 Top10 列表（表格字段 title/difficulty/passRate）、排行榜入口（Top5 预览卡片+更多链接）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-frontend/src/views/Home.vue"
      unit_test_todo_ids: []
    - id: "TODO-03"
      content: "创建 Login.vue + Register.vue：表单验证（用户名必填长度 3-20、密码必填长度 6-20规则）、调用 API 登录/注册、成功后 token 写入 store 并跳转首页、错误提示 message"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-frontend/src/views/Login.vue"
        - "oj-frontend/src/views/Register.vue"
      unit_test_todo_ids: []
    - id: "TODO-04"
      content: "创建 PersonalCenter.vue：个人资料卡片（头像上传调用 uploadAvatar、昵称/学校/简介可编辑）、刷题统计图表（通过数/提交数/AC 率环形图、难度分布柱状图）、做题记录表格（题目名称/状态 status badge 彩色标签/时间/语言、分页、按 status 筛选下拉框）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-frontend/src/views/PersonalCenter.vue"
      unit_test_todo_ids: []
  checkpoint:
    last_completed_todo_idx: 3
    generated_files:
      - "oj-frontend/src/views/Home.vue"
      - "oj-frontend/src/views/Login.vue"
      - "oj-frontend/src/views/Register.vue"
      - "oj-frontend/src/views/PersonalCenter.vue"
      - "oj-frontend/src/api/user.ts"
---

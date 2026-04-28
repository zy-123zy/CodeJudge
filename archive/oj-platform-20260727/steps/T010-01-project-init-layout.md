---
harness:
  doc_id: "docs/steps/oj-platform/T010-01-project-init-layout"
  status: "completed"
  version: 1
  task_id: "T010"
  step_index: 1
  step_name: "前端 Vite 项目初始化与全局布局"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-frontend/src/"
      - "tests/"
    allowed_files:
      create:
        - "oj-frontend/package.json"
        - "oj-frontend/vite.config.ts"
        - "oj-frontend/tsconfig.json"
        - "oj-frontend/index.html"
        - "oj-frontend/src/main.ts"
        - "oj-frontend/src/App.vue"
        - "oj-frontend/src/router/index.ts"
        - "oj-frontend/src/store/user.ts"
        - "oj-frontend/src/utils/request.ts"
        - "oj-frontend/src/utils/websocket.ts"
        - "oj-frontend/src/components/Layout.vue"
        - "oj-frontend/src/styles/global.css"
      modify: []
      delete: []
    forbidden_dirs:
      - "oj-common/"
      - "oj-modules/"
      - "oj-gateway/"
      - "oj-api/"
  thresholds:
    max_files: 12
    max_lines: 400
  todo_list:
    - id: "TODO-01"
      content: "项目初始化：package.json（vue3/axios/vue-router/pinia/monaco-editor/@vicons/ionicons5）、vite.config.ts（含 proxy 代理 /api → localhost:8080、/ws → localhost:8200）、tsconfig.json（strict=true）、index.html、src/main.ts（创建 App + 注册 Router/Pinia）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-frontend/package.json"
        - "oj-frontend/vite.config.ts"
        - "oj-frontend/tsconfig.json"
        - "oj-frontend/index.html"
        - "oj-frontend/src/main.ts"
        - "oj-frontend/src/App.vue"
      unit_test_todo_ids: []
    - id: "TODO-02"
      content: "创建全局布局组件 Layout.vue：顶部导航栏（Logo/搜索入口/个人中心入口/登录注册按钮/根据角色显示管理后台入口）、左侧侧边栏（题目/题单/排行榜/个人中心 导航菜单）、右侧 <router-view> 内容区；全局 CSS 变量（主色调/背景色/边框色/字体大小）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-frontend/src/components/Layout.vue"
        - "oj-frontend/src/styles/global.css"
      unit_test_todo_ids: []
    - id: "TODO-03"
      content: "创建路由配置 router/index.ts：12 条路由定义（/、/login、/register、/problems、/problem/:id、/problem-lists、/problem-list/:id、/search、/leaderboard、/profile、/admin/problems、/admin/problem-lists、/admin/tags、/admin/users），meta 标注 requireAuth/requireAdmin"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-frontend/src/router/index.ts"
      unit_test_todo_ids: []
    - id: "TODO-04"
      content: "创建状态管理 store/user.ts：Pinia user store（token 存储 localStorage、userInfo userId/username/nickname/avatarUrl/role/passCount、login/logout actions、isLoggedIn/isAdmin getters）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-frontend/src/store/user.ts"
      unit_test_todo_ids: []
    - id: "TODO-05"
      content: "创建 Axios 封装 utils/request.ts：baseURL=/api、请求拦截器（从 user store 取 token 附加 Authorization: Bearer <token> Header）、响应拦截器（401 跳转 /login、统一 R.code 校验处理、提取 R.data）、创建 WebSocket 工具 utils/websocket.ts（connect(url)/disconnect()/onMessage callback/send msg/自动重连）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-frontend/src/utils/request.ts"
        - "oj-frontend/src/utils/websocket.ts"
      unit_test_todo_ids: []
  checkpoint:
    last_completed_todo_idx: 4
    generated_files:
      - "oj-frontend/package.json"
      - "oj-frontend/vite.config.ts"
      - "oj-frontend/tsconfig.json"
      - "oj-frontend/index.html"
      - "oj-frontend/src/main.ts"
      - "oj-frontend/src/App.vue"
      - "oj-frontend/src/router/index.ts"
      - "oj-frontend/src/store/user.ts"
      - "oj-frontend/src/utils/request.ts"
      - "oj-frontend/src/utils/websocket.ts"
      - "oj-frontend/src/components/Layout.vue"
      - "oj-frontend/src/styles/global.css"
---

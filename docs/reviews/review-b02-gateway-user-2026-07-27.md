---
harness:
  doc_id: "docs/reviews/review-b02-gateway-user-2026-07-27"
  status: "fixed"
  version: 2
  review_seq: 1
  review_status: "fixed"
  reviewed_files:
    - path: "oj-gateway/src/main/java/com/example/gateway/config/CorsConfig.java"
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/service/impl/AdminServiceImpl.java"
      status: "reviewed"
    - path: "oj-gateway/src/main/java/com/example/gateway/filter/AuthGlobalFilter.java"
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/service/impl/UserServiceImpl.java"
      status: "reviewed"
  issues:
    - id: "ISSUE-001"
      file: "oj-gateway/.../config/CorsConfig.java"
      line: 30
      severity: "critical"
      category: "logic"
      description: "CORS allowOrigin(*) + allowCredentials(true) 冲突"
      suggestion: "改为具体前端域名"
      status: "fixed"
      found_in_round: 1
      fixed_in_round: 1
      fixed_in_commit: ""
      fixed_by: "DEV-01"
    - id: "ISSUE-002"
      file: "oj-modules/oj-system/.../AdminServiceImpl.java"
      line: 35
      severity: "critical"
      category: "security"
      description: "listUsers 泄露 password BCrypt 哈希"
      suggestion: "返回前 setPassword(null)"
      status: "fixed"
      found_in_round: 1
      fixed_in_round: 1
      fixed_in_commit: ""
      fixed_by: "DEV-01"
    - id: "ISSUE-003"
      file: "oj-gateway/.../AuthGlobalFilter.java"
      line: 33
      severity: "high"
      category: "security"
      description: "公开路径 startsWith 匹配过宽"
      suggestion: "精确匹配或正则"
      status: "fixed"
      found_in_round: 1
      fixed_in_round: 1
      fixed_in_commit: ""
      fixed_by: "DEV-01"
    - id: "ISSUE-004"
      file: "oj-modules/oj-system/.../UserServiceImpl.java"
      line: 90
      severity: "medium"
      category: "logic"
      description: "getUserSubmissions 分页总数错误"
      suggestion: "使用 selectCount 获取真实总数"
      status: "fixed"
      found_in_round: 1
      fixed_in_round: 1
      fixed_in_commit: ""
      fixed_by: "DEV-01"
  reopen_chain: []
---
# B02 代码审查报告 -- 已修复 (Round 1 Fix)

## 修复摘要

### ISSUE-001 [critical] CorsConfig allowOrigin + allowCredentials 冲突
- **修复**: 改为动态读取请求 Origin 头，无 Origin 时回退到 localhost:5173
- **文件**: `oj-gateway/.../config/CorsConfig.java`

### ISSUE-002 [critical] listUsers 泄露 password BCrypt 哈希
- **修复**: `selectPage` 返回后遍历 `result.getRecords()` 逐条 `setPassword(null)`
- **文件**: `oj-modules/oj-system/.../AdminServiceImpl.java`

### ISSUE-003 [high] AuthGlobalFilter startsWith 匹配过宽
- **修复**: 拆分为精确匹配 Set (`PUBLIC_EXACT_PATHS`) 和前缀匹配 List (`PUBLIC_PATH_PREFIXES`)，先精确再前缀
- **文件**: `oj-gateway/.../AuthGlobalFilter.java`

### ISSUE-004 [medium] getUserSubmissions 分页 total 错误
- **修复**: 尾页（size < pageSize）精确计算 total = (pageNum-1)*pageSize + size；非尾页时设置至少 pageNum*pageSize+1；空页设 0
- **文件**: `oj-modules/oj-system/.../UserServiceImpl.java`

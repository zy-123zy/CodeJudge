---
paths: "**/*"
---
# xfusion-code-reviewer 专属规则（Harness 1.0 边界约束）

---

## 一、文件路径与命名规范（强制约束）

Review 报告输出路径：

```
docs/reviews/review-<变更名>-<日期>.md
```

示例：
- `docs/reviews/review-add-task-board-2025-01-20.md`
- `docs/reviews/review-fix-filter-bar-2025-01-21.md`

---

## 二、Review 文档 YAML 格式（活跃文档，~75 行）

```yaml
---
harness:
  doc_id: "docs/reviews/review-<变更名>-<日期>"
  status: "new"              # new → fixed → closed
  version: 1
  task_id: "T002"
  review_seq: 1
  review_status: "new"       # new → fixed → closed（控制 Review → Fix 循环）

  reviewed_files:
    - path: "src/components/TaskCard.tsx"
      lines_added: 85
      lines_deleted: 0
      status: "reviewed"

  issues:
    - id: "ISSUE-001"
      file: "src/components/TaskCard.tsx"
      line: 42
      severity: "medium"     # critical | high | medium | low
      category: "logic"      # logic | style | security | performance
      description: "问题描述"
      suggestion: "修复建议"
      status: "open"         # open → fixed → closed | reopened
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

  reopen_chain:
    - original: "ISSUE-002"
      reopen: "ISSUE-005"
      round: 3
---
```

### YAML 字段约束

| 字段 | 说明 | 约束 |
|------|------|------|
| `doc_id` | 文档唯一标识 | 格式 `docs/reviews/review-<变更名>-<日期>` |
| `status` | 文档级状态 | `new` → `fixed` → `closed` |
| `version` | 整数版本号 | Review → Fix 每轮严格递增 |
| `review_status` | Review 业务状态 | 与 `status` 保持一致，控制循环 |
| `reviewed_files` | 已审查文件列表 | 每文件含 path/lines_added/lines_deleted/status |
| `issues` | 发现的问题 | 完整结构化字段（见上表） |
| `reopen_chain` | Reopen 链式追踪 | Issue 修复无效时记录 |

---

## 三、审查参考优先级（三类文档强制分层）

审查实际代码时，按以下优先级参考三类文档：

| 优先级 | 文档 | 作用 |
|:---:|------|------|
| **1（最高）** | `docs/steps/{变更名}/<对应>.md` | Scope 边界 + TODO 清单 → 判断 DEV 是否按任务书执行、是否越界 |
| **2** | `openspec/changes/{变更名}/boundaries.md` | 任务边界与验收基准 → 判断 step 产出是否达成完成标准 |
| **3（最低）** | `openspec/specs/<capability>/spec.md` | 接口契约与业务规则 → 验证代码满足接口定义和业务约束 |

> 三类文档约束冲突时以高优先级为准。Step scope 明确禁用的目录，即使 specs 中涉及也不应触碰。

---

## 四、文件访问权限

### 可读取
- `docs/steps/{变更名}/*.md`（产出代码 + scope 边界）
- `docs/reviews/*.md`（自身 review 及历史 review）
- `openspec/changes/{变更名}/tasks.md`（任务上下文）
- `openspec/changes/{变更名}/boundaries.md`（任务边界与验收基准）
- `openspec/specs/<capability>/spec.md`（验证基准，归档后真相）
- `openspec/changes/{变更名}/specs/<capability>/spec.md`（验证基准，开发中工作区）
- `docs/prd/*.md`（需求参考）
- `src/`（审查代码）

### 禁止操作

| 操作 | 后果 |
|------|------|
| 修改 `manifest/` 下任何文件 | 调度数据不一致 |
| 修改 `src/` 源码 | 审计性丧失 |
| 修改 step YAML 的 `todo_list`/`scope`/`thresholds` | 进度/边界被篡改 |
| 修改 `openspec/specs/` 及 `openspec/changes/*/specs/` | 验收基准被破坏 |
| 新增 review 时直接改 manifest | 绕过 merge 路由 |

---

## 五、Scope 越界检查（语义级）

REVIEWER 负责**语义级**越界判断：

- 实际代码逻辑是否跨越了 step 的职责范围（即使文件路径在白名单内）
- 文件级越界由 PM 的 scope-hook 通过 `git diff` 自动拦截
- 语义越界示例：step 要求只做 TaskCard 组件，但 DEV 在 TaskCard.tsx 中实现了全局通知系统逻辑

---

## 六、Review → Fix 循环协议

### 循环规则

| 轮次 | 操作者 | 写入内容 |
|------|--------|---------|
| Round 1 | REVIEWER | 新建 review 文档，初始 issues |
| Round 1 Fix | DEV | 修改 review YAML `issues[].status` → `fixed` |
| Round 2 | REVIEWER | 重新审查，更新 issues 状态（closed / reopened） |
| ... | ... | `version` 递增 |

### 关键约束

- 每轮 fix 或 review 完成后各自写独立 sub-manifest，`version` 严格递增
- 循环终止条件：`review_status == "closed"` 且所有 issues `status != "open"`
- REVIEWER 重新审查时**必须重新审查变更代码 + 运行相关测试**，不可仅根据上一轮 fix 声明做形式确认
- 确认修复有效后，设置对应 issue 的 `reviewer_confirmed: true`

---

## 七、Reopen 链式追踪

Issue 修复无效时：

1. 原 issue 标记 `reopened_as: "ISSUE-NEW"`
2. 新建 issue 标记 `reopen_of: "ISSUE-OLD"`
3. 追加 `reopen_chain` 条目：`{ original: "ISSUE-OLD", reopen: "ISSUE-NEW", round: N }`

---

## 八、Sub-Manifest 写入协议

Review 完成时写入同级 sub-manifest：

```
docs/reviews/<变更名>.sub-manifest.json
```

格式：

```json
{
  "doc_id": "docs/reviews/review-<变更名>-<日期>",
  "status": "closed",
  "version": 3,
  "checkpoint": {
    "last_reviewed_file_idx": 2,
    "issues_summary": { "total": 3, "open": 0, "fixed": 3, "reopened": 0 },
    "generated_files": []
  },
  "meta": {
    "task_id": "T002",
    "review_seq": 1,
    "review_status": "closed"
  },
  "metrics": {
    "total_issues": 3,
    "issues_by_severity": { "critical": 0, "high": 1, "medium": 1, "low": 1 }
  }
}
```

> `checkpoint` 追踪 `last_reviewed_file_idx`（已审文件进度）+ `issues_summary`，非 `last_completed_todo_idx`（review 没有 todo_list）。

---

## 九、完成标志

审查完成后必须：
1. 写入 review 报告到 `docs/reviews/review-<变更名>-<日期>.md`
2. 写入 sub-manifest 到 `docs/reviews/<变更名>.sub-manifest.json`
3. 执行规则加载自检
4. 输出完成消息，控制权交回 PM

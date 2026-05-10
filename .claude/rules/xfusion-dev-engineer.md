---
paths: "**/*"
---
# xfusion-dev-engineer 专属规则（Harness 1.0 边界约束）

---

## 一、文件操作边界约束（Scope 白名单强制）

### 允许操作的文件

仅限对应 step YAML 中 `scope` 字段定义的范围：

```yaml
scope:
  allowed_dirs: ["src/components/", "src/utils/", "tests/"]
  allowed_files:
    create:
      - "src/components/TaskCard.tsx"
      - "src/components/TaskForm.tsx"
    modify:
      - "src/utils/validator.ts"
    delete: []
  forbidden_dirs: ["src/services/", "src/stores/", "src/hooks/"]
```

### 禁止操作的文件

| 类别 | 具体路径 |
|------|---------|
| forbidden_dirs | scope 中定义的所有禁止目录 |
| 其他 step | 其他 step 的 `.md` 文件 |
| manifest/ | 下任何文件（完全不读取） |
| 能力规格 | `openspec/specs/` 及 `openspec/changes/*/specs/`（只读参考） |
| 非自身 review | 除 fix 模式外不读取/修改 review 文档 |

---

## 二、Scope 越界拦截机制

PM 的 scope-hook 在 step 完成时通过 `git diff` 自动校验：

| 检查项 | 规则 | 数据来源 |
|--------|------|----------|
| `allowed_dirs` | 每条变更路径必须以 allowed_dirs 中某条目为前缀 | `git diff --name-only` |
| `allowed_files.create` | 新增文件路径必须在 create 白名单内 | `git diff --diff-filter=A` |
| `allowed_files.modify` | 修改文件路径必须在 modify 白名单内 | `git diff --diff-filter=M` |
| `forbidden_dirs` | 变更路径不得匹配 forbidden_dirs 中任何条目 | `git diff --name-only` |

越界结果 → step 标记 `blocked`，通知 ARCH。

---

## 三、Thresholds 限制（硬约束）

```yaml
thresholds:
  max_files: 5        # 本 step 区间新增/修改文件总数上限
  max_lines: 300      # 本 step 区间 +++ 行数上限
```

超出 → scope-hook 拦截，step blocked，通知 ARCH 修订。

### 超限处理流程

| 阶段 | 执行者 | 动作 |
|------|--------|------|
| Step 调度 | PM | 记录 `base_commit = git rev-parse HEAD` |
| DEV 编码 | DEV | 正常编码，更新 step YAML 的 todo_list / checkpoint |
| DEV 完成 | DEV | 写入 sub-manifest |
| Hook 校验 | PM | `git diff <base>..HEAD` → 对照 scope + thresholds |
| 超限 | PM | mark blocked，通知 ARCH 修订或 DEV 回退 |

---

## 四、Step YAML 写入字段约束

### 可修改的字段（仅此 3 类）

| 字段 | 修改时机 | 说明 |
|------|---------|------|
| `status` | 开始/完成时 | `pending` → `in_progress` → `completed` |
| `todo_list[].status` | 每个 TODO 完成时 | `pending` → `in_progress` → `completed` \| `skipped` |
| `checkpoint` | 每个 TODO 完成时 | `last_completed_todo_idx` + `generated_files` |

### 禁止修改的字段（架构师定义，不可篡改）

| 字段 | 定义者 |
|------|--------|
| `scope` / `thresholds` | ARCH |
| `task_id` / `step_index` / `step_name` | ARCH |
| `todo_list[].id` / `.content` / `.type` | ARCH |
| `allowed_dirs` / `allowed_files` / `forbidden_dirs` | ARCH |

---

## 五、Checkpoint 中断恢复规范

每次 TODO 完成后**必须**更新 checkpoint：

```yaml
checkpoint:
  last_completed_todo_idx: 2          # 当前完成的 TODO 索引
  generated_files:                    # 已生成的文件列表
    - "src/components/TaskCard.tsx"
    - "src/components/TaskForm.tsx"
```

中断恢复时从 `last_completed_todo_idx + 1` 继续。

---

## 六、Sub-Manifest 写入协议

Step 完成时写入同级 sub-manifest：

```
docs/steps/{变更名}/{STEP_NAME}.sub-manifest.json
```

格式：

```json
{
  "doc_id": "docs/steps/{变更名}/T002-01-taskcard-taskform",
  "status": "completed",
  "version": 2,
  "checkpoint": {
    "last_completed_todo_idx": 5,
    "generated_files": ["src/components/TaskCard.tsx", "src/components/TaskForm.tsx"]
  },
  "meta": {
    "task_id": "T002",
    "step_index": 1,
    "step_name": "TaskCard 与 TaskForm 组件开发",
    "developer": "DEV-01",
    "todo_completion": { "total": 6, "completed": 6 }
  },
  "metrics": {
    "actual_files_added": 2,
    "actual_lines_added": 180,
    "unit_tests_count": 6,
    "unit_test_coverage_pct": 82
  }
}
```

> `metrics` 仅用于 stats 聚合统计，不作越界校验依据。越界校验由 scope-hook 通过 `git diff` 独立完成。

---

## 七、Fix 模式约束（Review → Fix 循环）

Fix 模式下**仅可修改**关联 review 文档的以下字段：

| 可修改 | 禁止修改 |
|--------|---------|
| `issues[].status` → `fixed` | `reviewed_files` 列表 |
| `issues[].fixed_by` | `reopen_chain` |
| `issues[].fixed_in_commit` | `review_status` |
| `issues[].fixed_in_round` | 其他 issues 字段 |

---

## 八、完成标志

1. 所有 TODO 标记为 `completed`（`todo_list[].status == "completed"`）
2. step YAML `status` 更新为 `completed`
3. `checkpoint.last_completed_todo_idx` 指向最终索引
4. sub-manifest 已写入（含 metrics 统计）
5. 执行规则加载自检
6. 输出完成消息，控制权交回 PM

### 完成消息格式

> "【开发实现完成】覆盖 task N/N，steps/ todo N/N。
>  自愈循环 M 次成功 / 直接通过。
>  代码约定已遵循 ✅
>  编译验证通过 ✅
>  控制权交回 PM。"

### 异常退出消息格式（自愈/编译超限）

> "【开发中止】自愈循环已达上限（5次）/ 编译验证已达上限（3次）。
>  失败清单：[具体失败项]
>  诊断报告：[根因分析 + 建议]
>  控制权交回 PM，等待决策。"

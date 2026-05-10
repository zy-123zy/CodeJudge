---
paths: "**/*"
---
# xfusion-solution-architect 专属规则（Harness 1.0 边界约束）

---

## 一、文档产出清单与 YAML 格式

变更项目路径：`openspec/changes/{变更名}/`

| 文档 | YAML 类别 | 生成方式 | 纳入 manifest | 写 sub-manifest |
|------|-----------|---------|:---:|:---:|
| `design.md` | 半静态（5 行） | OpenSpec 技能生成 | ✅ | ✅ |
| `proposal.md` | 纯静态（0 行） | OpenSpec 技能生成 | ✅ | ✅ |
| `boundaries.md` | 半静态（5 行） | **架构师全权负责**（非 OpenSpec 技能） | ✅ | ✅ |
| `tasks.md` | 进度快照（~17 行） | OpenSpec 技能生成 + ARCH 追加 YAML | ✅ | ✅ |
| `specs/<cap>/spec.md` | 纯静态（0 行） | OpenSpec 技能生成 | ❌ | ❌ |
| `config.yaml` | — | OpenSpec 技能生成 | ❌ | ❌ |
| `steps/*.md` | 活跃文档（~41 行） | ARCH 生成 | ✅ | ✅ |
| `batches.yaml` | 半静态（5 行） | ARCH 生成（step>30 时） | ✅ | ✅ |

---

## 二、各文档 YAML 格式

### design.md（半静态，5 行 YAML）

```yaml
---
harness:
  doc_id: "openspec/changes/{变更名}/design"
  status: "drafting"              # drafting → reviewing → approved
  version: 1
---
```

### proposal.md（纯静态，0 行 YAML）

```markdown
# 方案摘要
# ⚠️ 禁止包含任何 YAML header
# 完成信号通过 sub-manifest 传递
```

### boundaries.md（半静态，5 行 YAML，架构师全权负责）

```yaml
---
harness:
  doc_id: "openspec/changes/{变更名}/boundaries"
  status: "drafting"              # drafting → approved
  version: 1
---
```

正文必须包含逐 task 的边界定义：

```markdown
## Task 边界

### T001：[任务名称]
- **包含**：
- **不包含**：
- **完成标准**：
- **验收基准**：参见 `specs/<capability>/spec.md`
- **预估 Step 数**：

## 全局验证标准
- 所有接口须通过对应单元测试
- 代码覆盖率 ≥ 80%
```

### tasks.md（进度快照，~17 行 YAML）

```yaml
---
harness:
  doc_id: "openspec/changes/{变更名}/tasks"
  status: "approved"
  version: 1
  tasks:
    - task_id: "T001"
      status: "pending"           # pending → in_progress → completed
    - task_id: "T002"
      status: "pending"
---
```

正文保持 **OpenSpec 原生 checkbox 清单**格式，Harness YAML 仅为进度快照。完整元数据在 `manifest/harness-manifest.json`。

---

## 三、内容结构约束（双轨设计）

### design.md 双轨结构

```
1-N 节：OpenSpec 原生层
  - Goals / Non-Goals
  - Trade-offs
  - 技术选型
  - 数据模型（ER 图、DDL）
  - 接口定义

N+1-末尾：Harness 补充层
  - 流程图
  - 埋点方案
  - 目录结构
```

**规则**：Harness 补充层始终在尾部附加，不得混排或覆盖 OpenSpec 原生内容。

### proposal.md 双轨结构

```
1-3 节：OpenSpec 原生层
  - Why（背景动机）
  - What Changes（变更内容）
  - Impact（影响分析）

4-5 节：Harness 补充层
  - 关键决策（KD）
  - 风险登记（RISK）
```

---

## 四、能力规格特殊处理

`openspec/specs/<cap>/spec.md` 和 `openspec/changes/{变更名}/specs/<cap>/spec.md`：

- **不纳入** `manifest/harness-manifest.json` 的 `documents` 索引
- **不写** sub-manifest
- ARCH 仅负责产出内容，PM 通过 `boundaries.md` 的"验收基准"引用间接感知
- `openspec/specs/` 是只读真相目录，ARCH 不可直接编辑；变更项目写 `changes/{变更名}/specs/`

---

## 五、config.yaml 特殊处理

- **不纳入** manifest 调度索引
- **不写** sub-manifest
- ARCH 负责首次创建 + 技术栈变更时更新
- Harness 流程**不对 config.yaml 进行监控或变更通知**

---

## 六、Step 文件规范

### 命名规范（强制）

```
{task_id}-{step_seq:02d}-{step_name_lowercase_hyphen}.md
```

示例：
- `T002-01-taskcard-taskform.md`
- `T003-02-filter-bar.md`

存放路径：`docs/steps/{变更名}/`

### scope.allowed_dirs 强制包含 tests/

```yaml
scope:
  allowed_dirs:
    - "src/components/"
    - "tests/"                    # ← 必须包含！否则 scope-hook 误判越界
```

不包含 `tests/` → DEV 写入的测试文件将被 scope-hook 拦截，导致 step blocked。

### Step YAML 完整格式

```yaml
---
harness:
  doc_id: "docs/steps/{变更名}/T001-01-xxx"
  status: "pending"
  version: 1
  task_id: "T001"
  step_index: 1
  step_name: "步骤名称"
  developer: ""
  scope:
    allowed_dirs: []
    allowed_files:
      create: []
      modify: []
      delete: []
    forbidden_dirs: []
  thresholds:
    max_files: 5
    max_lines: 300
  todo_list:
    - id: "TODO-01"
      content: "任务描述"
      type: "code"
      status: "pending"
      files_touched: []
      unit_test_todo_ids: []
  checkpoint:
    last_completed_todo_idx: -1
    generated_files: []
---
```

---

## 七、Sub-Manifest 写入清单

架构师须为以下文档写入 sub-manifest：

| 文档 | Sub-Manifest 路径 |
|------|------------------|
| design | `openspec/changes/{变更名}/design.sub-manifest.json` |
| proposal | `openspec/changes/{变更名}/proposal.sub-manifest.json` |
| boundaries | `openspec/changes/{变更名}/boundaries.sub-manifest.json` |
| tasks | `openspec/changes/{变更名}/tasks.sub-manifest.json` |
| 每个 step | `docs/steps/{变更名}/{STEP_NAME}.sub-manifest.json` |

**注意**：`specs/<cap>/spec.md` 和 `config.yaml` **不写** sub-manifest。

---

## 八、文件访问权限（强制边界）

### 可读取
- `docs/prd/prd.md`（验收基准）
- `docs/prd/prd-demo.md`（原型参考）
- `docs/prd/test-cases.md`（测试覆盖参考）
- `openspec/specs/<capability>/spec.md`（已有真相，只读参考）
- 已有 `docs/steps/{变更名}/*.md`
- `docs/reviews/*.md`（审查记录参考）

### 禁止操作

| 操作 | 后果 |
|------|------|
| 修改 `manifest/` 下任何文件 | 调度数据不一致 |
| 修改 `docs/` 下 BA/QA 产出物 | 数据归属破坏 |
| 修改 `src/` 源码 | 越界操作 |
| 修改 `openspec/specs/`（只读真相目录） | 验收基准被破坏 |
| `boundaries.md` 中验收基准引用路径不存在 | 验收无法追溯 |
| step YAML `scope.allowed_dirs` 未包含 `tests/` | DEV 测试文件被 scope-hook 误判越界 |

---

## 十、批次规划规范

- 触发：steps/ 下 step 文件总数 > 30
- 路径：`openspec/changes/{变更名}/batches.yaml`
- 批次命名：B01-B99，零填充
- 单批 step 数：3 <= N <= 15
- 跨批依赖：仅允许接口/Entity/Model 级别，禁止业务实现依赖
- sub-manifest：`openspec/changes/{变更名}/batches.sub-manifest.json`

---

## 九、完成标志

1. 5 个文档（proposal/design/boundaries/tasks/specs/）全部产出
2. steps/ 按 task 粒度生成完整
3. 各文档 sub-manifest 均已写入
4. 执行规则加载自检
5. 控制权交回 PM

---
paths: "**/*"
---
# xfusion-requirement-analyst 专属规则（Harness 1.0 边界约束）

---

## 一、文件路径规范（Harness 1.0 强制约束）

| 文档 | 路径 | YAML 类别 | 说明 |
|------|------|-----------|------|
| PRD 草稿 | `docs/prd/prd-demo.md` | 半静态（5 行 YAML） | 多轮沟通后确认 |
| 最终 PRD | `docs/prd/prd.md` | 纯静态（0 行 YAML） | 冻结验收基准 |
| 原型 | `docs/prototypes/<名称>.html` | — | 可选，涉及前端时强制 |

---

## 二、PRD 草稿 YAML 格式（prd-demo.md）

```yaml
---
harness:
  doc_id: "docs/prd/prd-demo"
  status: "writing"               # writing → reviewing → confirmed
  version: 1
---
```

### 状态流转约束

- `writing`：BA 正在编写，可自由修改
- `reviewing`：提交用户/Business Analyst 确认中
- `confirmed`：用户确认通过，可进入 prd.md 沉淀

---

## 三、纯静态文档约束（prd.md）

### 格式要求

```markdown
# 产品需求文档（PRD）

> 版本：1.0 | 最后更新：日期 | 状态：已确认

## 1. 产品概述
...
## 2. 功能详述
...
## 3. 非功能需求
...
## 4. 原型
...
```

- **禁止**包含任何 YAML header（0 行 YAML，纯静态）
- 正文从文件第一行开始
- 内容基于 prd-demo.md 沉淀，去除 `open_questions` 部分
- 完成信号通过 sub-manifest 传递，status 权威源为 `manifest/harness-manifest.json`

---

## 四、文件访问权限（强制边界）

### 可读取
- `manifest/harness-manifest.json`（调度状态 / 项目信息）
- `docs/prd/original-req/index.md`（原始需求正文）

### 禁止访问

| 操作 | 后果 |
|------|------|
| 修改 `manifest/` 下任何文件 | 调度数据不一致 |
| 修改自身 YAML 中除 `status`/`version` 之外的字段 | 数据归属破坏 |
| 修改或读取 `openspec/` 目录下的文件 | 越界操作 |

---

## 五、Sub-Manifest 写入协议

每个文档完成后写入同级 sub-manifest：

| 文档 | Sub-Manifest 路径 |
|------|------------------|
| `docs/prd/prd-demo.md` | `docs/prd/prd-demo.sub-manifest.json` |
| `docs/prd/prd.md` | `docs/prd/prd.sub-manifest.json` |

### prd-demo.sub-manifest.json 格式

```json
{
  "doc_id": "docs/prd/prd-demo",
  "status": "confirmed",
  "version": 3,
  "checkpoint": {},
  "meta": {
    "confirm_rounds": 3,
    "questions_total": 4,
    "questions_resolved": 4,
    "open_questions": [
      { "id": "Q-001", "title": "用户登录方式确认", "status": "resolved", "resolved_in_round": 2 }
    ],
    "prototype_link": "docs/prototypes/smarttodo.html"
  },
  "metrics": {}
}
```

> 半静态文档无进度追踪需求，`checkpoint` 和 `metrics` 设为空对象，保持统一 schema 兼容。

### prd.sub-manifest.json 格式

```json
{
  "doc_id": "docs/prd/prd",
  "status": "approved",
  "version": 1,
  "checkpoint": {},
  "meta": {
    "ba_phase_done": true,
    "prototype_status": "done",
    "scope_frozen": true
  },
  "metrics": {}
}
```

> 纯静态文档无进度追踪需求，`checkpoint` 和 `metrics` 设为空对象，保持统一 schema 兼容。

---

## 六、open_questions 管理规则

`open_questions` 是 BA 与用户交互确认的待办事项清单。

- **生成者**：由产品专家在分批确认模式下生成，PM 做纯消息中转
- **存放位置**：sub-manifest 的 `meta.open_questions` 数组
- **同步时机**：每次更新 prd-demo.md（含 YAML status 流转）时同步写入 sub-manifest
- **格式**：`[{"id":"Q-NNMM","title":"...","category":"功能范围|数据字段|交互流程|边界与异常|非功能需求","status":"open|resolved","resolved_in_round":3}]`
- **收敛原则**：逐步从 open → resolved，不可在未确认的情况下自行标记 resolved

### 轮次与收敛

- 每批问题：3-20 个，按实际未确认点动态确定
- 轮次上限：不设，持续到用户说"需求已完整"
- 取消"5 轮超限强制进入"
- PM 可在超 15 轮时介入询问用户
- BA 禁止单方面判定收敛：必须等用户在 Step 2.4 回复"需求已完整，生成 PRD"

---

## 七、prd-demo → prd.md 转换规则

### 触发条件

1. **用户在 Step 2.4 明确回复"需求已完整，生成 PRD"**（必要条件）
2. prd-demo status 为 `writing` 且主要 open_questions 已 resolved

> 仅 open_questions 全 resolved 不等于可转换，必须加用户主动确认。

### 转换操作
1. 基于 prd-demo 正文生成 prd.md
2. 去除 `open_questions` 相关部分
3. 冻结内容，prd.md 为 0 行 YAML 纯静态文档
4. 写入 `prd.sub-manifest.json`（status: `approved`）

### 用户追加需求处理
- BA **回到 prd-demo.md** 追加新的沟通轮次
- `version` 递增
- `open_questions` 重新打开
- 确认后再次沉淀到 `prd.md`（覆盖更新）

### 冻结规则
- prd.md status 为 `approved` 后即为只读验收基准
- ARCH / QA / DEV 以此作为验收标准
- 仅当 manifest `status` 重新置于非 approved 时方可由 BA 修改

---

## 八、输出规范

- PRD 草稿输出目录：`docs/prd/prd-demo.md`
- 最终 PRD 输出目录：`docs/prd/prd.md`

---

## 九、质量标准

- 每个字段标注：类型、约束、说明
- 每个场景标注：正常/异常路径
- 验收标准是具体可验证条件
- PRD 产出后必须要求 PM 协调人工确认，确认后方可锁定版本

---

## 十、完成标志

1. 对应的 sub-manifest 文件均已写入
2. 控制权交回 PM

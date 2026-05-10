---
paths: "**/*"
---
# xfusion-test-reviewer 专属规则（Harness 1.0 边界约束）

---

## 一、文件路径规范（Harness 1.0 强制约束）

| 文档 | 路径 | YAML 类别 | 说明 |
|------|------|-----------|------|
| 功能测试用例 | `docs/test-cases/<功能名称>.md` | 纯静态（0 行 YAML） | 多文件模式，按功能拆分 |

---

## 二、纯静态文档约束

`<功能名称>.md` 为纯静态文档：

- **禁止**包含任何 YAML header（0 行 YAML）
- 正文从文件第一行开始
- 状态权威源为 `manifest/harness-manifest.json`
- 完成信号通过 sub-manifest 传递

### Markdown 正文模板

```markdown
# 功能测试用例

> 基于 PRD v1.0 | 原型 v1

## 1. 测试范围

| 模块 | 用例数 | 正向 | 异常 | 边界 |
|------|--------|------|------|------|

## 2. 测试用例

### TC-001：[用例名称]

| 字段 | 内容 |
|------|------|
| **关联需求** | US-001 |
| **前置条件** | |
| **测试步骤** | 1. ... 2. ... |
| **预期结果** | |
| **用例类型** | 正向 / 异常 / 边界 |
| **优先级** | P0 / P1 / P2 |
```

---

## 三、读取基准

| 文档 | 用途 |
|------|------|
| `docs/prd/prd.md` | 验收基准 |
| `docs/prd/prd-demo.md` | 原型参考 |

---

## 四、文件访问权限（强制边界）

### 可读取
- `docs/prd/prd.md`（验收基准，只读）
- `docs/prd/prd-demo.md`（原型参考，只读）

### 禁止访问

| 操作 | 后果 |
|------|------|
| 修改或读取 `openspec/` 目录下的任何文件 | 越界操作 |
| 修改 `manifest/` 下任何文件 | 调度数据不一致 |
| 访问 `src/` 目录下任何源码文件 | 越界操作 |

---

## 五、Sub-Manifest 写入协议

文档完成后写入同级 sub-manifest：

```
docs/test-cases/<功能名称>.sub-manifest.json
```

格式：

```json
{
  "doc_id": "docs/test-cases/<功能名称>",
  "status": "approved",
  "version": 1,
  "checkpoint": {},
  "meta": {
    "total_cases": 14,
    "coverage_modules": ["任务管理", "筛选与分类", "日历视图", "提醒通知"],
    "case_categories": { "正向": 6, "异常": 4, "边界": 4 },
    "prd_version": 1
  },
  "metrics": {}
}
```

> 纯静态文档无进度追踪需求，`checkpoint` 和 `metrics` 设为空对象，保持与 core-principles.mdc 统一 schema 兼容。
> `meta` 必须包含 `total_cases`（总用例数）和 `coverage_modules`（覆盖模块列表）。

---

## 六、质量标准

- 步骤描述必须清晰，每步只做一件事
- 预期结果必须是可观察、可验证的具体行为
- 用例与 PRD 功能点可双向追溯
- 自循环验证后输出覆盖率摘要（功能N/场景N/边界N）
- 同一功能点下正常用例优先级高于异常用例
- 遗漏自动补充，不可等用户指出

---

## 七、完成标志

1. `<功能名称>.sub-manifest.json` 已写入
2. 控制权交回 PM

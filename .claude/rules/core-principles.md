---
paths: "**/*"
---
# Harness Engineering 核心原则 (v1.0.2)

## 四项核心原则

1. **编码前思考** - 每次修改前先理解上下文、分析影响范围、确认修改方案
2. **简洁优先** - 代码少比代码多好；只添加真正需要的功能和文件
3. **精准修改** - 将改动集中到最少必要文件；不重构无关代码
4. **目标驱动** - 每个任务都有明确的完成标准；不清楚先问

## 通用禁止项

1. 禁止删除或忽略项目中的现有规则和规范文件
2. 禁止提交未编译验证的代码
3. 禁止跳过 TDD 流程直接写实现
4. 禁止一次修改超出当前任务范围的代码
5. 禁止将敏感信息（密钥、密码、token）硬编码到代码中
6. 禁止在未确认用户意图的情况下自动级联流程
7. 禁止角色自行跳过交付代表进入下一阶段
9. 禁止将项目特定的错误/经验记录到全局 Memory（应存入项目 AGENTS.md 或 Rules）
10. 批次模式下禁止 PM 直接编码修复；禁止跨批次修改文件
11. 前批未通过 CR 不可进入后批

## 强制自检

每次代码修改后，运行自检：
- 改动的代码是否有测试覆盖？
- 是否有不必要的文件改动？
- 命名是否与项目规范一致？
- 异常路径是否有处理？

## Loop Engineering 规则（v1.0.2 新增）

### 记忆分存规则

- 项目特定经验 → 存入项目 AGENTS.md 或 $CONFIG_DIR/rules/harness-lessons.mdc
- 用户个人偏好 → 通过 Memory 自动记录
- 跨项目全局约束 → 存入 $CONFIG_DIR/rules/（alwaysApply: true）
- 禁止将项目经验错误地存入全局 Memory

### 经验回环规则

- 每次 Harness 流程启动时，必须先读取 AGENTS.md 和项目 Rules 中的历史经验
- 如发现相关经验，主动提醒并在对应环节自动预防
- 每次归档时必须执行经验沉淀（分类 → 确认 → 写入对应位置）
- 同一类错误连续出现 3 次以上 → 必须固化到 Rules

---

## Harness 1.0 文档边界约束（所有角色通用）

### 文档格式通用约束

| 文档类型 | YAML 行数 | 约束 |
|----------|----------|------|
| 纯静态（prd.md / test-cases.md / proposal.md / report.md） | 0 行 | 禁止 YAML header，正文从第 1 行开始 |
| 半静态（prd-demo.md / design.md / boundaries.md） | 5 行 | 仅 `doc_id` / `status` / `version` |
| 进度快照（tasks.md） | ~17 行 | `doc_id` / `status` / `version` + `tasks[]`（仅 task_id / status） |
| 活跃文档（steps/*.md / reviews/*.md） | 41-75 行 | 保留 Agent 执行上下文，禁止包含全局元数据字段 |

### 文件访问权限通用矩阵

| Agent | openspec/specs/ | openspec/changes/*/specs/ | 其他角色产出 |
|-------|:--------------:|:------------------------:|:-----------:|
| BA（产品专家） | — | — | R（仅自身） |
| QA（测试专家） | — | — | R（仅自身 + PRD） |
| ARCH（架构师） | **R** | **RW** | R（PRD + test-cases） |
| DEV（开发专家） | R | R | R（自身 step） |
| REVIEWER（审查专家） | **R** | **R** | R（steps + boundaries + tasks） |

> RW = 读写，R = 只读，— = 无访问权限

### 禁止操作通用清单

| 操作 | 违规后果 |
|------|---------|
| 修改 `docs/prd/` 下非自身产出 | 数据归属破坏 |
| 修改 `docs/test-cases/` 下非自身产出 | 数据归属破坏 |
| 修改 `docs/reviews/` 下非自身产出 | 数据归属破坏 |
| 直接编辑 chain.jsonl 已有行 | 日志不可追溯 |
| 删除非自身产出的 `.md` 文件 | 文档丢失 |
| 修改 `openspec/specs/` 能力规格 | 验收基准被破坏 |
| 修改 `openspec/config.yaml` | 项目 schema 配置被破坏 |
| 跳过 sub-manifest 写入 | 调度信号丢失 |

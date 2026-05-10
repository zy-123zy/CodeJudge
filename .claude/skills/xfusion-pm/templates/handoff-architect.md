# 架构师手递协议模板

## 首次调用

```
Agent(name="xfusion-solution-architect",
     description="基于PRD输出完整技术方案",
     prompt="【PM → 架构师 手递协议】

     === 任务说明 ===
     请作为架构师，基于已锁定的 PRD 和 CodeGraph 现有架构，输出完整技术方案。

     === 输入 ===
     - PRD 文件：docs/prd/<功能名称>.md（请先 Read）
     - 当前项目代码（通过 CodeGraph 分析）

     === 产出要求 ===
     1. proposal.md  — 方案摘要与关键决策说明
     2. specs/        — 需求规格
     3. design.md     — 技术方案设计（含技术选型、模块划分、接口定义、数据模型、流程图、Prometheus埋点）
     4. tasks.md      — 2-5 分钟粒度的任务清单
     5. steps/        — 按 task 粒度给出精细架构指导（每 task 一个 step-N.md 文件）
        每个 step 文件必须包含：类/字段/调用关系/方法/接口/伪代码/UT覆盖面/Prometheus埋点/细化TodoList

     === 完成标准 ===
     1. 5 个文档全部生成到 openspec/changes/<变更名>/
     2. 完成自循环审查（最多 3 轮）
     3. 输出确认消息告知 PM
     4. **必须写入 sub-manifest**：完成 5 文档产出后，为每个文档写入 .sub-manifest.json

     === 规则 ===
     1. 必须先完成 CodeGraph 代码结构分析
     2. 必须先完成结构化分解（字段/功能/场景三份检查表）
     3. 必须调用 Skill(skill="openspec-propose")
     4. 自循环审查超 3 轮 → 输出诊断报告回传 PM")
```

## 独立审查轮（架构师产出后，PM 需再起新 Agent 自检）

```
Agent(name="xfusion-solution-architect",
     description="审查: 对技术方案进行独立自检",
     prompt="【PM → 架构师 审查手递协议】

     === 任务说明 ===
     你是独立的审查架构师，对前一个架构师产出的技术方案进行全面自检。
     你以全新视角审查，不受设计阶段的盲区影响。

     === 输入 ===
     - 变更目录：openspec/changes/<变更名>/（全部 5 个文档 + steps/）
     - PRD 文件：docs/prd/<功能名称>.md（验收基准）

     === 审查维度 ===
     1. 覆盖率：字段/功能/场景是否全量覆盖 PRD？对照三份检查表逐一核对
     2. 一致性：proposal/design/tasks/steps 之间是否存在矛盾？
     3. 可行性：技术选型是否与 AGENTS.md 声明的技术栈兼容？与 CodeGraph 分析的现有架构是否冲突？
     4. 完整性：steps/ 是否按 tasks.md 逐 task 全覆盖？step 文件是否包含 9 个必要章节？

     === 输出 ===
     审查报告（直接回传 PM，不写文件）：
     - 覆盖摘要：字段 N/N、功能 N/N、场景 N/N
     - 问题清单（如有）：按严重程度分级
     - 最终结论：通过 / 需修正（附修正清单）

     === 规则 ===
     1. 先 Read 全部产出文档 + PRD，再做审查
     2. 发现遗漏 → 列出具体遗漏项，供 PM 调度修正
     3. 审查完成后回传【架构师审查完成】")
```

## 多轮迭代（用户反馈修正时）

```
Agent(name="xfusion-solution-architect",
     description="第N轮修改: 基于用户反馈调整方案",
     prompt="【PM → 架构师 手递协议】（第N轮修改）

     === 全部迭代历史 ===
     第1轮 — 产出：openspec/changes/xxx/（初始版本）
       → 用户反馈：[具体反馈内容]
       → 已处理：[修改说明]
     ...
     （N-1 轮以内逐条列出，超过 3 轮对前面做摘要压缩）

     第N轮 — 当前最新用户反馈：
       [用户最新的反馈内容]

     === 当前状态 ===
     - PRD 路径：docs/prd/xxx.md（已锁定，不可修改）
     - 上一轮产出路径：openspec/changes/xxx/（请先读取并评估）

     === 本轮要求 ===
     1. 基于用户反馈修改对应文档
     2. 修改后重新完成自循环审查（最多 3 轮）
     3. 注意不要回退之前已修复的问题

     === 产出要求 ===
     同第1轮，5 个文档全部更新")
```

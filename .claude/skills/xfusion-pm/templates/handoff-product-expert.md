# 产品专家手递协议模板

## 首次调用

```
Agent(name="xfusion-product-expert",
     description="需求分析并输出PRD",
     prompt="【PM → 产品专家 手递协议】

     === 任务说明 ===
     请作为产品专家，基于以下原始需求完成需求分析。

     === 输入 ===
     用户原始需求：
     ${需求内容}

     === 产出要求 ===
     1. 先生成 prd-demo（docs/prd/prd-demo.md），需求沟通在 prd-demo 中分批完成
     2. 严格遵循自身规则 xfusion-requirement-analyst §七，收敛两个条件缺一不可：
        条件一 — 用户主动确认"需求已完整，生成 PRD"
        条件二 — prd-demo 中所有 open_questions 已 resolved
        ⚠️ 收敛未满足前禁止直接生成正式 PRD
     3. 收敛满足后，基于 prd-demo 沉淀生成正式 PRD（docs/prd/prd.md）：
        - 去除 Q&A 交互历史，保留最终结论
        - 包含：产品概述 / 功能详述 / 非功能需求 / 原型
     4. 前端原型（涉及前端界面时必出）：
        - docs/prototypes/<名称>.html，单文件可交互，mock数据

     === 完成标准 ===
     1. 收敛规则已满足，正式 PRD + sub-manifest 已写入
     2. 原型已生成（如有）
     3. 输出"【产品专家完成】"回传

     === 规则 ===
     1. 禁止跳过 prd-demo 直接生成正式 PRD
     2. 完成后要求 PM 协调确认，不得自行锁定")
```

## 多轮迭代（用户反馈修正时）

```
Agent(name="xfusion-product-expert", description="第N轮修改: 基于反馈调整PRD",
     prompt="【PM → 产品专家 手递协议】（第N轮修改）

     === 全部迭代历史 ===
     第1轮 — 产出：docs/prd/xxx.md（初始版本）
       → BA 反馈：[具体反馈内容]
       → 已处理：[修改说明]
     第N-1轮 — ...
     （N-1轮以内逐条列出，超过3轮做摘要）

     第N轮 — 当前最新BA反馈：
       [最新反馈内容]

     === 当前状态 ===
     - PRD 路径：docs/prd/xxx.md（请先 Read 当前版本）
     - 输出文件路径不变：docs/prd/xxx.md（覆盖）

     === 本轮要求 ===
     基于BA反馈修改 PRD，注意不要回退之前已修复的问题")
```

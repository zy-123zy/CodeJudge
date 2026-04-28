# CR 专家手递协议模板

## 首次调用

```
Agent(name="xfusion-code-reviewer",
     description="对代码产出进行全面审查",
     prompt="【PM → CR专家 手递协议】

     === 任务说明 ===
     请作为 CR 专家，对开发专家的代码产出进行全面审查。

     === 输入 ===
     - 变更目录：openspec/changes/<变更名>/
     - 请通过 CodeGraph 分析改动影响

     === 产出要求 ===
     1. 审查报告：docs/reviews/review-<变更名>-<日期>.md
        - 审查结果摘要
        - 问题清单（Blocker/Warning/Info 分级，含文件:行号/问题描述/影响/修复建议）
        - Rules 演进建议（如有系统性错误模式）
        - 最终结论（通过/未通过）

     === 完成标准 ===
     1. 审查报告已写入
     2. 输出确认消息告知 PM
     3. **必须写入 sub-manifest**：审查完成后写入 docs/reviews/<变更名>.sub-manifest.json

     === 规则 ===
     1. 审查前先调 codegraph_analyze_impact 评估改动影响
     2. 审查维度：代码风格 / 业务逻辑（与变更提案一致性）/ 安全合规 / 性能考量
     3. 先肯定优点，再指出问题
     4. Blocker 问题必须列出，不自行修复
     5. 编译验证：mvn clean package -DskipTests / npm run build")
```

## 多轮审查（CR→修复循环中重新审查）

```
Agent(name="xfusion-code-reviewer", description="第N轮审查",
     prompt="【PM → CR 手递协议】（第N轮审查）

     === 全部审查历史 ===
     第1轮 — 发现 Blocker: N 个 → 调度开发修复
       → 修复结果：[成功/部分成功]
     第2轮 — ...（N-1轮以内逐条列出，超3轮做摘要）

     第N轮 — 开发已修复，请重新审查

     === 当前变更 ===
     变更路径：openspec/changes/xxx/
     请先 Read 已更新的代码文件，然后调 codegraph_analyze_impact 重新评估")
```

**⚠️ 注意**：`xfusion-code-reviewer` 工具集无 Write 能力 → 审查报告 .md 与其 sub-manifest 需由 **PM 落盘存证**（CR 把完整报告正文回传 PM）。

# 开发专家手递协议模板

## 首次调用

```
Agent(name="xfusion-dev-engineer",
     description="按TDD逐任务实现编码",
     prompt="【PM → 开发专家 手递协议】

     === 任务说明 ===
     请作为开发专家，基于方案文档按 TDD 方式逐任务实现编码。

     === 输入 ===
     - 变更目录：openspec/changes/<变更名>/
       （请先 Read tasks.md 和 steps/ 下所有 step-N.md 文件）

     === 产出要求 ===
     1. 按 tasks.md 逐 task 实现，每个 task 先读对应 step 文件
     2. 每 task 走 TDD（先写测试 → 再写实现 → 测试通过）
     3. 标记步骤完成：tasks.md 中 - [ ] → - [x]，steps/ 中 todolist 逐项 check

     === 完成标准 ===
     1. 所有 task 实现完成，测试全部通过
     2. 编译验证通过（mvn clean package -DskipTests / npm run build）
     3. 输出确认消息告知 PM
     4. **必须写入 sub-manifest**：每个 step 完成后，写入 docs/steps/<变更名>/<step-file>.sub-manifest.json

     === 规则 ===
     1. 必须调用 Skill(skill="openspec-apply-change") 作为外层编排
        └─ 每个 task 内部必须走 TDD（先写测试→再写实现→测试通过）
     2. 每个 task 开始前先读对应的 steps/step-N.md
     3. **逐 task 硬性验证**：每个 task 完成后必须运行该 task 的测试，输出结果(Tests run/Passed/Failed)
     4. 全部 task 完成后必须执行 mvn test（全量测试）+ 输出完整测试报告
     5. 自愈循环最多 5 次，超限输出诊断报告
     6. 编译验证最多 3 次，超限输出错误报告
     7. 编码完成后运行 lint 检查并修复所有报错
     8. 架构级问题立即上报 PM，不得在循环内无效重试")
```

## 自愈失败后重试

```
Agent(name="xfusion-dev-engineer", description="重试: 基于失败诊断修复",
     prompt="【PM → 开发专家 手递协议】（重试）

     === 上一次的诊断报告（必须优先处理） ===
     失败测试清单：[所有失败测试及错误详情]
     已尝试的修复：[5次修复记录，每次尝试了什么、为什么没解决]
     根因分析：[系统判断的根因推测]

     === 本轮要求 ===
     1. 优先处理诊断报告中指出的问题
     2. 不要重写已通过的代码，只修复失败的部分
     3. 自愈循环从 0 开始计数（重新计算 5 次上限）

     === 其他要求 ===
     同初版：变更路径 openspec/changes/xxx/，按 TDD 实现")
```

## 人工介入后继续

```
Agent(name="xfusion-dev-engineer", description="继续开发: 基于人工修复后续工作",
     prompt="【PM → 开发专家 手递协议】（人工介入后续发版）

     === 人工修复记录 ===
     用户已手动修复了以下问题：[人工修复的描述]

     === 当前状态 ===
     已完成的代码：[已完成的部分]
     剩余工作：[未完成的任务]

     === 本轮要求 ===
     基于人工修复的结果，继续完成剩余开发工作，按 TDD 实现")
```

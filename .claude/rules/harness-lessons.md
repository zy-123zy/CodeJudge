---
paths: "**/*"
---
# Harness 经验教训库

> 只记录可复用的系统级模式。一次性偏好/特定需求决策不存入此处。

## 开发阶段

- [2026-07-27] oj-platform 项目：Controller 不可直接暴露 Entity 作为 @RequestBody（客户端可注入 isDeleted/passCount 等敏感字段），必须通过 DTO 隔离。
- [2026-07-27] oj-platform 项目：原子计数器必须使用 SQL `UPDATE SET count=count+1`，禁止 select+set+updateById 的 read-modify-write 模式。
- [2026-07-27] oj-platform 项目：Feign 调用无法获取分页 total 时，应通过尾页检测（size<pageSize）精确计算而非传递错误值。

## 架构阶段

- [2026-07-27] oj-platform 项目（36 steps/6 batches）：判题安全需逐项 Checklist 验证（ReadonlyRootfs/nobody/无网络/CPU限制/内存限制），Code Review 时必须逐项打勾。
- [2026-07-27] oj-platform 项目（36 steps/6 batches）：Docker Compose 所有密码必须 .env 外部化 + .gitignore .env，禁止硬编码凭据提交 Git。

## 流程阶段

- [2026-06-26] DEV 单次任务过长：ARCH 增加 Step 6.5 依赖分批(step>30 触发)，PM 增加批次循环(DEV-CR-Fix 逐批闭环)。
- [2026-06-26] 批次间禁止实现级依赖：后续批次仅依赖前批接口/Entity/Model，否则 TDD 无法独立执行。
- [2026-06-26] BA 交互过早终止：取消轮次上限、单批问题扩展至 3-20、新增 Step 2.4 强制等用户确认。PRD 固化条件加用户主动确认。

<!-- PM 归档时按 [日期] 格式追加 -->

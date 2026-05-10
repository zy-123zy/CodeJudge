# 搜索功能 能力规格

## ADDED Requirements

### Requirement: 题目全文搜索
系统 SHALL 支持对题目标题和描述进行全文搜索；SHALL 使用 IK 分词器支持中文分词；搜索结果 SHALL 高亮显示匹配关键词。

#### Scenario: 关键词搜索
- **WHEN** 用户输入"动态规划"点击搜索
- **THEN** ES 返回题目标题或描述中包含"动态规划"的结果，匹配词高亮显示，按相关性排序

#### Scenario: 无匹配结果
- **WHEN** 搜索关键词无任何题目匹配
- **THEN** 返回空列表，提示"未找到相关题目"

#### Scenario: 搜索结果分页
- **WHEN** 搜索结果超过 20 条
- **THEN** 返回第一页（20 条），总量由 ES 聚合告知

### Requirement: 高级筛选
搜索 SHALL 支持组合筛选条件：难度（简单/中等/困难）、算法标签（多选）、来源标签、通过率区间（如 50%-80%）。

#### Scenario: 组合搜索+筛选
- **WHEN** 用户搜索"排序"且选择难度"中等"、标签"数组"
- **THEN** ES 执行 Bool Query（must 搜索词 + filter 难度 + filter 标签），返回精确匹配结果

#### Scenario: 按通过率区间筛选
- **WHEN** 用户设置通过率区间 30%-60%
- **THEN** 仅返回通过率在该区间的题目

### Requirement: 搜索建议
搜索输入框 SHALL 支持自动补全建议（ES Completion Suggester），根据用户输入前缀推荐题目标题。

#### Scenario: 输入前缀触发补全
- **WHEN** 用户在搜索框输入"两数之"
- **THEN** 下拉显示补全建议如"两数之和""两数之差"等

#### Scenario: 无补全建议
- **WHEN** 输入前缀无匹配标题
- **THEN** 不显示下拉，允许用户继续输入完整搜索词

### Requirement: 题单搜索
系统 SHALL 支持搜索题单名称和描述。

#### Scenario: 搜索题单
- **WHEN** 用户输入题单名称关键词
- **THEN** ES 返回匹配的题单列表（名称、封面、题目数），支持高亮

### Requirement: 热度排序
搜索结果 SHALL 支持按相关性（_score）、通过人数（pass_count）、提交人数（submit_count）三种排序方式。

#### Scenario: 按热度排序
- **WHEN** 用户选择按"通过人数"排序
- **THEN** 搜索结果按 `pass_count` 降序展示

### Requirement: MQ 数据同步
题目/题单 SHALL 在变更时通过 RabbitMQ 异步同步到 ES；同步 SHALL 保证最终一致性（延迟 < 3s）。

#### Scenario: 新题目同步到ES
- **WHEN** 管理员创建题目并发送 MQ 消息 `es.sync.problem.create`
- **THEN** Consumer 消费消息，将题目数据写入 ES `problem` 索引，搜索立即可查到

#### Scenario: 同步失败死信重试
- **WHEN** ES 不可达导致 Consumer 消费失败
- **THEN** 消息进入死信队列，ES 恢复后通过死信队列重新消费或定时任务对账修复

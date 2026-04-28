# 排行榜 能力规格

## ADDED Requirements

### Requirement: 全站通过榜
系统 SHALL 维护全站用户通过题目总数的排行榜；SHALL 使用 Redis Sorted Set（key: `leaderboard:all`），member 为用户 ID，score 为通过题目数；SHALL 按通过数降序排列。

#### Scenario: 查看全站排行榜
- **WHEN** 用户请求排行榜页面
- **THEN** 返回 Top 100 排名列表（用户名、通过数、排名），用户自己的排名高亮

#### Scenario: 用户通过新题后排名更新
- **WHEN** 用户提交判题结果为 AC（首次通过该题）
- **THEN** `ZADD leaderboard:all <newScore> <userId>` 原子更新 Redis，score +1

#### Scenario: 无通过记录用户不显示
- **WHEN** 某用户从未通过任何题目（score=0）
- **THEN** 该用户不出现在排行榜中

### Requirement: 周榜
系统 SHALL 维护本周（周一 00:00 至周日 23:59）通过题目数的排行榜。

#### Scenario: 查看周榜
- **WHEN** 用户选择"本周"Tab
- **THEN** 返回本周通过题目数排名（key: `leaderboard:week:<weekId>`）

#### Scenario: 周日自动归档
- **WHEN** 每周日 23:59
- **THEN** xxl-job 定时任务将本周周榜数据持久化到 MySQL 的 `leaderboard_record` 表，随后重置周榜 Redis key

### Requirement: 月榜
系统 SHALL 维护当月通过题目数的排行榜；行为与周榜类似，按月周期。

#### Scenario: 查看月榜
- **WHEN** 用户选择"本月"Tab
- **THEN** 返回当月通过题目数排名（key: `leaderboard:month:<monthId>`）

### Requirement: 题单进度榜
系统 SHALL 支持单个题单内的完成进度排名（按已通过该题单内题目数排序）。

#### Scenario: 查看题单排行榜
- **WHEN** 用户点击题单详情页的"排行榜"Tab
- **THEN** 返回该题单内通过题目数排名（key: `leaderboard:problem-list:<listId>`）

### Requirement: 缓存策略
排行榜数据 SHALL 实时存储在 Redis Sorted Set 中；SHALL 通过 xxl-job 定时任务（每小时）增量持久化到 MySQL；系统启动时 SHALL 从 MySQL 恢复排行榜数据到 Redis（防止缓存丢失）。

#### Scenario: 定时持久化
- **WHEN** xxl-job 每小时执行一次排行榜持久化任务
- **THEN** 全站榜/周榜/月榜的 Top-N 数据写入 MySQL `leaderboard_record` 表（存在则更新）

#### Scenario: 服务重启恢复
- **WHEN** Redis 启动后排行榜数据为空
- **THEN** 系统从 MySQL `leaderboard_record` 表加载最新快照恢复到 Redis

### Requirement: 个人排名查询
系统 SHALL 支持查询任意用户在全站榜/周榜/月榜中的排名和分数。

#### Scenario: 查询个人排名
- **WHEN** 请求某用户的排名信息
- **THEN** 返回用户的排名、通过数、击败百分比（如"击败了 85% 的用户"）

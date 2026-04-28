# 题单系统 能力规格

## ADDED Requirements

### Requirement: 题单 CRUD
管理员 SHALL 能创建、编辑、删除题单；题单字段 SHALL 包含：名称、封面图（OSS 上传）、描述、类型（专题训练/面试高频/秋招冲刺/每日一题）、题目列表（排序可调）。

#### Scenario: 创建题单
- **WHEN** 管理员提交名称、描述、类型、封面图、题目 ID 列表及顺序
- **THEN** 题单创建成功，`problem_list` 表写入一条，`problem_list_item` 写入多行（含序号）

#### Scenario: 调整题目顺序
- **WHEN** 管理员调整题单中题目顺序（拖拽或修改序号）
- **THEN** `problem_list_item.sort_order` 更新，题单详情按新顺序展示

#### Scenario: 删除题单
- **WHEN** 管理员删除题单
- **THEN** 题单标记删除，关联的 `problem_list_item` 也标记删除；触发 ES 同步删除消息

### Requirement: 题单类型
题单 SHALL 分为四种类型：专题训练（topic）、面试高频（interview）、秋招冲刺（sprint）、每日一题（daily）。

#### Scenario: 按类型浏览题单
- **WHEN** 用户在题单列表页选择"面试高频"Tab
- **THEN** 仅返回类型为 `interview` 的题单

#### Scenario: 每日一题自动更新
- **WHEN** 每日一题类型题单存在
- **THEN** 管理员可手动或通过定时任务更换展示题目

### Requirement: 题单浏览
前台 SHALL 展示题单列表：卡片流（封面 + 名称 + 题目数 + 完成人数）；支持按类型 Tab 切换、按热度（完成人数）/更新时间排序。

#### Scenario: 首页推荐题单
- **WHEN** 用户访问首页
- **THEN** 展示若干推荐题单（热门前 N 个，从 Redis 缓存读取）

#### Scenario: 分页浏览题单
- **WHEN** 用户翻页或点击"加载更多"
- **THEN** 返回下一页题单卡片数据

### Requirement: 题单详情
题单详情页 SHALL 展示题单内题目列表表格（题目标题、难度、通过率、当前用户完成状态 "已完成/未完成"）、整体进度条（已通过数/总题数）。

#### Scenario: 已登录用户查看进度
- **WHEN** 已登录用户查看题单详情
- **THEN** 每道题标记该用户是否 AC，顶部进度条显示通过百分比

#### Scenario: 未登录用户查看题单
- **WHEN** 未登录用户查看题单详情
- **THEN** 题目列表无完成状态标记，不显示进度条

### Requirement: 收藏题单
用户 SHALL 能收藏题单；个人中心 SHALL 展示收藏列表。

#### Scenario: 收藏题单
- **WHEN** 用户点击题单详情页的"收藏"按钮
- **THEN** 收藏关系写入数据库，按钮变为"已收藏"

#### Scenario: 取消收藏
- **WHEN** 用户再次点击"已收藏"按钮
- **THEN** 收藏关系删除，按钮恢复"收藏"

### Requirement: 题单缓存
热门题单及其基础数据 SHALL 缓存到 Redis（`problem-list:hot:<type>`），减少 MySQL 查询；题目完成状态 SHALL 缓存到 Redis（`problem-list:progress:<listId>:<userId>`）。

#### Scenario: Redis 缓存命中
- **WHEN** 用户请求热门题单列表且 Redis 缓存未过期
- **THEN** 直接从 Redis 返回数据，响应时间 < 20ms

#### Scenario: 缓存过期回源
- **WHEN** Redis 缓存 key 不存在或已过期
- **THEN** 从 MySQL 查询并回填 Redis，设置合理过期时间（如 5min）

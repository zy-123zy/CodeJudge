# 用户系统 能力规格

## ADDED Requirements

### Requirement: 用户注册
系统 SHALL 允许用户通过账号（用户名）+ 密码注册；密码 SHALL 使用 BCrypt 加密存储；用户名 SHALL 全局唯一。

#### Scenario: 正常注册
- **WHEN** 用户提交唯一用户名 + 符合强度要求的密码（6-20 位字母数字）
- **THEN** 系统创建用户账户，返回注册成功，自动分配普通用户角色

#### Scenario: 重复用户名注册
- **WHEN** 用户提交已存在的用户名
- **THEN** 返回错误 `code=400`，提示"用户名已存在"

#### Scenario: 密码格式不符合要求
- **WHEN** 用户提交密码长度不足 6 位或纯数字
- **THEN** 返回错误提示密码格式要求，注册失败

### Requirement: 用户登录
系统 SHALL 通过用户名 + 密码验证登录；验证通过后生成 JWT Token（包含 userId、role、过期时间）；登录态 SHALL 缓存到 Redis（key: `session:<userId>`，过期时间与 JWT 一致）。

#### Scenario: 正常登录
- **WHEN** 用户提交正确用户名和密码
- **THEN** 返回 JWT Token（有效期 24h）、用户基本信息，Redis 写入会话缓存

#### Scenario: 密码错误
- **WHEN** 用户提交正确用户名但错误密码
- **THEN** 返回 `code=401`，提示"用户名或密码错误"

#### Scenario: 用户不存在
- **WHEN** 用户提交不存在的用户名
- **THEN** 返回 `code=401`，提示"用户名或密码错误"（不暴露用户是否存在）

### Requirement: 用户登出
系统 SHALL 支持用户主动登出，清除 Redis 会话缓存，使 Token 失效。

#### Scenario: 正常登出
- **WHEN** 已登录用户调用登出接口
- **THEN** Redis 中的 session 缓存被删除，当前 Token 不能再通过鉴权过滤器

### Requirement: 个人信息查看与编辑
系统 SHALL 支持用户查看和编辑个人信息：昵称、头像（OSS 上传）、学校、个人简介。

#### Scenario: 查看个人信息
- **WHEN** 用户请求个人中心
- **THEN** 返回用户名、昵称、头像 URL、学校、简介、注册时间、通过题目数、提交数、通过率

#### Scenario: 编辑个人信息
- **WHEN** 用户修改昵称、学校、简介并提交
- **THEN** 信息更新到数据库，返回更新后的用户信息

#### Scenario: 上传头像
- **WHEN** 用户上传头像图片（jpg/png/webp，<=2MB）
- **THEN** 图片上传到 OSS，头像 URL 更新到用户记录

### Requirement: 查看做题记录
系统 SHALL 支持用户查看历史提交记录，支持按题目 ID、判题状态（AC/WA/TLE 等）筛选。

#### Scenario: 查看全部提交记录
- **WHEN** 用户请求做题记录列表（分页，默认按提交时间倒序）
- **THEN** 返回提交列表，每条记录包含题目标题、提交语言、判题状态、用时、内存、提交时间

#### Scenario: 按状态筛选
- **WHEN** 用户筛选 AC 状态的提交记录
- **THEN** 仅返回判题结果为 AC 的提交记录

### Requirement: 刷题统计
系统 SHALL 统计用户做题数据：通过题目数、提交总数、通过率、各语言使用次数。

#### Scenario: 查看个人统计
- **WHEN** 用户请求个人统计页面
- **THEN** 返回通过题数、总提交数、AC 率、各难度题目分布、近 30 天提交趋势（从 Redis 缓存读取，缓存未命中查 MySQL 后回填）

### Requirement: 管理员管理用户
管理员 SHALL 能查看用户列表（分页）、禁用/启用用户。

#### Scenario: 管理员查看用户列表
- **WHEN** 管理员请求用户列表（支持按用户名搜索）
- **THEN** 返回分页用户列表，包含用户名、角色、注册时间、状态

#### Scenario: 管理员禁用用户
- **WHEN** 管理员将某用户状态设为"禁用"
- **THEN** 该用户无法登录（登录时校验用户状态），已登录会话被清除

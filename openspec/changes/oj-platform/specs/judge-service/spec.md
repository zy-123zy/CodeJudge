# 判题服务 能力规格

## ADDED Requirements

### Requirement: 代码提交
用户 SHALL 能在题目详情页选择编程语言（Java / C++ / Python3）、编写代码后提交；系统 SHALL 将提交信息（题目 ID、用户 ID、语言、代码内容、提交时间）持久化并发送到 RabbitMQ 判题队列。

#### Scenario: 正常提交代码
- **WHEN** 用户选择 Java、粘贴代码并点击提交
- **THEN** 系统保存提交记录（status=pending），发送判题消息到 RabbitMQ，返回提交 ID

#### Scenario: 同一用户并发提交限制
- **WHEN** 同一用户已有判题中的提交未完成（status=pending 或 running）
- **THEN** 拒绝新提交，返回提示"有判题任务正在进行中，请等待完成后再提交"

#### Scenario: 空代码提交
- **WHEN** 用户提交空代码
- **THEN** 返回 `code=400`，提示"代码不能为空"

### Requirement: MQ 异步判题
oj-judge 服务 SHALL 消费判题队列消息；接收到消息后 SHALL 更新提交状态为 `running`；SHALL 调用 docker-java 创建临时 Docker 容器编译并执行用户代码。

#### Scenario: 正常消费并执行判题
- **WHEN** oj-judge 消费到判题消息
- **THEN** 创建 Docker 容器，挂载代码文件和测试用例，编译执行，收集执行结果和资源消耗

#### Scenario: MQ 消息持久化重试
- **WHEN** oj-judge 服务暂时不可用
- **THEN** 消息在 RabbitMQ 中持久化保留，服务恢复后继续消费；不会丢失判题任务

### Requirement: Docker 沙箱执行
Docker 沙箱 SHALL 限制用户代码执行的 CPU（1 核）、内存（256MB 可配）、执行时间（2s 默认可配）；SHALL 禁用网络访问和宿主机文件系统写权限；SHALL 以非 root 用户运行。

#### Scenario: 正常执行
- **WHEN** 用户代码在时间和内存限制内正确运行
- **THEN** 容器正常退出，返回 stdout 输出和实际耗时、内存使用

#### Scenario: 执行超时
- **WHEN** 用户代码运行时间超过题目限制（如 2s）
- **THEN** Docker 容器被强制终止（SIGKILL），判题结果为 TLE

#### Scenario: 内存超限
- **WHEN** 用户代码使用内存超过题目限制（如 256MB）
- **THEN** Docker 容器被 OOM Killer 终止或触发内存 cgroup 限制，判题结果为 MLE

#### Scenario: 编译失败
- **WHEN** 用户代码有语法错误无法编译（Java javac 编译失败 / C++ g++ 编译失败）
- **THEN** 判题结果为 CE，返回编译错误信息

### Requirement: 判题结果分类
判题结果 SHALL 分为以下六类：AC（通过）、WA（答案错误）、TLE（超时）、MLE（内存超限）、RE（运行错误）、CE（编译错误）；SHALL 返回首个失败用例的详细信息。

#### Scenario: 所有测试用例通过 → AC
- **WHEN** 所有测试用例的 stdout 与预期输出完全匹配
- **THEN** 判题结果为 AC，返回总用例数/通过用例数/总耗时/最大内存

#### Scenario: 某个用例输出不匹配 → WA
- **WHEN** 第 N 个测试用例的 stdout 与预期输出不一致
- **THEN** 判题结果为 WA，返回第 N 个用例的输入/预期输出/实际输出

#### Scenario: 代码运行时异常 → RE
- **WHEN** 用户代码抛出未捕获异常（如 NullPointerException / Segmentation Fault）
- **THEN** 判题结果为 RE，返回错误堆栈信息

### Requirement: WebSocket 结果推送
判题完成后，oj-judge 服务 SHALL 通过 WebSocket 将判题结果实时推送到前端；前端 SHALL 无需刷新即可看到判题状态变化（pending → running → AC/WA/TLE/...）。

#### Scenario: 实时推送判题结果
- **WHEN** Docker 沙箱执行完成，判题结果写入数据库
- **THEN** WebSocket 推送判题结果（提交 ID、状态、通过用例数/总用例数、耗时、内存）到前端

#### Scenario: 前端连接断开重连
- **WHEN** WebSocket 连接意外断开
- **THEN** 前端自动重连，重连成功后刷新当前提交状态（通过查询接口获取最新状态）

### Requirement: 判题进度查询
用户 SHALL 能通过提交 ID 查询判题进度和结果。

#### Scenario: 查询判题中提交
- **WHEN** 用户查询状态为 `pending` 或 `running` 的提交
- **THEN** 返回当前状态和排队位置

#### Scenario: 查询已完成提交
- **WHEN** 用户查询已完成的提交
- **THEN** 返回完整判题结果（状态/通过用例数/耗时/内存/错误信息）

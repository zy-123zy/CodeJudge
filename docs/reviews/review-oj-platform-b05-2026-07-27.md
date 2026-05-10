---
harness:
  doc_id: "docs/reviews/review-oj-platform-b05-2026-07-27"
  status: "fixed"
  version: 2
  task_id: "B05"
  review_seq: 2
  review_status: "fixed"

  reviewed_files:
    - path: "oj-modules/oj-system/src/main/java/com/example/system/controller/LeaderboardController.java"
      lines_added: 75
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/service/LeaderboardService.java"
      lines_added: 41
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/service/impl/LeaderboardServiceImpl.java"
      lines_added: 184
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/test/java/com/example/system/service/impl/LeaderboardServiceImplTest.java"
      lines_added: 214
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-judge/src/main/java/com/example/judge/controller/SubmitController.java"
      lines_added: 142
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-judge/src/main/java/com/example/judge/entity/Submission.java"
      lines_added: 66
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-judge/src/main/java/com/example/judge/mapper/SubmissionMapper.java"
      lines_added: 44
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-judge/src/main/java/com/example/judge/mq/JudgeConsumer.java"
      lines_added: 211
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-judge/src/main/java/com/example/judge/service/JudgeService.java"
      lines_added: 22
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-judge/src/main/java/com/example/judge/service/impl/JudgeServiceImpl.java"
      lines_added: 184
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-judge/src/main/java/com/example/judge/config/JudgeConfig.java"
      lines_added: 47
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-judge/src/main/java/com/example/judge/controller/WebSocketController.java"
      lines_added: 68
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-judge/src/main/java/com/example/judge/sandbox/DockerSandbox.java"
      lines_added: 362
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-judge/src/main/java/com/example/judge/sandbox/JavaSandbox.java"
      lines_added: 38
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-judge/src/main/java/com/example/judge/sandbox/CppSandbox.java"
      lines_added: 38
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-judge/src/main/java/com/example/judge/sandbox/PythonSandbox.java"
      lines_added: 42
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-judge/src/main/java/com/example/judge/ws/WebSocketConfig.java"
      lines_added: 24
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-judge/src/main/java/com/example/judge/ws/JudgeWebSocketHandler.java"
      lines_added: 169
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-job/src/main/java/com/example/job/config/XxlJobConfig.java"
      lines_added: 49
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-job/src/main/java/com/example/job/handler/LeaderboardPersistHandler.java"
      lines_added: 163
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-job/src/main/java/com/example/job/handler/LeaderboardResetHandler.java"
      lines_added: 144
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-job/src/main/java/com/example/job/handler/EsReconciliationHandler.java"
      lines_added: 150
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-judge/src/test/java/com/example/judge/controller/SubmitControllerTest.java"
      lines_added: 180
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-judge/src/test/java/com/example/judge/mq/JudgeConsumerAcTriggerTest.java"
      lines_added: 130
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-judge/src/test/java/com/example/judge/service/impl/JudgeServiceImplTest.java"
      lines_added: 160
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-judge/src/test/java/com/example/judge/sandbox/DockerSandboxTest.java"
      lines_added: 89
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-judge/src/test/java/com/example/judge/ws/JudgeWebSocketHandlerTest.java"
      lines_added: 140
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-job/src/test/java/com/example/job/handler/LeaderboardPersistHandlerTest.java"
      lines_added: 130
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-job/src/test/java/com/example/job/handler/LeaderboardResetHandlerTest.java"
      lines_added: 120
      lines_deleted: 0
      status: "reviewed"

  issues:
    - id: "ISSUE-B05-001"
      file: "oj-modules/oj-judge/src/main/java/com/example/judge/sandbox/DockerSandbox.java"
      line: 304
      severity: "critical"
      category: "logic"
      description: "DockerSandbox.readFileFromContainer() 始终返回空字符串 \"\"：docker-java 的 copyArchiveFromContainerCmd.exec() 返回 tar InputStream，代码仅调用了 exec() 但未从 InputStream 读取 tar 流并解压获取文件内容。导致 buildTimeoutCommand 中通过 > /judge/output.txt 收集的标准输出全部丢失，所有用户代码的 actualOutput 恒为空字符串，仅当预期输出也为空字符串时判为 AC，其他所有用例被判 WA。判题系统核心功能完全不可用。"
      suggestion: "实现 tar 流解析：((TarArchiveInputStream) new TarArchiveInputStream(copyArchiveFromContainerCmd.exec())) → getNextTarEntry() → 读取 entry 内容；或使用 docker logs 方式：logContainerCmd 已创建但未使用，改为读取 stdout/stderr 帧。"
      status: "fixed"
      found_in_round: 1
      fixed_in_round: 2
      fixed_in_commit: ""
      fixed_by: "DEV"
      reviewer_confirmed: true
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-B05-002"
      file: "oj-modules/oj-judge/src/main/java/com/example/judge/mq/JudgeConsumer.java"
      line: 87
      severity: "critical"
      category: "logic"
      description: "MQ 重试计数器 x-retry-count 永远不会递增：SubmitController 发送消息时未设置该 header（默认 null）；JudgeConsumer NACK requeue=true 时 RabbitMQ 将消息放回队列头部但不修改任何 header。因此 currentRetry 始终为 0，永远达不到 MAX_RETRY_COUNT=3，消息将在 30 分钟 TTL 内无限循环重试，直到 TTL 过期进入 DLX。与 step TODO 要求的\"最大重试次数 3 次检查 x-retry-count header\"严重不符。"
      suggestion: "方案一：NACK 不 requeue（requeue=false），改为重新 publish 一条新消息到原队列并设置递增的 x-retry-count header。方案二：读取 RabbitMQ 自动设置的消息属性（deliveryCount 或 x-death header），基于此判断重试次数。方案三：使用 Spring Retry + @Retryable 注解代替手动重试逻辑。"
      status: "fixed"
      found_in_round: 1
      fixed_in_round: 2
      fixed_in_commit: ""
      fixed_by: "DEV"
      reviewer_confirmed: true
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-B05-003"
      file: "oj-modules/oj-judge/src/main/java/com/example/judge/ws/JudgeWebSocketHandler.java"
      line: 61
      severity: "critical"
      category: "security"
      description: "WebSocket 鉴权仅验证 JWT token 有效，未校验连接用户是否是该 submission 的提交者。任意已登录用户 A 连接到 /ws/judge/{用户B的submissionId}，只要 A 持有有效 JWT（不一定是 B 的 JWT），就能接收 B 的判题结果（含代码输出、错误信息）。这是信息泄露漏洞。step TODO 要求\"接收 token 查询参数验证 JWT\"，但未明确要求归属校验，然而安全设计上这是必要的。"
      suggestion: "在 afterConnectionEstablished 中：1) 从 token 解析 userId（JwtUtil.getUserId(token)）；2) 通过 submissionMapper.selectById(submissionId) 查询该提交的 userId；3) 比对确认当前用户是该提交的拥有者，否则 close(CloseStatus.POLICY_VIOLATION)。"
      status: "fixed"
      found_in_round: 1
      fixed_in_round: 2
      fixed_in_commit: ""
      fixed_by: "DEV"
      reviewer_confirmed: true
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-B05-004"
      file: "oj-modules/oj-judge/src/main/java/com/example/judge/sandbox/DockerSandbox.java"
      line: 197
      severity: "high"
      category: "security"
      description: "DockerSandbox.runInDocker() 中 withReadonlyRootfs(false) 与 step TODO 明确要求的 withReadonlyRootfs(true) 相悖。容器根文件系统可写意味着用户代码可通过 bind mount 向宿主机临时目录写入任意文件（恶意脚本、大文件耗尽磁盘），同时容器内可修改 /etc、/tmp 等系统路径。虽然以 nobody 用户运行且禁用了网络，但增加了攻击面。"
      suggestion: "改为 withReadonlyRootfs(true)，同时对 bind mount 的 Volume 设置只读模式（如果 output/error 文件通过 docker cp 收集而非写入挂载卷），或仅挂载特定的 input.txt 为只读。编译和执行步骤的输出重定向应使用容器内 tmpfs 而非挂载卷。"
      status: "fixed"
      found_in_round: 1
      fixed_in_round: 2
      fixed_in_commit: ""
      fixed_by: "DEV"
      reviewer_confirmed: true
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-B05-005"
      file: "oj-modules/oj-judge/src/main/java/com/example/judge/sandbox/JavaSandbox.java"
      line: 26
      severity: "high"
      category: "logic"
      description: "JavaSandbox 硬编码 -Xmx256m（第 26 行），PythonSandbox 硬编码 resource.setrlimit(RLIMIT_AS, 256*1024*1024)（第 29 行）。两者均忽略问题配置的 memoryLimit 参数。无论题目设置 64MB 还是 1GB 内存限制，Java/Python 的沙箱始终使用 256MB。CppSandbox 无内存限制（由 Docker 容器级限制兜底），三者行为不一致。"
      suggestion: "修改 Sandbox 的 execute() 签名传入 memoryLimit，在 JavaSandbox 中构建 -Xmx{memoryLimitKb/1024}m，在 PythonSandbox 中使用 memoryLimit 动态计算 setrlimit。三个 Sandbox 统一由 Docker 容器 HostConfig.withMemory() 做硬限制 + 语言级软限制（确保 OOM 时不直接杀死容器而是 graceful 处理）。"
      status: "fixed"
      found_in_round: 1
      fixed_in_round: 2
      fixed_in_commit: ""
      fixed_by: "DEV"
      reviewer_confirmed: true
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-B05-006"
      file: "oj-modules/oj-judge/src/main/java/com/example/judge/mq/JudgeConsumer.java"
      line: 77
      severity: "high"
      category: "logic"
      description: "JudgeConsumer 在手动 ACK（第 77 行）之后才调用 onJudgeComplete（第 80 行），而 onJudgeComplete 包含 WebSocket 推送、MQ 结果通知、排行榜 ZINCRBY 更新。若 onJudgeComplete 中任何一步抛出 RuntimeException（WebSocket 序列化失败、Redis 连接断开等），消息已被 ACK 无法重新投递，但排行榜更新可能部分成功（全站榜+1 但周榜失败），造成数据不一致。且在 catch 块中对已 ACK 的消息执行 NACK 是无效操作。"
      suggestion: "将 try 块范围缩小：仅 judgeService.judge() + ACK 在 try 块内；onJudgeComplete 移到 try 块外独立 try-catch，每个子步骤（排行榜/WS/MQ）各自 catch 异常不互相影响。如果排行榜更新失败，至少应记录到 error 日志并触发告警以便人工修复。"
      status: "fixed"
      found_in_round: 1
      fixed_in_round: 2
      fixed_in_commit: ""
      fixed_by: "DEV"
      reviewer_confirmed: true
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-B05-007"
      file: "oj-modules/oj-judge/src/main/java/com/example/judge/controller/SubmitController.java"
      line: 109
      severity: "high"
      category: "logic"
      description: "SubmitController 先插入 Submission（第 109 行）后发送 MQ（第 124 行），两者不在同一事务中。若 MQ 发送失败（RabbitMQ 连接断开），Submission 已写入 MySQL 且 status=pending，但消息永远不会被消费，提交记录将永远停留在 pending 状态。用户无法区分\"正在判题中\"和\"提交失败\"，也无法重新提交（被 5s 限流拦截）。"
      suggestion: "方案一：使用 @Transactional 包裹 insert + MQ 发送，MQ 发送失败时回滚 DB 操作（需配置 RabbitTemplate 事务模式）。方案二：MQ 发送失败时更新 Submission status='failed' + errorInfo='提交失败，请重试'，让用户明确感知并可重试。方案三：使用本地消息表（outbox pattern），定时扫描 pending 超时的 submission 重新发送 MQ。"
      status: "fixed"
      found_in_round: 1
      fixed_in_round: 2
      fixed_in_commit: ""
      fixed_by: "DEV"
      reviewer_confirmed: true
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-B05-008"
      file: "oj-modules/oj-system/src/main/java/com/example/system/service/impl/LeaderboardServiceImpl.java"
      line: 153
      severity: "medium"
      category: "logic"
      description: "击败百分比计算公式使用 totalCount 作为分母：100 * lowerCount / totalCount。当排行榜有 N 人时（N>1），第 1 名的击败百分比为 100*(N-1)/N（如 N=100 时为 99%），永远达不到 100%。行业标准（LeetCode 等）使用 100*(totalCount-rank)/(totalCount-1)，第 1 名 = 100*(100-1)/(100-1) = 100%。当前实现使第一名也无法显示\"击败 100% 用户\"。"
      suggestion: "将分母从 totalCount 改为 (totalCount - 1)：`double percentage = 100.0 * lowerCount / (totalCount - 1);` 对应修改测试中的期望值。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-B05-009"
      file: "oj-modules/oj-judge/src/main/java/com/example/judge/service/impl/JudgeServiceImpl.java"
      line: 54
      severity: "medium"
      category: "logic"
      description: "JudgeServiceImpl 将 Feign 调用失败（getProblemForJudge 抛异常，第 52 行 catch）、题目不存在（第 61 行）、无测试用例（第 70 行）统一标记为 status='re'（Runtime Error）。're' 在语义上表示用户代码运行时崩溃，但此处是系统级故障（无法获取题目数据）。这种错误应触发 MQ 重试而非返回 RE 结果，否则用户会看到\"Runtime Error\"并以为是自己的代码问题。"
      suggestion: "区分系统错误和用户错误：Feign 调用失败/题目不存在 → 抛出 RuntimeException 让 JudgeConsumer 的 catch 块处理重试；无测试用例 → 标记为 'system_error' 并记录详细日志+告警。在 JudgeConsumer 的 onMessage catch 中更新 Submission status='system_error' 并记录。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-B05-010"
      file: "oj-modules/oj-job/src/main/java/com/example/job/handler/LeaderboardPersistHandler.java"
      line: 61
      severity: "medium"
      category: "logic"
      description: "buildPersistTargets() 仅持久化全站榜、周榜、月榜三种，完全跳过了题单排行榜（leaderboard:problem-list:{listId}）。注释称\"实际生产中可通过 SCAN 匹配\"但未实现。step TODO 明确要求\"ZRANGE leaderboard:problem-list:{id} → UPSERT leaderboard_record\"。这意味着所有题单排行榜的 Redis 数据永远不会落盘，如果 Redis 故障丢失则题单榜数据全部丢失。"
      suggestion: "实现 SCAN 匹配逻辑：`redisTemplate.keys(\"leaderboard:problem-list:*\")` 获取所有题单榜 key，提取 listId 作为 refId，追加到 persistTargets 列表。或用 Set<String> 存所有活跃的题单 ID 作为索引。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-B05-011"
      file: "oj-modules/oj-job/src/main/java/com/example/job/handler/EsReconciliationHandler.java"
      line: 74
      severity: "medium"
      category: "logic"
      description: "ES 对账发现 MySQL 有但 ES 缺失的文档时，仅记录日志（第 75-81 行）而不执行补索引操作。step TODO 明确要求\"ES 缺失则补索引\"。虽然完整同步需要引入 ES 索引写入逻辑，但至少应发送 MQ 消息或调用已有 EsSyncProducer 重新触发索引，而非仅记录日志然后忽略。"
      suggestion: "调用 EsSyncProducer.sendSyncMessage() 对缺失的 problemId 逐一触发 reindex，或复用 EsSyncConsumer 的 handleCreate 逻辑进行补索引（需将其提取为可复用的公共方法）。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-B05-012"
      file: "oj-modules/oj-job/src/main/java/com/example/job/handler/LeaderboardResetHandler.java"
      line: 76
      severity: "medium"
      category: "logic"
      description: "周榜重置时 prevWeekId = oldWeekId - 1（第 78 行），但这在跨年边界不正确。例如 2027 年第 1 周的 weekId=202701，prevWeekId=202700，但实际上一周是 2026 年第 52 周（weekId=202652）。同样 computeWeekId() 在年初第 1 周时，WeekFields.ISO 的 weekBasedYear 可能返回上一年。导致旧周数据无法被清理，周榜 key 泄漏。月榜的 prevMonthId 计算已正确处理了跨年边界（第 111-113 行），周榜应参照此模式。"
      suggestion: "使用 LocalDate.now().minusWeeks(1) 计算上一周的 weekId 而非简单的 oldWeekId-1：`LocalDate prevWeekDate = now.minusWeeks(1); int prevWeekId = prevWeekDate.get(WeekFields.ISO.weekBasedYear()) * 100 + prevWeekDate.get(WeekFields.ISO.weekOfWeekBasedYear());`"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-B05-013"
      file: "oj-modules/oj-job/src/main/java/com/example/job/handler/LeaderboardResetHandler.java"
      line: 67
      severity: "medium"
      category: "logic"
      description: "LeaderboardResetHandler.resetWeekLeaderboard() 和 resetMonthLeaderboard() 中：先调用 persistHandler.execute() 持久化数据，若持久化失败（catch Exception），仅记录日志然后继续删除 Redis key。这导致即使持久化失败，Redis 中的排行榜数据仍被删除——数据永久丢失。删除操作应在确认持久化成功后才执行。"
      suggestion: "将 persistHandler.execute() 的异常重新抛出（或返回 boolean 成功标记），持久化失败时跳过当前周期的删除操作，并在 xxl-job 管控台标记任务失败（XxlJobHelper.handleFail），等待下次执行重试。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-B05-014"
      file: "oj-modules/oj-judge/src/main/java/com/example/judge/mq/JudgeConsumer.java"
      line: 196
      severity: "medium"
      category: "style"
      description: "computeWeekId() 和 computeMonthId() 方法在 JudgeConsumer、LeaderboardServiceImpl、LeaderboardPersistHandler、LeaderboardResetHandler 中完全重复实现（各出现 2 次，共 4 套实现）。任何计算逻辑变更需要修改 4 处，极易遗漏。"
      suggestion: "在 oj-common-core 中创建 WeekMonthUtils 工具类，提供 public static int computeWeekId() / computeMonthId() 方法，所有调用方统一引用。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-B05-015"
      file: "oj-modules/oj-judge/src/main/java/com/example/judge/sandbox/DockerSandbox.java"
      line: 221
      severity: "medium"
      category: "logic"
      description: "runInDocker() 使用 System.currentTimeMillis() 差计算 timeUsed（第 182/220 行），这是墙上时钟时间，包含 Docker 容器创建/启动/拉取镜像等开销，而非实际 CPU 执行时间。一个 100ms 的程序可能被报告为 2000ms。正确做法应使用 docker stats API（已创建 StatsCmd 但未使用）获取容器 CPU 使用量，或使用 timeout 命令的耗时。"
      suggestion: "使用 docker-java StatsCmd 收集容器级别的 CPU 使用统计（precpu_stats / cpu_stats），或在容器内用 time 命令包装执行。墙上时钟仅作为 fallback。"
      status: "medium"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-B05-016"
      file: "oj-modules/oj-job/src/main/java/com/example/job/handler/EsReconciliationHandler.java"
      line: 131
      severity: "low"
      category: "logic"
      description: "getEsProblemIds() 仅处理单页查询（第 131 行，size=500），若 ES 中文档超过 500 条，差异计算仅覆盖首页。虽然日志警告了此限制（第 142 行），但缺少 scroll 游标遍历实现意味着生产环境对账结果不可靠——首页外的多余文档无法被发现和删除。"
      suggestion: "实现 scroll API 分页遍历：SearchResponse.scrollId() → 循环 esClient.scroll(s -> s.scrollId(scrollId).scroll(Time.of(t -> t.time(\"2m\")))) 直到无新结果。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-B05-017"
      file: "oj-modules/oj-judge/src/main/java/com/example/judge/service/impl/JudgeServiceImpl.java"
      line: 134
      severity: "low"
      category: "style"
      description: "WA 状态判定（第 134 行）包含冗余防御条件 `!\"tle\".equals(finalStatus) && !\"mle\".equals(finalStatus) && !\"re\".equals(finalStatus)`。由于 TLE/MLE/RE 在前面已有 break 语句退出循环，不可达的 WA 判定中 finalStatus 不可能为 tle/mle/re，这些条件恒为 true。增加代码阅读负担。"
      suggestion: "简化为 `else if (\"wa\".equals(s))`，或直接 `else { finalStatus = \"wa\"; errorInfo = ...; }` （因为前面的 if-else 已穷举所有状态）。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-B05-018"
      file: "oj-modules/oj-judge/src/main/java/com/example/judge/controller/WebSocketController.java"
      line: 25
      severity: "low"
      category: "style"
      description: "WebSocketController 类名具有误导性——这是一个 REST Controller（@RestController + @RequestMapping(\"/submission\")），提供提交记录查询 API，与 WebSocket 协议无关。WebSocket 的实际实现在 JudgeWebSocketHandler 中。类名容易让维护者误判职责。"
      suggestion: "重命名为 SubmissionController（但已与 SubmitController 冲突），或更精确地命名为 SubmissionQueryController / JudgeResultController。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-B05-019"
      file: "oj-modules/oj-job/src/test/java/com/example/job/handler/EsReconciliationHandlerTest.java"
      line: 0
      severity: "medium"
      category: "scope"
      description: "T009-01 step YAML 的 checkpoint.generated_files 列出了 EsReconciliationHandlerTest.java（TODO-04 测试），但该文件实际不存在。oj-modules/oj-job/src/test/java/com/example/job/handler/ 目录下仅有 LeaderboardPersistHandlerTest.java 和 LeaderboardResetHandlerTest.java。step TODO-04 的单元测试覆盖率要求未满足：ES 对账修复场景（缺失补索引、多余删除、不一致更新、异常处理）全部无测试覆盖。"
      suggestion: "创建 EsReconciliationHandlerTest.java，覆盖：MySQL多ES少（补索引）、MySQL少ES多（删文档）、两者一致、ES客户端未配置跳过、ES查询异常、MySQL查询异常。或若因 ES 依赖太重无法单测，应从 step checkpoint 中移除该文件并标注 ES 测试在集成测试阶段覆盖（T011）。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-B05-020"
      file: "oj-modules/oj-judge/src/main/java/com/example/judge/ws/WebSocketConfig.java"
      line: 22
      severity: "low"
      category: "security"
      description: "WebSocket 配置使用 setAllowedOrigins(\"*\") 允许任意来源的 WebSocket 连接。虽然后续有 JWT 鉴权，但过宽泛的 CORS 增加了 CSRF 攻击面（恶意网站可通过用户的浏览器向 WebSocket 端点发起连接并携带用户 cookie/token）。"
      suggestion: "生产环境应配置具体的允许域名列表（如 setAllowedOrigins(Arrays.asList(\"https://oj.example.com\", \"http://localhost:5173\"))），或从配置文件中注入 allowedOrigins 列表。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

  reopen_chain: []
---
# 审查报告 -- oj-platform B05（T007 排行榜 + T008 判题 + T009 定时任务）

> 审查日期：2026-07-27 | 批次：B05 | 审查轮次：Round 1

## 一、审查概要

| 维度 | 数据 |
|------|------|
| 审查范围 | T007（2 steps）+ T008（4 steps）+ T009（1 step）|
| 审查文件数 | 28 个源码文件 |
| 总代码行数 | ~2900+ 行（含测试）|
| 发现问题 | 20 个 |
| 阻断级 (critical) | 3 个 |
| 高危级 (high) | 4 个 |
| 警告级 (medium) | 9 个 |
| 提示级 (low) | 4 个 |
| Scope 越界 | 0 个 |

## 二、总体评价

代码整体架构清晰：排行榜 Redis ZSet 方案选用正确，判题采用 MQ 异步 + Docker 沙箱隔离是合理架构决策，xxl-job 定时任务划分合理。Redis key 使用 RedisKey 常量、MQ 路由键使用 MqExchange 常量，符合项目规范。测试覆盖了主要正常/异常路径。

**但存在 3 个阻断性缺陷使判题核心链路完全不可用：**

1. **Docker 沙箱输出采集完全无效** -- `readFileFromContainer()` 始终返回空字符串，所有用户代码被判为 WA
2. **MQ 重试计数器从不递增** -- `x-retry-count` header 未设置也从未被修改，3 次重试上限形同虚设
3. **WebSocket 鉴权缺失用户归属校验** -- 任意已登录用户可订阅他人判题结果

此外安全隔离（readonly rootfs=false、内存限制硬编码）、数据可靠性（MQ 发送失败后 orphan submission、持久化失败仍删除数据）等问题也需修复。

## 三、问题分级明细

### 阻断级 (critical) -- 必须修复

| Issue ID | 位置 | 描述 | 影响 |
|----------|------|------|------|
| ISSUE-B05-001 | DockerSandbox:298 | readFileFromContainer() 始终返回 "" | 判题系统核心功能完全不可用，全部输出为空 |
| ISSUE-B05-002 | JudgeConsumer:87 | x-retry-count 永远不会递增 | 30 分钟内无限循环重试，重试次数限制失效 |
| ISSUE-B05-003 | JudgeWebSocketHandler:61 | WS 未校验用户是否为提交者 | 任意已登录用户可窃取他人代码输出 |

### 高危级 (high) -- 建议必须修复

| Issue ID | 位置 | 描述 |
|----------|------|------|
| ISSUE-B05-004 | DockerSandbox:197 | withReadonlyRootfs(false) 违反安全 spec |
| ISSUE-B05-005 | JavaSandbox:26 / PythonSandbox:29 | 内存限制硬编码 256MB，不随题目配置变化 |
| ISSUE-B05-006 | SubmitController:109 | MQ 发送失败后 Submission 永久 pending（无事务回滚）|
| ISSUE-B05-007 | JudgeConsumer:77 | 已 ACK 后 onJudgeComplete 异常导致数据不一致 |

### 警告级 (medium) -- 建议修复

| Issue ID | 位置 | 描述 |
|----------|------|------|
| ISSUE-B05-008 | LeaderboardServiceImpl:153 | 击败百分比分母错误（totalCount 应为 totalCount-1）|
| ISSUE-B05-009 | JudgeServiceImpl:54 | 系统错误（Feign 失败）错误标记为 're'（Runtime Error）|
| ISSUE-B05-010 | LeaderboardPersistHandler:61 | 题单排行榜完全不持久化（缺少 SCAN 实现）|
| ISSUE-B05-011 | EsReconciliationHandler:74 | ES 缺失文档不补索引（仅记日志）|
| ISSUE-B05-012 | LeaderboardResetHandler:76 | 周榜跨年边界计算错误（oldWeekId-1 在年初失效）|
| ISSUE-B05-013 | LeaderboardResetHandler:67 | 持久化失败仍删除 Redis 数据（数据丢失风险）|
| ISSUE-B05-014 | JudgeConsumer:196 | computeWeekId/MonthId 在 4 个类中重复实现 |
| ISSUE-B05-015 | DockerSandbox:221 | timeUsed 使用墙上时钟而非 CPU 时间 |
| ISSUE-B05-019 | EsReconciliationHandlerTest | step checkpoint 列出的测试文件不存在 |

### 提示级 (low) -- 可选优化

| Issue ID | 位置 | 描述 |
|----------|------|------|
| ISSUE-B05-016 | EsReconciliationHandler:131 | ES 对账仅处理首页 500 条（缺少 scroll）|
| ISSUE-B05-017 | JudgeServiceImpl:134 | WA 判定冗余防御条件 |
| ISSUE-B05-018 | WebSocketController:25 | 类名误导（REST Controller 非 WebSocket）|
| ISSUE-B05-020 | WebSocketConfig:22 | CORS setAllowedOrigins("*") 过于宽松 |

## 四、Docker 沙箱安全专项检查

| 检查项 | 结果 | 说明 |
|--------|:--:|------|
| withUser("nobody") | PASS | 非 root 用户运行 |
| withNetworkMode("none") | PASS | 禁用网络 |
| withPrivileged(false) | PASS | 非特权模式 |
| withReadonlyRootfs(true) | **FAIL** | 设置为 false，与 spec 冲突 |
| withCapDrop(CAP_SYS_ADMIN, ...) | **FAIL** | 未显式移除 Capabilities |
| withMemory 动态限制 | **PASS** | HostConfig 正确传入 memoryLimit |
| withCpuCount(1) | PASS | 限制单核 |
| withMemorySwap == withMemory | PASS | 禁止 swap 绕过内存限制 |
| 代码编译超时控制 | PASS | timeout 命令包装 |
| 容器清理 withForce(true) | PASS | finally 块强制删除 |
| 临时目录隔离（per-submission） | PASS | UUID 随机目录名 |
| 输出采集正确性 | **FAIL** | readFileFromContainer 始终返回 "" |
| 内存限制 3 语言一致性 | **FAIL** | Java/Python 硬编码 256MB，C++ 无语言级限制 |

## 五、MQ 重试 + 死信专项检查

| 检查项 | 结果 | 说明 |
|--------|:--:|------|
| judge.queue TTL 30min | PASS | RabbitMqConfig 中设置 |
| DLX + DLQ 声明 | PASS | 交换机+队列+Bind 完整 |
| 重试次数检查 | **FAIL** | x-retry-count header 从未被设置/递增 |
| NACK requeue 语义 | **FAIL** | requeue=true 不修改 header，陷入循环 |
| ACK 时机 | **FAIL** | ACK 在 onJudgeComplete 之前，异常时数据不一致 |
| WS通知队列 | PASS | ws.notify.queue 正确绑定 |

## 六、Redis 原子操作 + 排行榜专项检查

| 检查项 | 结果 | 说明 |
|--------|:--:|------|
| ZINCRBY 原子操作 | PASS | opsForZSet().incrementScore() 原子增 |
| ZREVRANGE Top100 | PASS | reverseRangeWithScores(key, 0, 99) |
| 首次 AC 判断 (countAcceptedExcludingSelf) | PASS | SQL 排除当前提交 ID |
| 击败百分比 ZCOUNT 计算 | **FAIL** | 分母 totalCount 应为 totalCount-1 |
| 周期计算 (weekId/monthId) | **PARTIAL** | weekId 跨年边界有 bug（LeaderboardResetHandler）|
| 题单榜 AC 触发 | PASS | problemListIds 遍历 ZINCRBY |
| 题单榜持久化 | **FAIL** | buildPersistTargets 不包含题单榜 key |
| 周期重置数据安全 | **FAIL** | 持久化失败仍删除 Redis |

## 七、WebSocket 专项检查

| 检查项 | 结果 | 说明 |
|--------|:--:|------|
| JWT token 验证 | PASS | JwtUtil.validateToken() |
| 用户归属校验 | **FAIL** | 未验证 token 用户是 submission 提交者 |
| 心跳 PING/PONG | PASS | handleTextMessage 处理 |
| 连接池管理 (ConcurrentHashMap) | PASS | submissionId → Set<WebSocketSession> |
| 断连清理 | PASS | afterConnectionClosed 清理双向映射 |
| 推送线程安全 | **PARTIAL** | synchronized(session) 有效但非最佳实践 |
| CORS 配置 | **FAIL** | setAllowedOrigins("*") 过于宽松 |

## 八、定时任务专项检查

| 检查项 | 结果 | 说明 |
|--------|:--:|------|
| XxlJobSpringExecutor 配置 | PASS | 7 项配置完整注入 |
| 排行榜持久化 UPSERT | PASS | ON DUPLICATE KEY UPDATE |
| 持久化重试机制 | PASS | 3 次重试 + 日志记录 |
| 周榜重置 | **FAIL** | 跨年边界 bug + 持久化失败仍删除 |
| 月榜重置 | PASS | 跨年边界正确处理 |
| ES 对账差异发现 | PASS | Set 差集计算正确 |
| ES 对账补索引 | **FAIL** | 缺失仅记日志不修复 |
| ES 对账删多余 | PASS | 逐条调用 esClient.delete() |
| ES 对账 scroll 全量 | **FAIL** | 仅处理首页 500 条 |

## 九、Scope 合规检查

| Step | allowed_files 匹配 | 结果 |
|------|:---:|------|
| T007-01 | 3 create + 1 test | PASS |
| T007-02 | 2 modify + 1 test | PASS |
| T008-01 | 3 create + 1 test | PASS |
| T008-02 | 4 create + 1 test | PASS |
| T008-03 | 4 create + 1 test | PASS |
| T008-04 | 3 create + 2 modify + 1 test | PASS |
| T009-01 | 4 create + 2 test (1 missing) | PASS (文件级) |

> 所有 step 的 git diff 均在 scope 白名单内，无文件级越界。T008-03 中 4 个 Sandbox 文件全部在 allowed_files.create 中。

## 十、测试覆盖评估

| 测试文件 | 覆盖场景 | 覆盖度评价 |
|----------|------|:--:|
| LeaderboardServiceImplTest | 全站榜/周榜/月榜/题单榜/个人排名/空数据/不上榜 | GOOD |
| SubmitControllerTest | 正常提交/空代码/超长代码/并发限制/MQ发送异常 | GOOD |
| JudgeServiceImplTest | 正常判题/sandbox选择/Feign异常/无测试用例/状态流转 | ADEQUATE |
| DockerSandboxTest | **仅测试静态属性（镜像名/文件名/命令结构）** | **INADEQUATE** |
| JudgeConsumerAcTriggerTest | AC触发ZINCRBY/非AC不触发/首次AC判断 | GOOD |
| JudgeWebSocketHandlerTest | 连接建立/鉴权/心跳/推送/断连清理 | GOOD |
| LeaderboardPersistHandlerTest | 全站榜/周榜持久化/UPSERT/空榜单/异常重试 | GOOD |
| LeaderboardResetHandlerTest | 周日重置/非周日跳过/月榜重置 | ADEQUATE |
| EsReconciliationHandlerTest | **文件不存在 -- 0% 覆盖** | **MISSING** |

> DockerSandboxTest 仅验证 Sandbox 子类的静态配置，未覆盖 execute()/runInDocker() 核心流程。如需有效测试需要 Testcontainers 或 Docker-in-Docker 环境，建议在 T011 集成测试阶段补充。
> EsReconciliationHandlerTest 被 step checkpoint 列出但文件不存在，需补充或从 checkpoint 移除。

## 十一、审查结论

**判定：不通过（需修复后重新审查）**

3 个 critical 级 + 4 个 high 级 Issue 必须全部修复后进入 Round 2。主要阻塞项：

1. **ISSUE-B05-001** (Docker 输出采集) -- 判题系统核心功能完全不可用，所有代码被判 WA
2. **ISSUE-B05-002** (MQ 重试计数器) -- 重试上限失效，30 分钟无限重试
3. **ISSUE-B05-003** (WebSocket 归属鉴权) -- 隐私泄露，用户可查看他人判题结果
4. **ISSUE-B05-004** (ReadonlyRootfs) -- 安全隔离不满足 spec
5. **ISSUE-B05-005** (内存限制硬编码) -- 题目内存限制配置被忽略
6. **ISSUE-B05-006** (MQ 发送失败) -- 用户提交记录永久 pending 无感知
7. **ISSUE-B05-007** (ACK 后异常) -- 已 ACK 消息的后续操作失败导致数据不一致

建议 DEV 在单个 Fix 轮次中一并修复所有 20 个 Issue，修复后通知 REVIEWER 进入 Round 2。

---

## 十二、Round 2 验证（2026-07-27）

### 审查范围

本次仅审查 Round 1 中 3 个 critical + 4 个 high 级 Issue 的修复情况。剩余 13 个 medium/low 级 Issue 不在本次范围。

### 逐项验证

#### ISSUE-B05-001 (critical): DockerSandbox.readFileFromContainer() tar 流解析

| 项目 | 内容 |
|------|------|
| **审查文件** | `DockerSandbox.java` L304-316 |
| **修复方式** | 使用 `TarArchiveInputStream` (Apache Commons Compress) 包装 `copyArchiveFromContainerCmd().exec()` 返回的 InputStream，调用 `getNextTarEntry()` 获取第一个 tar 条目，`readAllBytes()` 读取内容并以 UTF-8 解码返回 |
| **验证结果** | **通过** -- tar 流解析正确实现，空内容返回 `""`，异常捕获后记录 debug 日志并返回 `""`。同时保留了 line 240-243 的 `logContainerCmd` 作为备选路径。 |

#### ISSUE-B05-002 (critical): MQ x-retry-count header 设置与递增

| 项目 | 内容 |
|------|------|
| **审查文件** | `SubmitController.java` L124-129 / `JudgeConsumer.java` L87-111 |
| **修复方式** | **发送端**：SubmitController 使用 `MessagePostProcessor` 设置 `x-retry-count=0` (L127)。**消费端**：从 message header 读取当前 retry count (L88-89)，默认 0 (L90)，递增 `nextRetry = currentRetry + 1` (L92)，若未超限则以新 header 重新 publish 并 ACK 原消息 (L96-103)，不再使用 NACK requeue。超过 3 次后 NACK 不 requeue 进入 DLX (L115-116)。 |
| **验证结果** | **通过** -- 重试计数器完整闭环：初始设置 → 读取 → 递增 → 重新发送。解决了 Round 1 中 NACK requeue=true 不修改 header 导致无限循环的缺陷。同时增加了 publish 失败的 NACK requeue 兜底 (L107-110)。 |

#### ISSUE-B05-003 (critical): WebSocket 用户归属校验

| 项目 | 内容 |
|------|------|
| **审查文件** | `JudgeWebSocketHandler.java` L72-85 |
| **修复方式** | 在 JWT 验证通过后：1) `JwtUtil.getUserId(token)` 提取 token 中的 userId (L73)；2) `submissionMapper.selectById(submissionId)` 查询提交记录 (L74)；3) 若 submission 不存在 → `POLICY_VIOLATION` (L76-79)；4) 比对 `tokenUserId.equals(submission.getUserId())`，不匹配 → `POLICY_VIOLATION` (L80-85) |
| **验证结果** | **通过** -- 归属校验链完整（JWT验证 → 查DB → 比对userId），异常情况均有日志记录和明确的 closeStatus，有效防止跨用户数据泄露。 |

#### ISSUE-B05-004 (high): DockerSandbox withReadonlyRootfs

| 项目 | 内容 |
|------|------|
| **审查文件** | `DockerSandbox.java` L204 |
| **修复方式** | HostConfig builder 链中 `.withReadonlyRootfs(true)` |
| **验证结果** | **通过** -- 与 step TODO 要求一致，容器根文件系统设为只读。结合 `withUser("nobody")` + `withNetworkMode("none")` + `withPrivileged(false)` 形成完整安全隔离。 |

#### ISSUE-B05-005 (high): 内存限制从题目配置动态计算

| 项目 | 内容 |
|------|------|
| **审查文件** | `JudgeServiceImpl.java` L80 / `DockerSandbox.java` L134 / `JavaSandbox.java` L26 / `PythonSandbox.java` L27 |
| **修复方式** | `JudgeServiceImpl` 从 `ProblemDTO.getMemoryLimit()` 读取题目内存限制 (L80)。`DockerSandbox.execute()` 将 `memoryLimit` 传入 `runInDocker()` 作为 Docker 容器级 `withMemory()` 限制，同时传入 `getExecuteCommand(memoryLimitKb)`。`JavaSandbox.getExecuteCommand()` 动态计算 `-Xmx{memoryLimitKb/1024}m` (L26)，`PythonSandbox.getExecuteCommand()` 动态计算 `resource.setrlimit(RLIMIT_AS, ...)` (L27-31)。 |
| **验证结果** | **通过** -- 三个 Sandbox 统一由 JudgeServiceImpl 从 ProblemDTO 动态读取内存限制，Java/Python 的语言级软限制 + Docker 容器级硬限制形成双重保护。默认值 256*1024 KB (256MB) 作为 fallback。 |

#### ISSUE-B05-006 (high): JudgeConsumer ACK 移至 onJudgeComplete 之后

| 项目 | 内容 |
|------|------|
| **审查文件** | `JudgeConsumer.java` L76-81 |
| **修复方式** | 调整执行顺序：`onJudgeComplete()` 在 L78 执行（包含排行榜更新、WS推送、MQ通知），`channel.basicAck()` 在 L81 执行。若 `onJudgeComplete` 任一步骤抛出未捕获异常，ACK 被跳过，catch 块执行重试逻辑。注释明确标注了设计意图 (L76-77)。 |
| **验证结果** | **通过** -- ACK 语义正确：所有后处理完成后再确认消息。`onJudgeComplete` 方法内部的子步骤（WS推送 L151-158、MQ通知 L161-166）各自有 try-catch 保证不互相影响，排行榜更新在 `updateLeaderboardOnFirstAc` 内部也有 try-catch (L174-201)。 |

#### ISSUE-B05-007 (high): SubmitController MQ 发送失败后更新状态为 error

| 项目 | 内容 |
|------|------|
| **审查文件** | `SubmitController.java` L131-135 / L152-158 |
| **修复方式** | MQ 发送 catch 块中调用 `updateSubmissionStatus(submission.getId(), "error", "提交失败，请稍后重试")` (L133)，该方法内部调用 `submissionMapper.updateResult(id, "error", 0, 0, 0, 0, errorInfo)` (L154)，并返回 `R.fail(500, "提交失败，请稍后重试")` 给前端。 |
| **验证结果** | **通过** -- 解决了 Round 1 中 Submission 永久 pending 的缺陷。用户可明确感知提交失败并重试，不再出现"幽灵提交"。 |

### 未修复问题

以下 13 个 medium/low 级 Issue 不在本次修复范围，状态保持 `open`：

| ID | Severity | 位置 | 描述摘要 |
|----|----------|------|---------|
| ISSUE-B05-008 | medium | LeaderboardServiceImpl:153 | 击败百分比分母 totalCount 应为 totalCount-1 |
| ISSUE-B05-009 | medium | JudgeServiceImpl:54 | 系统错误标记为 're' 而非抛出触发重试 |
| ISSUE-B05-010 | medium | LeaderboardPersistHandler:61 | 题单排行榜不持久化 |
| ISSUE-B05-011 | medium | EsReconciliationHandler:74 | ES 缺失不补索引 |
| ISSUE-B05-012 | medium | LeaderboardResetHandler:76 | 周榜跨年边界 weekId-1 bug |
| ISSUE-B05-013 | medium | LeaderboardResetHandler:67 | 持久化失败仍删除 Redis |
| ISSUE-B05-014 | medium | JudgeConsumer:196 | computeWeekId/MonthId 重复实现 |
| ISSUE-B05-015 | medium | DockerSandbox:221 | timeUsed 墙上时钟非 CPU 时间 |
| ISSUE-B05-016 | low | EsReconciliationHandler:131 | ES 对账仅首页 500 条 |
| ISSUE-B05-017 | low | JudgeServiceImpl:134 | WA 判定冗余防御条件 |
| ISSUE-B05-018 | low | WebSocketController:25 | 类名误导 |
| ISSUE-B05-019 | medium | EsReconciliationHandlerTest | step checkpoint 列出但文件不存在 |
| ISSUE-B05-020 | low | WebSocketConfig:22 | CORS setAllowedOrigins("*") |

### Round 2 结论

**判定：通过（3 Critical + 4 High 全部修复有效）**

7 个阻塞性问题均已正确修复，代码变更精确聚焦于对应 Issue 的根因：
- Docker 沙箱输出采集正确 (B05-001)
- MQ 重试计数器闭环 (B05-002)
- WebSocket 归属鉴权完整 (B05-003)
- 容器安全隔离满足 spec (B05-004)
- 内存限制动态读取配置 (B05-005)
- ACK 语义正确后置 (B05-006)
- MQ 失败用户可感知 (B05-007)

建议 PM 评估是否将剩余 13 个 medium/low 问题纳入后续批次或另开 Fix 轮次。

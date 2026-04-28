---
harness:
  doc_id: "docs/reviews/review-oj-platform-b04-2026-07-27"
  status: "new"
  version: 1
  task_id: "B04"
  review_seq: 1
  review_status: "new"

  reviewed_files:
    - path: "oj-modules/oj-system/src/main/java/com/example/system/entity/ProblemList.java"
      lines_added: 63
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/entity/ProblemListItem.java"
      lines_added: 32
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/entity/ProblemListFavorite.java"
      lines_added: 36
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/enums/ProblemListTypeEnum.java"
      lines_added: 30
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/mapper/ProblemListMapper.java"
      lines_added: 44
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/mapper/ProblemListItemMapper.java"
      lines_added: 38
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/mapper/ProblemListFavoriteMapper.java"
      lines_added: 38
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/service/ProblemListService.java"
      lines_added: 63
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemListServiceImpl.java"
      lines_added: 358
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/controller/ProblemListController.java"
      lines_added: 190
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/config/EsIndexConfig.java"
      lines_added: 148
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/mq/EsSyncProducer.java"
      lines_added: 82
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/mq/consumer/EsSyncConsumer.java"
      lines_added: 272
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/service/SearchService.java"
      lines_added: 43
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/service/impl/SearchServiceImpl.java"
      lines_added: 286
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/controller/SearchController.java"
      lines_added: 66
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemServiceImpl.java"
      lines_added: 5
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/test/java/com/example/system/service/impl/ProblemListServiceImplTest.java"
      lines_added: 321
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/test/java/com/example/system/mq/EsSyncProducerTest.java"
      lines_added: 144
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/test/java/com/example/system/service/impl/SearchServiceImplTest.java"
      lines_added: 177
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/test/java/com/example/system/mq/consumer/EsSyncConsumerTest.java"
      lines_added: 204
      lines_deleted: 0
      status: "reviewed"

  issues:
    - id: "ISSUE-001"
      file: "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemListServiceImpl.java"
      line: 206
      severity: "high"
      category: "performance"
      description: "N+1 查询问题：getProblemListDetail 中对每道题目逐条调用 submissionMapper.countAcceptedByUserIdAndProblemId 判断 AC 状态，题单内题目多时产生大量 DB 查询。"
      suggestion: "收集所有 problemId 后执行单次 IN 查询：SELECT problem_id FROM submission WHERE user_id=? AND problem_id IN (?) AND status='accepted'。将返回的 problemId 集合用于 hasSolved 判断。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-002"
      file: "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemListServiceImpl.java"
      line: 218
      severity: "low"
      category: "logic"
      description: "getProblemListDetail 方法内构建了 problemDetails 列表但并未返回给调用方（仅用于统计 passedCount 和设置 problemCount），随后 Controller 又单独调用 getProblemListProblems 再查询一遍相同数据，造成部分逻辑重复。"
      suggestion: "提取公共方法 loadProblemsWithSolvedStatus(listId, userId) 返回含 hasSolved 标记的题目列表+进度统计，避免 getProblemListDetail / getProblemListProblems / getProgress 三者重复查询。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-003"
      file: "oj-modules/oj-system/src/main/java/com/example/system/controller/ProblemListController.java"
      line: 137
      severity: "medium"
      category: "performance"
      description: "Controller 的 GET /problem-list/{id} 端点连续调用 getProblemListDetail、getProblemListProblems、getProgress 三个方法，各自独立执行 selectByListIdOrderBySort 查询同一数据三次。"
      suggestion: "将三条查询合并为一次：加载题目列表后同时计算进度和 hasSolved 标记，一次性返回 { problemList, problems, progress }。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-004"
      file: "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemListServiceImpl.java"
      line: 245
      severity: "medium"
      category: "logic"
      description: "题单进度 Redis 缓存缺失：spec 要求 key=problem-list:progress:{listId}:{userId} 缓存进度条，RedisKey 类已定义 PROBLEM_LIST_PROGRESS 常量，但 getProgress 方法未读取也未写入 Redis 缓存。仅热门题单有缓存，详情/进度无缓存。"
      suggestion: "在 getProgress 方法中增加 Redis 缓存逻辑：先查 Redis key=problem-list:progress:{listId}:{userId}，未命中则查 MySQL 并回填缓存（TTL 建议 3min，与 DETAIL_CACHE_TTL_MINUTES 一致）。CRUD 操作后清除相关缓存。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-005"
      file: "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemListServiceImpl.java"
      line: 95
      severity: "high"
      category: "logic"
      description: "updateProblemList 缓存清除逻辑 BUG：第 95 行 existing.setType(update.getType()) 先修改 existing 字段，第 101 行才比较 update.getType().equals(existing.getType()) 判断是否需要清除新类型的缓存——此时 existing 已被修改，条件恒为 false，导致类型变更时旧类型缓存未被清除。"
      suggestion: "在修改 existing 对象前保存原始类型 String originalType = existing.getType(); 然后用 update.getType() != null && !update.getType().equals(originalType) 判断是否需要额外清除新类型的旧缓存。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-006"
      file: "oj-modules/oj-system/src/main/java/com/example/system/controller/ProblemListController.java"
      line: 38
      severity: "medium"
      category: "design"
      description: "Controller 同时注入 ProblemListService 接口和 ProblemListServiceImpl 具体类，通过具体类直接调用 getProgress/getProblemListProblems，绕过了接口抽象。这两个方法应属于接口契约。"
      suggestion: "将 getProgress(String listId, String userId) 和 getProblemListProblems(String listId, String userId) 方法声明移到 ProblemListService 接口中，Controller 仅注入接口即可。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-007"
      file: "oj-modules/oj-system/src/main/java/com/example/system/config/EsIndexConfig.java"
      line: 96
      severity: "high"
      category: "logic"
      description: "ES 索引创建失败时仅 log.error + 吞异常，应用继续启动但后续搜索全部失败。应 fail-fast 或至少设置一个应用就绪标记阻止搜索请求。"
      suggestion: "在 catch 块中包装为 RuntimeException 抛出（Spring 会终止启动），或设置 AtomicBoolean esReady 标记供 SearchService 查询，esReady=false 时返回友好错误而非抛异常。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-008"
      file: "oj-modules/oj-system/src/main/java/com/example/system/config/EsIndexConfig.java"
      line: 59
      severity: "medium"
      category: "style"
      description: "分片数和副本数硬编码（numberOfShards=1, numberOfReplicas=0）。生产环境单分片无副本无高可用保障，且调整需改代码重新部署。"
      suggestion: "抽取为 @Value 可配置属性，提供合理的默认值（如 shards=1, replicas=1）。或至少添加 TODO 注释说明单节点开发环境临时值。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-009"
      file: "oj-modules/oj-system/src/main/java/com/example/system/mq/consumer/EsSyncConsumer.java"
      line: 258
      severity: "medium"
      category: "logic"
      description: "ES problem_list 索引 mapping 和 buildProblemListDoc 都缺少 coverUrl 字段。ProblemList Entity 有封面图字段，但搜索索引不包含，前端从搜索结果跳转时需额外查询才能获取封面图。"
      suggestion: "在 EsIndexConfig 的 problem_list mapping 中添加 coverUrl keyword 字段，在 buildProblemListDoc 中添加 doc.put(\"coverUrl\", problemList.getCoverUrl())。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-010"
      file: "oj-modules/oj-system/src/main/java/com/example/system/mq/consumer/EsSyncConsumer.java"
      line: 246
      severity: "high"
      category: "logic"
      description: "buildProblemDoc 中 problem.getCreateTime().atZone(ZoneOffset.UTC) 未做 null 检查。若 MyBatis-Plus 自动填充失败导致 createTime 为 null，此处抛出 NullPointerException，消息被 NACK 进入无限重试循环。对比 buildProblemListDoc（第 266 行）正确做了 null 检查。"
      suggestion: "与 buildProblemListDoc 一致的 null 检查：if (problem.getCreateTime() != null) { doc.put(\"createTime\", ...); }"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-011"
      file: "oj-modules/oj-system/src/main/java/com/example/system/service/impl/SearchServiceImpl.java"
      line: 69
      severity: "medium"
      category: "logic"
      description: "multiMatch 使用 Operator.And，要求所有 IK 分词 Token 都匹配。对于中文搜索场景过于严格——搜索"排序算法"时，仅含"排序"或仅含"算法"的文档将被排除。"
      suggestion: "考虑使用 Operator.Or 或配置 minimumShouldMatch 参数（如 "75%"）以平衡精确度和召回率。也可将 operator 作为请求参数由前端控制。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-012"
      file: "oj-modules/oj-system/src/main/java/com/example/system/service/impl/SearchServiceImpl.java"
      line: 167
      severity: "low"
      category: "logic"
      description: "searchSuggest 未校验 prefix 长度上限。超长字符串传入 ES Completion Suggester 可能导致性能问题或 ES 异常。"
      suggestion: "添加 prefix 长度校验（如 maxLength=50），超长时截断或返回空列表。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-013"
      file: "oj-modules/oj-system/src/main/java/com/example/system/service/impl/SearchServiceImpl.java"
      line: 213
      severity: "low"
      category: "logic"
      description: "searchProblemLists 缺少高亮返回。与 searchProblems 不同，题单搜索结果不包含匹配片段高亮，前端无法展示关键词匹配位置。"
      suggestion: "添加 Highlight 配置（name + description 字段），与 searchProblems 保持一致的高亮格式 <em>...</em>。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-014"
      file: "oj-modules/oj-system/src/main/java/com/example/system/mq/consumer/EsSyncConsumer.java"
      line: 114
      severity: "high"
      category: "logic"
      description: "handleCreate/handleUpdate 中使用魔法数字 1 而非常量判断软删除：problem.getIsDeleted() == 1（第 114, 129, 152, 169 行共 4 处）。Problem Entity 及 Service 层均使用 Constants.IS_DELETED，此处不一致，常量值变更时此处会遗漏。"
      suggestion: "将全部 `== 1` 替换为 `== Constants.IS_DELETED`。第 114, 129, 152, 169 行共 4 处。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-015"
      file: "oj-modules/oj-system/src/main/java/com/example/system/mq/consumer/EsSyncConsumer.java"
      line: 190
      severity: "medium"
      category: "robustness"
      description: "handleDelete 对不存在的 ES 文档执行 DeleteRequest 时，ES 返回 404 状态码，ES Java Client 可能抛出 ElasticsearchException，被外层 catch 捕获后触发 NACK requeue 重试。已删除的文档再次删除应视为幂等成功。"
      suggestion: "在 handleDelete 中捕获 ES 404 异常（或使用 ignoreUnavailable/if_seq_no 参数），文档不存在时直接 ACK，避免无意义的重试循环。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-016"
      file: "oj-common/oj-common-rabbitmq/src/main/java/com/example/common/rabbitmq/config/RabbitMqConfig.java"
      line: 55
      severity: "medium"
      category: "robustness"
      description: "ES 同步队列 es.sync.queue 未设置 x-message-ttl。若 ES 长时间不可用，消息将持续堆积无上限。对比 judge.queue 有 30 分钟 TTL。"
      suggestion: "为 esSyncQueue 添加 x-message-ttl（如 10 分钟），并可选添加 x-max-length 限制队列长度，防止 ES 故障期间消息无限积压。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-017"
      file: "oj-modules/oj-system/pom.xml"
      line: 0
      severity: "high"
      category: "scope"
      description: "T006-01 步骤中修改了 oj-modules/oj-system/pom.xml（添加 ES Java Client 依赖），但此文件不在 step scope 的 allowed_files 白名单内。pom.xml 位于 oj-modules/oj-system/ 根目录，不在 allowed_dirs（src/main/java/ 和 tests/）范围中。"
      suggestion: "1) ARCH 应在 T006-01 的 scope.allowed_files.modify 中添加 oj-modules/oj-system/pom.xml；2) 或由 PM 判定是否需要 ARCH 补充 scope 定义。"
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
# 审查报告 — oj-platform B04（T005 题单 + T006 搜索）

> 审查日期：2026-07-27 | 批次：B04 | 审查轮次：Round 1

## 一、审查概要

| 维度 | 数据 |
|------|------|
| 审查范围 | T005（3 steps）+ T006（3 steps） |
| 审查文件数 | 21 个源码文件 |
| 总代码行数 | ~2200+ 行（含测试） |
| 发现问题 | 17 个 |
| 阻断级 (high) | 5 个 |
| 警告级 (medium) | 9 个 |
| 提示级 (low) | 3 个 |
| Scope 越界 | 1 个 |

## 二、总体评价

代码整体结构清晰，遵循了项目规范。Entity/Service/Controller 分层合理，ES 集成采用 MQ 异步解耦是正确架构决策。Redis key 使用 `RedisKey` 常量、MQ 路由键使用 `MqExchange` 常量，符合项目规范。

主要风险集中在三个方面：
1. **ES 容错不足**：索引创建失败被吞、Consumer 中 null 检查遗漏、魔法数字
2. **性能冗余**：题单详情接口重复查询同一数据三次、N+1 查询
3. **缓存逻辑BUG**：updateProblemList 类型变更时旧缓存无法清除

## 三、问题分级明细

### 阻断级 (high) -- 必须修复

| Issue ID | 位置 | 描述 | 影响 |
|----------|------|------|------|
| ISSUE-001 | ProblemListServiceImpl:206 | N+1 查询：逐条查 AC 状态 | 题单内题目多时性能急剧下降 |
| ISSUE-005 | ProblemListServiceImpl:95 | updateProblemList 类型变更时旧缓存无法清除 | 改题单类型后旧类型热门列表还显示旧数据 |
| ISSUE-007 | EsIndexConfig:96 | ES 索引创建失败吞异常 | 启动正常但搜索全挂，无感知 |
| ISSUE-010 | EsSyncConsumer:246 | buildProblemDoc createTime null 检查遗漏 | NPE → NACK 死循环重试 |
| ISSUE-014 | EsSyncConsumer:114 | 4 处使用 `== 1` 代替 `Constants.IS_DELETED` | 常量值变更时此处遗漏，不一致 |

### 警告级 (medium) -- 建议修复

| Issue ID | 位置 | 描述 |
|----------|------|------|
| ISSUE-003 | ProblemListController:137 | 详情接口重复查询同一数据 3 次 |
| ISSUE-004 | ProblemListServiceImpl:245 | 进度条 Redis 缓存缺失（spec 要求但未实现） |
| ISSUE-006 | ProblemListController:38 | 注入具体类绕过接口抽象 |
| ISSUE-008 | EsIndexConfig:59 | 分片/副本数硬编码不可配置 |
| ISSUE-009 | EsSyncConsumer:258 | problem_list ES 索引缺少 coverUrl 字段 |
| ISSUE-011 | SearchServiceImpl:69 | multiMatch Operator.And 中文搜索过于严格 |
| ISSUE-015 | EsSyncConsumer:190 | ES 文档删除 200 后幂等性未处理 |
| ISSUE-016 | RabbitMqConfig:55 | ES 同步队列无 TTL，消息可无限积压 |
| ISSUE-017 | pom.xml | T006-01 scope 越界：pom.xml 未在白名单 |

### 提示级 (low) -- 可选优化

| Issue ID | 位置 | 描述 |
|----------|------|------|
| ISSUE-002 | ProblemListServiceImpl:218 | getProblemListDetail 内死代码 |
| ISSUE-012 | SearchServiceImpl:167 | suggest prefix 无长度上限校验 |
| ISSUE-013 | SearchServiceImpl:213 | 题单搜索缺少高亮返回 |

## 四、ES 映射/MQ消息格式 专项检查

### ES Mapping

| 检查项 | 结果 | 说明 |
|--------|:--:|------|
| problem 索引 IK 分词 (title/description) | PASS | ik_max_word 索引 + ik_smart 搜索 |
| problem 索引 Completion Suggester | PASS | title_suggest 字段正确配置 |
| problem 索引 keyword 字段 (difficulty/tags) | PASS | term filter 可用 |
| problem 索引排序字段 (passCount/createTime) | PASS | field sort 可用 |
| problem 索引 hasDeleted 过滤 | PASS | isDeleted field mapped as integer |
| problem_list 索引 IK 分词 (name/description) | PASS | 同上配置 |
| problem_list 索引 type keyword | PASS | term filter 可用 |
| problem_list 索引 missing coverUrl | **FAIL** | 缺失 coverUrl 字段 |

### MQ 消息格式

| 检查项 | 结果 | 说明 |
|--------|:--:|------|
| Producer 消息体包含 operation/entityType/entityId/timestamp | PASS | LinkedHashMap 保持字段顺序 |
| Consumer 解析字段名匹配 (operation/entityType/entityId) | PASS | 完全一致 |
| 6 个 routing key 全部绑定到 es.sync.queue | PASS | RabbitMqConfig 中 6 对 Binding |
| 死信队列配置 | PASS | es.sync.dlx 交换机+队列+Bind |
| 消息序列化: Jackson2JsonMessageConverter | PASS | Producer 发 Map, Consumer 收 JSON string |
| ES 同步队列 TTL 缺失 | **FAIL** | 与 judge.queue 不一致 |

### Redis Key 常量使用

| 检查项 | 结果 | 说明 |
|--------|:--:|------|
| 热门题单缓存 key | PASS | `RedisKey.problemListHotKey(type)` |
| 进度缓存 key | FAIL | `RedisKey.PROBLEM_LIST_PROGRESS` 已定义但从未使用 |
| CRUD 后清除缓存 | PASS | `evictHotCache` 方法调用 `redisTemplate.delete` |

## 五、Scope 合规检查

| Step | allowed_files 匹配 | 结果 |
|------|:---:|------|
| T005-01 | 7 files created, 全部匹配 | PASS |
| T005-02 | 3 files created + 1 test | PASS |
| T005-03 | 3 files modified + 1 test modified | PASS |
| T006-01 | 6 files (2 created, 4 modified) + pom.xml **不在白名单** | **FAIL** |
| T006-02 | 3 files created + 1 test | PASS |
| T006-03 | 1 file created + 1 test | PASS |

## 六、测试覆盖评估

| 测试文件 | 覆盖场景 | 覆盖度评价 |
|----------|------|:--:|
| ProblemListServiceImplTest | CRUD / 浏览分页 / 热门缓存命中未命中 / 题目列表调整 / 详情 / 进度 / 收藏去重校验 / 取消收藏 / 收藏列表 | GOOD |
| EsSyncProducerTest | 全部 6 种消息发送 / 消息体字段校验 / timestamp 合法性 | GOOD |
| SearchServiceImplTest | 题目搜索 / 难度筛选 / ES异常降级 / 非法参数 / suggest空值 / 题单搜索含无关键词 | ADEQUATE |
| EsSyncConsumerTest | create/update/delete 6种场景 / DB异常NACK / 字段缺失ACK / 软删除跳过 | GOOD |

> 搜索测试中 suggest 正常流程（ES 返回建议词）缺少 mock 验证，仅覆盖了空/null 输入。

## 七、审查结论

**判定：不通过（需修复后重新审查）**

5 个 high 级 Issue 必须全部修复后进入 Round 2。主要阻塞项：
1. ISSUE-005 (update 缓存 BUG) -- 逻辑错误，影响功能正确性
2. ISSUE-007 (ES 索引创建异常吞没) -- 运维可观测性缺失
3. ISSUE-010 (createTime NPE) -- 生产可能触发消息死循环
4. ISSUE-001 (N+1 查询) -- 题单详情接口性能退化
5. ISSUE-014 (魔法数字) -- 编码规范违反

建议 DEV 在单个 Fix 轮次中一并修复所有 17 个 Issue，修复后通知 REVIEWER 进入 Round 2。

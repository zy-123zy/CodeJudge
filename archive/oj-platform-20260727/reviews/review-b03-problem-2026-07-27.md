---
harness:
  doc_id: "docs/reviews/review-b03-problem-2026-07-27"
  status: "new"
  version: 1
  task_id: "T004"
  review_seq: 1
  review_status: "new"

  reviewed_files:
    - path: "oj-modules/oj-system/src/main/java/com/example/system/entity/Problem.java"
      lines_added: 102
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/entity/TestCase.java"
      lines_added: 47
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/entity/Tag.java"
      lines_added: 37
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/entity/ProblemTag.java"
      lines_added: 30
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/entity/Submission.java"
      lines_added: 67
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/enums/DifficultyEnum.java"
      lines_added: 30
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/enums/JudgeStatusEnum.java"
      lines_added: 35
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/mapper/ProblemMapper.java"
      lines_added: 77
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/mapper/TestCaseMapper.java"
      lines_added: 33
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/mapper/TagMapper.java"
      lines_added: 27
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/mapper/ProblemTagMapper.java"
      lines_added: 45
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/mapper/SubmissionMapper.java"
      lines_added: 56
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/service/ProblemService.java"
      lines_added: 62
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemServiceImpl.java"
      lines_added: 189
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/controller/ProblemController.java"
      lines_added: 175
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/service/TestCaseService.java"
      lines_added: 41
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/service/impl/TestCaseServiceImpl.java"
      lines_added: 93
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/service/TagService.java"
      lines_added: 42
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/service/impl/TagServiceImpl.java"
      lines_added: 91
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/main/java/com/example/system/controller/TagController.java"
      lines_added: 66
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/test/java/com/example/system/service/impl/ProblemServiceImplTest.java"
      lines_added: 193
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/test/java/com/example/system/service/impl/TestCaseServiceImplTest.java"
      lines_added: 146
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/test/java/com/example/system/service/impl/TagServiceImplTest.java"
      lines_added: 138
      lines_deleted: 0
      status: "reviewed"
    - path: "oj-modules/oj-system/src/test/java/com/example/system/service/impl/SubmissionPersistenceTest.java"
      lines_added: 163
      lines_deleted: 0
      status: "reviewed"

  issues:
    - id: "ISSUE-001"
      file: "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemServiceImpl.java"
      line: 162
      severity: "high"
      category: "concurrency"
      description: "User submitCount/passCount 使用 read-modify-write 模式（selectById + set + updateById），非原子操作。并发提交时会导致用户计数丢失。题目侧 updateSubmitCount/updatePassCount 已正确使用 SET count = count + 1 原子 SQL，但用户侧未采用相同方式。"
      suggestion: "在 UserMapper 中新增方法：@Update(\"UPDATE user SET submit_count = submit_count + 1 WHERE id = #{userId}\") 和 @Update(\"UPDATE user SET pass_count = pass_count + 1 WHERE id = #{userId}\")，替代当前的 selectById + updateById 模式。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-002"
      file: "oj-modules/oj-system/src/main/java/com/example/system/controller/ProblemController.java"
      line: 74
      severity: "high"
      category: "security"
      description: "ProblemController 的 createProblem 和 updateProblem 直接接受 @RequestBody Problem 实体，客户端可通过 JSON 传入 id、isDeleted、passCount、submitCount、createTime、updateTime 等不应由客户端控制的字段。updateProblem 只对非 null 字段更新但未显式排除敏感字段。例如攻击者可在请求 JSON 中设置 isDeleted=0 恢复已删除的题目。"
      suggestion: "引入 ProblemCreateReq / ProblemUpdateReq DTO，仅包含客户端可写的字段（title/description/inputDesc/outputDesc/hint/timeLimit/memoryLimit/difficulty/isPublic），在 Service 层手动映射到 Entity。或至少在 Controller 中显式重置敏感字段：problem.setId(null); problem.setPassCount(null); problem.setSubmitCount(null); problem.setIsDeleted(null);"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-003"
      file: "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemServiceImpl.java"
      line: 88
      severity: "high"
      category: "logic"
      description: "软删除题目时（deleteProblem），未级联清理 problem_tag 关联记录、test_case 用例记录及 submission 提交记录。软删除后 problem_tag 表中残留孤儿关联，标签的关联题目统计将不准确，测试用例和提交记录也失去语义。"
      suggestion: "deleteProblem 方法中增加级联操作：(1) problemTagMapper.deleteByProblemId(id) 清理标签关联；(2) testCaseMapper.deleteByProblemId(id) 清理测试用例。Submission 记录建议保留作为历史数据（软删除题目的历史提交仍有参考价值），此决策需与 PM 确认。如确认保留则需在文档中明确标注。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-004"
      file: "oj-modules/oj-system/src/main/java/com/example/system/controller/ProblemController.java"
      line: 63
      severity: "medium"
      category: "logic"
      description: "GET /problem/{id} 端点调用 problemService.getProblemById(id) 而非 getProblemDetail(id, userId)。T004-03 中已实现 getProblemDetail 方法可返回用户最近 5 次提交摘要，但无任何 Controller 端点调用它。这意味着用户历史提交摘要功能（T004-03 TODO-01 要求）实际不可用。"
      suggestion: "新增认证用户可见的端点，如 GET /problem/{id}/detail 从请求头获取 X-User-Id 并调用 getProblemDetail(id, userId)，或将 GET /problem/{id} 改为根据是否有登录用户决定调用 getProblemById 还是 getProblemDetail。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-005"
      file: "oj-modules/oj-system/src/main/java/com/example/system/service/impl/ProblemServiceImpl.java"
      line: 173
      severity: "medium"
      category: "concurrency"
      description: "incrementPassCount 中首次 AC 判定（countAcceptedByUserIdAndProblemId == 1）与原子自增 updatePassCount 之间存在 TOCTOU 竞态窗口。两个并发的同一用户同题 AC 结果可能同时读到 count=1，导致 pass_count 重复自增。"
      suggestion: "使用条件更新合并判定与自增为单一原子操作：@Update(\"UPDATE problem SET pass_count = pass_count + 1 WHERE id = #{problemId} AND NOT EXISTS (SELECT 1 FROM submission WHERE user_id = #{userId} AND problem_id = #{problemId} AND status = 'accepted' AND id != #{submissionId})\")。返回值 > 0 表示首次 AC。或在 submission 表增加 first_ac 标志位，在插入时通过唯一约束保证幂等。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-006"
      file: "oj-modules/oj-system/src/main/java/com/example/system/mapper/ProblemTagMapper.java"
      line: 30
      severity: "medium"
      category: "code-quality"
      description: "ProblemTagMapper 中 deleteByProblemId (line 30)、deleteByProblemIdAndTagId (line 36)、deleteByTagId (line 42) 三个方法以及 TestCaseMapper.deleteByProblemId (line 30) 均使用 @Select 注解修饰 DELETE 语句。语义上应使用 @Delete 注解。虽然 MyBatis 会执行 SQL，但 MyBatis-Plus 插件可能对 @Select 和 @Delete 做不同处理（如多租户插件可能误处理）。"
      suggestion: "将所有 DELETE 语句的 @Select 注解替换为 @Delete 注解（org.apache.ibatis.annotations.Delete）。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-007"
      file: "oj-modules/oj-system/src/main/java/com/example/system/mapper/ProblemMapper.java"
      line: 48
      severity: "low"
      category: "security"
      description: "selectPageWithFilter 中 orderDir 使用 ${orderDir} 直接字符串替换（$ 而非 #），仅在 Service 层白名单校验（ALLOWED_ORDER_DIRS），MyBatis XML 层面未做校验。虽然当前调用链上 Service 层已做校验，但缺少防御深度——若有人直接调用 Mapper 可能注入。orderBy 已通过 <choose>/<when> 白名单约束，防御良好。"
      suggestion: "在 MyBatis SQL 中为 orderDir 增加 <choose>/<when> 白名单：<choose><when test='orderDir == \"ASC\"'>ASC</when><when test='orderDir == \"DESC\"'>DESC</when><otherwise>DESC</otherwise></choose> 替代 ${orderDir}。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-008"
      file: "oj-modules/oj-system/src/test/java/com/example/system/service/impl/TagServiceImplTest.java"
      line: 70
      severity: "medium"
      category: "test"
      description: "testDeleteTagSuccess 测试 mock 了 problemTagMapper.deleteByProblemIdAndTagId（错误方法），但实际代码调用的是 problemTagMapper.deleteByTagId。由于 MockitoExtension 对未 mock 方法返回默认值 0，测试通过但未验证级联删除行为。这导致级联删除逻辑（T004-04 关键验收点）无有效测试覆盖。"
      suggestion: "将 mock 改为 when(problemTagMapper.deleteByTagId(\"T001\")).thenReturn(3) 并增加 verify(problemTagMapper).deleteByTagId(\"T001\") 断言。添加 verify(tagMapper, never()).deleteById() 异常路径用例（如级联失败时是否回滚）。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-009"
      file: "oj-modules/oj-system/src/test/java/com/example/system/service/impl/SubmissionPersistenceTest.java"
      line: 62
      severity: "low"
      category: "test"
      description: "testIncrementSubmitCount (line 62) 和 testIncrementPassCountFirstAc (line 77) 测试中 mock 了 problemMapper.selectById(\"P001\")，但实际 incrementSubmitCount 和 incrementPassCount 实现中不调用 selectById。这是无效 mock（stub），表明测试未严格按实现路径编写，可能隐藏真实问题。"
      suggestion: "移除不需要的 mock 行（line 64 和 line 80 的 problemMapper.selectById），确保测试 mock 集与实际代码调用完全一致。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-010"
      file: "oj-modules/oj-system/src/test/java/com/example/system/service/impl/SubmissionPersistenceTest.java"
      line: 121
      severity: "low"
      category: "test"
      description: "testUpdateSubmissionResult 测试方法仅验证了 submissionMapper.insert，未测试 updateResult 方法。方法命名暗示应测试判题结果更新的 Update 操作，但实际测试内容与名称不符。SubmissionMapper.updateResult 的更新逻辑（SQL 中 6 个字段更新）没有任何测试覆盖。"
      suggestion: "重写此测试为实际测试 updateResult：mock updateResult 方法返回值，调用 submissionMapper.updateResult(...) 并 verify 参数正确性。或将测试更名为 testInsertSubmission 并新增独立的 testUpdateSubmissionResult。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-011"
      file: "oj-modules/oj-system/src/main/java/com/example/system/entity/Problem.java"
      line: 52
      severity: "info"
      category: "code-quality"
      description: "Problem.difficulty (String) 和 Submission.status (String) 未使用已定义的枚举类型 DifficultyEnum 和 JudgeStatusEnum。枚举类仅作为工具类存在（fromCode 静态方法），但字段本身接受任意字符串值，缺乏编译期类型安全保障。"
      suggestion: "考虑后续重构：将 difficulty 字段类型改为 DifficultyEnum，status 改为 JudgeStatusEnum，使用 MyBatis-Plus TypeHandler 或 @EnumValue 注解实现枚举与字符串的自动转换。当前设计可接受（灵活但弱类型），建议纳入后续迭代优化。"
      status: "open"
      found_in_round: 1
      fixed_in_round: 0
      fixed_in_commit: ""
      fixed_by: ""
      reviewer_confirmed: false
      reopened_as: ""
      reopen_of: ""

    - id: "ISSUE-012"
      file: "oj-modules/oj-system/src/main/java/com/example/system/controller/TagController.java"
      line: 37
      severity: "info"
      category: "code-quality"
      description: "TagController 的 @RequestMapping(\"/tag\") 与 @GetMapping(\"/tags\") 组合产生冗余路径 /tag/tags。同时 GET /tags 返回全部标签，路径语义与 REST 惯例不一致（应为 GET /tag 或 GET /tags，而非混合）。"
      suggestion: "修改 @RequestMapping 为 /tags 或修改 @GetMapping 为空路径映射，避免 /tag/tags 双名词路径。"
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

# B03 题目管理批次审查报告

> 审查日期：2026-07-27 | 审查范围：T004 题目管理，5 Steps，24 文件

---

## 审查概览

| 指标 | 数值 |
|------|------|
| 审查文件数 | 24 |
| 发现问题总数 | 12 |
| High | 3 |
| Medium | 4 |
| Low | 3 |
| Info | 2 |
| 整体评级 | 存在问题需修复，不可直接合入 |

---

## 专项审查结论

### 1. SQL 注入风险（动态 SQL 标签筛选）

**结论：基本安全，防御深度不足**

- `ProblemMapper.selectPageWithFilter` 中 title/difficulty 使用 `#{}` 参数绑定，安全
- `orderBy` 通过 `<choose>/<when>` 白名单约束，防御良好
- `orderDir` 使用 `${}` 直接替换，仅在 Service 层白名单校验（ALLOWED_ORDER_DIRS），XML 层未做二次校验 -- **ISSUE-007 (low)**
- `tagIds` 使用 `<foreach>` + `#{}` 参数绑定，安全

### 2. 软删除是否正确使用

**结论：基本正确，但缺少级联清理**

- `ProblemServiceImpl.deleteProblem` 正确设置 `isDeleted=1` 并调用 `updateById`
- `getProblemById` 正确检查 `isDeleted` 并抛出 BusinessException
- `selectPageWithFilter` 正确过滤 `is_deleted = 0`
- 但软删除时未级联清理 `problem_tag` 和 `test_case` -- **ISSUE-003 (high)**

### 3. @RequireRole admin 权限是否正确标注

**结论：全部正确**

| 端点 | 权限 | 状态 |
|------|------|:---:|
| GET /problem/list | 公开 | OK |
| GET /problem/{id} | 公开 | OK |
| POST /problem | @RequireRole("admin") | OK |
| PUT /problem/{id} | @RequireRole("admin") | OK |
| DELETE /problem/{id} | @RequireRole("admin") | OK |
| GET /problem/{id}/test-cases | @RequireRole("admin") | OK |
| POST /problem/{id}/test-case | @RequireRole("admin") | OK |
| PUT /problem/test-case/{id} | @RequireRole("admin") | OK |
| DELETE /problem/test-case/{id} | @RequireRole("admin") | OK |
| POST /problem/{id}/test-cases/batch | @RequireRole("admin") | OK |
| GET /tags | 公开 | OK |
| POST /tag | @RequireRole("admin") | OK |
| DELETE /tag/{id} | @RequireRole("admin") | OK |

### 4. 多对多关联的级联清理

**结论：标签删除侧正确，题目删除侧缺失**

- `TagServiceImpl.deleteTag` 级联调用 `problemTagMapper.deleteByTagId(id)` 后再 `tagMapper.deleteById(id)` -- OK
- `ProblemServiceImpl.deleteProblem` 未级联删除 `problem_tag` 关联 -- **ISSUE-003 (high)**
- `TagServiceImplTest.testDeleteTagSuccess` mock 了错误的方法（`deleteByProblemIdAndTagId` 而非 `deleteByTagId`），级联行为未真正测试 -- **ISSUE-008 (medium)**

### 5. 原子计数器的并发安全性

**结论：题目侧安全，用户侧存在竞态**

- `problemMapper.updateSubmitCount` 使用 `UPDATE SET submit_count = submit_count + 1` 原子操作 -- OK
- `problemMapper.updatePassCount` 同样原子操作 -- OK
- `User.submitCount/passCount` 使用 read-modify-write 模式，非原子 -- **ISSUE-001 (high)**
- 首次 AC 判定与 pass_count 自增之间有 TOCTOU 窗口 -- **ISSUE-005 (medium)**

---

## 额外发现

### 6. Controller 直接暴露 Entity（ISSUE-002）

ProblemController 的 create/update 直接接受 `@RequestBody Problem` 实体，客户端可注入 isDeleted、passCount 等敏感字段。需引入 DTO 或在 Controller 层显式重置。

### 7. getProblemDetail 端点未接入（ISSUE-004）

T004-03 要求返回用户提交摘要，Service 层已实现 `getProblemDetail(id, userId)` 但无 Controller 端点调用。该功能当前不可用。

---

## Step 覆盖检查

### T004-01: 题目相关 Entity 与 Mapper 定义
- 5 个 Entity（Problem/TestCase/Tag/ProblemTag/Submission）+ 2 个 Enum + 5 个 Mapper 均正确创建
- Entity 字段与 TODO 描述一致
- `Submission.User` 未包含在 step scope 中（T003 负责），此处仅读取 -- OK
- `SubmissionSummary` 内嵌 VO 设计合理
- **问题**: `@Select` 用于 DELETE 语句（ISSUE-006 medium）

### T004-02: 题目 CRUD 与多维度筛选
- ProblemService/Impl/Controller 均正确创建
- CRUD 逻辑完整（创建/编辑/软删除/列表筛选/详情）
- 分页参数校验（page >= 1, size 1~100），排序白名单校验 -- OK
- 软删除后 getProblemById 抛出异常、列表查询过滤 is_deleted=0 -- OK
- **问题**: Controller 直接暴露 Entity（ISSUE-002 high）、未级联清理（ISSUE-003 high）

### T004-03: 题目详情与测试用例管理
- TestCaseService/Impl 实现完整（增删改查 + 批量上传 auto sortOrder）
- ProblemService.getProblemDetail 实现正确（查询标签 + 最近 5 次提交摘要）
- **问题**: getProblemDetail 端点未接入（ISSUE-004 medium）

### T004-04: 标签体系管理
- TagService/Impl/Controller 实现完整
- 标签分类分组（Collectors.groupingBy LinkedHashMap 保持顺序）-- OK
- 级联删除标签时清理 problem_tag 关联 -- OK
- **问题**: 级联删除测试未验证正确方法（ISSUE-008 medium）

### T004-05: 判题结果持久化与热度计数
- ProblemMapper 原子计数器实现正确（SET count = count + 1）
- SubmissionMapper 读写操作完整（insert/updateResult/find/count）
- **问题**: 用户侧计数非原子（ISSUE-001 high）、首次 AC TOCTOU（ISSUE-005 medium）、测试 mock 冗余（ISSUE-009/010 low）

---

## 测试覆盖评估

| 测试文件 | 用例数 | 覆盖场景 | 评级 |
|---------|:---:|------|:---:|
| ProblemServiceImplTest | 8 | 创建/更新/删除/筛选/详情/软删除可见性 | 良好 |
| TestCaseServiceImplTest | 8 | 查询/新增/更新/删除/批量上传/404异常 | 良好 |
| TagServiceImplTest | 7 | 创建/删除/分组/关联/解关联/空值校验 | 需修复 |
| SubmissionPersistenceTest | 8 | 提交计数/AC计数/首次判定/读写/统计 | 需修复 |
| **合计** | **31** | | |

> 目标 >= 30 个测试用例 -- 已达到（31 个）。

---

## 编译验证

需由 DEV 执行 `mvn compile -pl oj-modules/oj-system -am` 确认编译通过。审查阶段未发现语法/类型错误（MyBatis `@Select` 用于 DELETE 在运行时不影响执行）。

---

## 审查结论

**B03 批次存在 3 个高危问题（ISSUE-001/002/003）和 4 个中危问题（ISSUE-004/005/006/008），不可直接合入。**

高危问题摘要：
1. **ISSUE-001 (high)**：用户计数器 read-modify-write 竞态，并发提交会丢失用户计数
2. **ISSUE-002 (high)**：Controller 直接暴露 Entity，客户端可注入敏感字段（isDeleted、passCount 等）
3. **ISSUE-003 (high)**：题目软删除未级联清理标签关联和测试用例

建议修复后重新提审。

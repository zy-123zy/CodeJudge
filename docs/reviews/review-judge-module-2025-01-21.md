---  
harness:  
  doc_id: \"docs/reviews/review-judge-module-2025-01-21\"  
  status: \"new\"  
  version: 1  
  task_id: \"T002\"  
  review_seq: 1  
  review_status: \"new\"  
--- 
  
# oj-judge 判题模块深度代码审查报告  
  
**审查日期**: 2025-01-21  
**审查范围**: oj-judge 判题模块完整链路 (20个源文件)  
**审查结果**: 未通过 - 发现 6 个 Blocker  
 
## 审查汇总  
  
| 级别 | 数量 | 关键项 |  
|------|------|------|  
| Blocker | 6 | B1(状态不一致)、B2(CPU未严格限制)、B3(编译超时计算错误)、B4(死信无ACK)、B5(消息丢失风险)、B6(retry header) |  
| Warning | 8 | W1-W8 状态码/异常处理/并发安全/限流/鉴权 |  
| Info | 4 | I1-I4 编译选项/内存限制/串行执行/配置硬编码 |  
  
**编译验证**: Maven 在当前环境不可用，跳过编译验证  
 
## Blocker 问题  
  
### B1. JudgeServiceImpl: Feign调用失败时状态回滚缺失  
- **位置**: JudgeServiceImpl.java:50-57  
- **严重度**: high / logic  
- **描述**: Feign调用失败抛出RuntimeException触发MQ重试，但submission状态停留在running，用户长时间看到running状态，直至死信队列才更新  
- **修复**: 在抛出异常前更新状态为pending或增加retrying状态  
  
### B2. DockerSandbox: CPU限制不严格  
- **位置**: DockerSandbox.java:198-202  
- **严重度**: high / security  
- **描述**: 同时设置withCpuCount(1L)和withNanoCPUs，cgroup v2下可能冲突；恶意死循环代码可能占满宿主机CPU  
- **修复**: 仅保留withNanoCPUs并添加withCpuPeriod/withCpuQuota  
 
### B3. DockerSandbox: 编译超时计算错误  
- **位置**: DockerSandbox.java:105  
- **严重度**: high / logic  
- **描述**: 编译超时=timeLimit+1000ms，比运行超时还短，应使用独立配置项  
- **修复**: 使用独立配置项judge.compile-timeout，默认30秒  
  
### B4. JudgeDlxConsumer: 死信消息无ACK/NACK  
- **位置**: JudgeDlxConsumer.java:36-88  
- **严重度**: high / logic  
- **描述**: 异常路径下消息可能被反复投递导致死信队列堆积  
- **修复**: 添加显式basicAck和异常时的basicNack  
  
### B5. JudgeConsumer: 重试消息可能丢失  
- **位置**: JudgeConsumer.java:94-101  
- **严重度**: high / logic  
- **描述**: convertAndSend成功后立即ACK原消息，broker崩溃时消息丢失  
- **修复**: 使用publisher confirm模式  
  
### B6. JudgeConsumer: retry-count在特定场景下不递增  
- **位置**: JudgeConsumer.java:85-109  
- **严重度**: high / logic  
- **描述**: 从header读取retryCount+1后设置到新消息，但并发消费时多实例可能各自从0开始计数  
- **修复**: 使用message death count或Redis计数器作为重试次数权威来源  
 
## Warning 问题  
  
### W1. Sandbox异常状态码不当  
- JudgeServiceImpl.java:95 Sandbox异常设为re，应为system_error  
### W2. StatsCollectedException滥用  
- DockerSandbox.java:274 用异常传递异步结果，建议用CompletableFuture  
### W3. WebSocket synchronized多余  
- JudgeWebSocketHandler.java:155 session.sendMessage本身线程安全  
### W4. 沙箱@Component注解未使用  
- JudgeServiceImpl.java:155 通过new实例化绕过Spring容器  
### W5. 限流仅基于userId  
- SubmitController.java:89 建议增加IP维度  
### W6. countByUser无鉴权  
- JudgeResultController.java:72 需添加JWT校验  
### W7. MLE判定依赖stats  
- DockerSandbox.java:301 stats失败时memoryUsed=0，MLE失效，需增加exitCode 137判定  
### W8. WS推送失败无补偿  
- JudgeConsumer.java:149 推送失败仅记日志，应发MQ到通知队列  
 
## Info 问题  
  
- **I1**: CppSandbox 编译缺少 -Wall -Werror  
- **I2**: PythonSandbox RLIMIT_AS限制虚拟内存而非物理内存  
- **I3**: DockerSandbox 测试用例串行执行，大量用例时可能慢  
- **I4**: WebSocketConfig setAllowedOrigins硬编码  
  
## Rules 演进建议  
  
1. **统一异常处理规范**: 建议在AGENTS.md中增加判题状态码映射表，明确各异常场景对应的status  
2. **Docker安全加固规范**: 建议增加沙箱安全配置checklist（CPU/内存/网络/文件系统/用户隔离）  
3. **MQ可靠性规范**: 建议增加MQ消息可靠性最佳实践（publisher confirm、消费幂等、死信处理）  
  
## 最终结论  
  
**审查未通过**。发现 6 个 Blocker 问题需修复。编译验证因Maven不可用跳过。  
  
控制权交回 PM。 

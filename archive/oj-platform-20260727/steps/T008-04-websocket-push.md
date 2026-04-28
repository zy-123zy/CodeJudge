---
harness:
  doc_id: "docs/steps/oj-platform/T008-04-websocket-push"
  status: "completed"
  version: 1
  task_id: "T008"
  step_index: 4
  step_name: "WebSocket 实时推送与结果查询"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-modules/oj-judge/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-modules/oj-judge/src/main/java/com/example/judge/ws/WebSocketConfig.java"
        - "oj-modules/oj-judge/src/main/java/com/example/judge/ws/JudgeWebSocketHandler.java"
        - "oj-modules/oj-judge/src/main/java/com/example/judge/controller/WebSocketController.java"
      modify:
        - "oj-modules/oj-judge/src/main/java/com/example/judge/mq/JudgeConsumer.java"
        - "oj-modules/oj-judge/src/main/java/com/example/judge/service/impl/JudgeServiceImpl.java"
      delete: []
    forbidden_dirs:
      - "oj-modules/oj-system/"
      - "oj-modules/oj-job/"
      - "oj-modules/oj-friend/"
      - "oj-gateway/"
      - "oj-api/"
      - "oj-common/"
  thresholds:
    max_files: 5
    max_lines: 250
  todo_list:
    - id: "TODO-01"
      content: "创建 WebSocketConfig：注册 WebSocketHandler 到路径 /ws/judge/{submissionId}，支持 SockJS 降级方案，配置跨域 allowedOrigins=\"*\""
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-judge/src/main/java/com/example/judge/ws/WebSocketConfig.java"
      unit_test_todo_ids: []
    - id: "TODO-02"
      content: "创建 JudgeWebSocketHandler（extends TextWebSocketHandler）：afterConnectionEstablished（从 URI 提取 submissionId 参数，接收 token 查询参数验证 JWT，维护 ConcurrentHashMap<submissionId, Set<WebSocketSession>> 连接池，限制单用户单连接）、handleTextMessage（接收前端心跳 PONG 回复 PONG 保持连接）、afterConnectionClosed（清理连接池）、sendJudgeResult(submissionId, JudgeResult) 推送方法（JSON 序列化推送 status/timeUsed/memoryUsed/passedCases/totalCases/errorInfo）；配置空闲超时 5 分钟自动断开"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-judge/src/main/java/com/example/judge/ws/JudgeWebSocketHandler.java"
      unit_test_todo_ids: []
    - id: "TODO-03"
      content: "创建 WebSocketController：GET /submission/{id}（查询判题结果，JWT 校验只能查自己的提交）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-judge/src/main/java/com/example/judge/controller/WebSocketController.java"
      unit_test_todo_ids: []
    - id: "TODO-04"
      content: "扩充 JudgeConsumer/JudgeServiceImpl：判题结果产生后调用 JudgeWebSocketHandler.sendJudgeResult() 推送到对应 submissionId 的 WS 连接；发送 MQ routingKey=judge.result.notify 通知"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-judge/src/main/java/com/example/judge/mq/JudgeConsumer.java"
        - "oj-modules/oj-judge/src/main/java/com/example/judge/service/impl/JudgeServiceImpl.java"
      unit_test_todo_ids: []
    - id: "TODO-05"
      content: "编写单元测试覆盖 WebSocket 连接/鉴权/推送/心跳/断连/结果查询"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: []
  checkpoint:
    last_completed_todo_idx: 4
    generated_files:
      - "oj-modules/oj-judge/src/main/java/com/example/judge/ws/WebSocketConfig.java"
      - "oj-modules/oj-judge/src/main/java/com/example/judge/ws/JudgeWebSocketHandler.java"
      - "oj-modules/oj-judge/src/main/java/com/example/judge/controller/WebSocketController.java"
      - "oj-modules/oj-judge/src/test/java/com/example/judge/ws/JudgeWebSocketHandlerTest.java"
---

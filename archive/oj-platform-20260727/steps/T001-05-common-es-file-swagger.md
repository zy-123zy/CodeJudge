---
harness:
  doc_id: "docs/steps/oj-platform/T001-05-common-es-file-swagger"
  status: "completed"
  version: 3
  task_id: "T001"
  step_index: 5
  step_name: "oj-common ES/OSS/Swagger 配置"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-common/oj-common-elsticsearch/src/main/java/"
      - "oj-common/oj-common-file/src/main/java/"
      - "oj-common/oj-common-swagger/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-common/oj-common-elsticsearch/src/main/java/com/example/common/es/config/EsConfig.java"
        - "oj-common/oj-common-file/src/main/java/com/example/common/file/config/OssConfig.java"
        - "oj-common/oj-common-file/src/main/java/com/example/common/file/util/OssUtil.java"
        - "oj-common/oj-common-swagger/src/main/java/com/example/common/swagger/config/SwaggerConfig.java"
      modify: []
      delete: []
    forbidden_dirs:
      - "oj-modules/"
      - "oj-gateway/"
      - "oj-api/"
  thresholds:
    max_files: 4
    max_lines: 200
  todo_list:
    - id: "TODO-01"
      content: "创建 EsConfig：配置 ElasticsearchClient Bean（连接地址从 Nacos 配置读取）、创建索引操作工具方法"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-common/oj-common-elsticsearch/src/main/java/com/example/common/es/config/EsConfig.java"
      unit_test_todo_ids: []
    - id: "TODO-02"
      content: "创建 OssConfig（读取 accessKey/secretKey/bucket/endpoint 配置）+ OssUtil（upload/download/delete/generatePresignedUrl）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-common/oj-common-file/src/main/java/com/example/common/file/config/OssConfig.java"
        - "oj-common/oj-common-file/src/main/java/com/example/common/file/util/OssUtil.java"
      unit_test_todo_ids: ["TODO-02-UT"]
    - id: "TODO-03"
      content: "创建 SwaggerConfig：GroupedOpenAPI 按模块分组（system/judge）、配置 API 信息（title/version/description）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-common/oj-common-swagger/src/main/java/com/example/common/swagger/config/SwaggerConfig.java"
      unit_test_todo_ids: []
    - id: "TODO-04"
      content: "编写 OSS 工具类单元测试（mock OSS 客户端验证上传/下载逻辑）"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: ["TODO-02-UT"]
  checkpoint:
    last_completed_todo_idx: 3
    generated_files:
      - "oj-common/oj-common-elsticsearch/src/main/java/com/example/common/es/config/EsConfig.java"
      - "oj-common/oj-common-file/src/main/java/com/example/common/file/config/OssConfig.java"
      - "oj-common/oj-common-file/src/main/java/com/example/common/file/util/OssUtil.java"
      - "oj-common/oj-common-swagger/src/main/java/com/example/common/swagger/config/SwaggerConfig.java"
      - "oj-common/oj-common-file/src/test/java/com/example/common/file/util/OssUtilTest.java"
---

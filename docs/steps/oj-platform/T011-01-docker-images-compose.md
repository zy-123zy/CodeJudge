---
harness:
  doc_id: "docs/steps/oj-platform/T011-01-docker-images-compose"
  status: "completed"
  version: 1
  task_id: "T011"
  step_index: 1
  step_name: "判题 Docker 镜像与 docker-compose 中间件编排"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "docker/"
      - "tests/"
    allowed_files:
      create:
        - "docker/judge-java/Dockerfile"
        - "docker/judge-cpp/Dockerfile"
        - "docker/judge-python/Dockerfile"
        - "docker-compose.yml"
      modify: []
      delete: []
    forbidden_dirs:
      - "oj-common/"
      - "oj-modules/"
      - "oj-gateway/"
      - "oj-api/"
      - "oj-frontend/"
  thresholds:
    max_files: 4
    max_lines: 200
  todo_list:
    - id: "TODO-01"
      content: "编写判题 Docker 镜像 Dockerfile：Java（FROM openjdk:17-slim, RUN adduser nobody user, WORKDIR /app, 安全限制非 root）、C++（FROM gcc:11, RUN adduser nobody, WORKDIR /app）、Python3（FROM python:3.10-slim, RUN adduser nobody + pip install --no-cache-dir resource, WORKDIR /app），全部镜像锁定版本号不用 latest"
      type: "code"
      status: "completed"
      files_touched:
        - "docker/judge-java/Dockerfile"
        - "docker/judge-cpp/Dockerfile"
        - "docker/judge-python/Dockerfile"
      unit_test_todo_ids: []
    - id: "TODO-02"
      content: "编写 docker-compose.yml：中间件编排（MySQL 8 服务 3306 端口挂载数据卷 init sql、Nacos 2.2.0 standalone 模式 8848 端口、Redis 7 6379 端口+密码配置、RabbitMQ 3-management 5672/15672 端口、Elasticsearch 8 9200 端口+IK 分词插件已安装），healthcheck 依赖检查，网络桥接 oj-net"
      type: "code"
      status: "completed"
      files_touched:
        - "docker-compose.yml"
      unit_test_todo_ids: []
  checkpoint:
    last_completed_todo_idx: 1
    generated_files:
      - "docker/judge-java/Dockerfile"
      - "docker/judge-cpp/Dockerfile"
      - "docker/judge-python/Dockerfile"
      - "docker-compose.yml"
---

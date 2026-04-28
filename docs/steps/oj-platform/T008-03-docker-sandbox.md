---
harness:
  doc_id: "docs/steps/oj-platform/T008-03-docker-sandbox"
  status: "completed"
  version: 1
  task_id: "T008"
  step_index: 3
  step_name: "Docker Sandbox 判题沙箱实现"
  developer: "DEV-01"
  scope:
    allowed_dirs:
      - "oj-modules/oj-judge/src/main/java/"
      - "tests/"
    allowed_files:
      create:
        - "oj-modules/oj-judge/src/main/java/com/example/judge/sandbox/DockerSandbox.java"
        - "oj-modules/oj-judge/src/main/java/com/example/judge/sandbox/JavaSandbox.java"
        - "oj-modules/oj-judge/src/main/java/com/example/judge/sandbox/CppSandbox.java"
        - "oj-modules/oj-judge/src/main/java/com/example/judge/sandbox/PythonSandbox.java"
      modify: []
      delete: []
    forbidden_dirs:
      - "oj-modules/oj-system/"
      - "oj-modules/oj-job/"
      - "oj-modules/oj-friend/"
      - "oj-gateway/"
      - "oj-api/"
      - "oj-common/"
  thresholds:
    max_files: 4
    max_lines: 300
  todo_list:
    - id: "TODO-01"
      content: "创建 DockerSandbox 抽象基类：docker-java 客户端初始化和注入 DockerClient Bean、定义 execute(code, language, timeLimit, memoryLimit, testCases) 模板方法返回 List<JudgeResult>（含 passed/actualOutput/error/timeUsed/memoryUsed）、容器执行通用步骤（创建临时目录→写入代码文件+输入文件→createContainer 挂载卷+资源限制 HostConfig.withCpuCount/.withMemory/.withMemorySwap/.withNanoCPUs→start+waitForCompletion(timeLimit超时判定TLE)→收集 stdout/stderr/exitCode→收集资源使用 stats→清理容器+临时目录）、安全配置（withUser(\"nobody\")、withNetworkMode(\"none\")、withPrivileged(false)、withReadonlyRootfs(true)）"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-judge/src/main/java/com/example/judge/sandbox/DockerSandbox.java"
      unit_test_todo_ids: []
    - id: "TODO-02"
      content: "创建 JavaSandbox（openjdk:17-slim）：编译步骤 javac Main.java、执行步骤 java -Xmx{memoryLimit}m Main < input.txt、超时判定 timeLimit + 2s Buffer）
创建 CppSandbox（gcc:11）：编译步骤 g++ -O2 -std=c++17 -o main main.cpp、执行步骤 ./main < input.txt
创建 PythonSandbox（python:3.10-slim）：解释执行 python3 -c \"import resource; resource.setrlimit(...); exec(open('main.py').read())\" < input.txt，通过 resource.setrlimit 限制内存"
      type: "code"
      status: "completed"
      files_touched:
        - "oj-modules/oj-judge/src/main/java/com/example/judge/sandbox/JavaSandbox.java"
        - "oj-modules/oj-judge/src/main/java/com/example/judge/sandbox/CppSandbox.java"
        - "oj-modules/oj-judge/src/main/java/com/example/judge/sandbox/PythonSandbox.java"
      unit_test_todo_ids: []
    - id: "TODO-03"
      content: "编写单元测试覆盖 Docker 容器创建/执行/资源限制/超时判定/异常退出"
      type: "test"
      status: "completed"
      files_touched: []
      unit_test_todo_ids: []
  checkpoint:
    last_completed_todo_idx: 2
    generated_files:
      - "oj-modules/oj-judge/src/main/java/com/example/judge/sandbox/DockerSandbox.java"
      - "oj-modules/oj-judge/src/main/java/com/example/judge/sandbox/JavaSandbox.java"
      - "oj-modules/oj-judge/src/main/java/com/example/judge/sandbox/CppSandbox.java"
      - "oj-modules/oj-judge/src/main/java/com/example/judge/sandbox/PythonSandbox.java"
      - "oj-modules/oj-judge/src/test/java/com/example/judge/sandbox/DockerSandboxTest.java"
---

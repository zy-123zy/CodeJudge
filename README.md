# CodeJudge 在线判题平台

CodeJudge 支持按题目或题单练习算法。选择一道题，阅读输入输出要求，提交 Java、C++ 或 Python 代码，即可查看判题结果。每道题首次通过时计入排行榜。

## 功能

- **找题**　按关键词搜索题名和描述，结合难度与标签筛选。输入题名前缀时，搜索框会给出补全建议。
- **练习**　在题单中选择题目，提交代码后由 Docker 容器执行测试用例。
- **排名**　查看总榜、周榜、月榜及题单榜，了解自己的刷题进度。

前端使用 Vue 3、TypeScript 和 Naive UI，后端使用 Java 17 和 Spring Boot。MySQL 保存业务数据，Elasticsearch 提供中文搜索，RabbitMQ 传递判题与索引更新消息，Redis ZSet 维护排名。

## 本地运行

准备 JDK 17、Maven、Node.js、Docker 及支持 `!override` 的 Docker Compose。以下命令在仓库根目录的 PowerShell 中执行。

1. 复制 `.env.example` 为 `.env`，填写本机使用的中间件配置。在根目录创建 `oj-local.properties`，设置 `spring.datasource.url`、`spring.datasource.username` 和 `spring.datasource.password`。默认 MySQL 端口为 13306，默认库名为 `h_oj`。
2. 首次初始化空数据库需要准备项目表结构。Compose 从根目录挂载 `schema-local.sql`，当前仓库未附带此文件。[演示数据](docs/test-data.sql) 用于已建表的演示库。
3. 启动中间件并构建后端。

   ```powershell
   docker compose up -d --build
   .\start-stack-local.ps1
   ```

4. 另开终端启动前端。

   ```powershell
   cd oj-frontend
   npm ci
   npm run dev
   ```

默认前端入口为 [localhost:5173](http://localhost:5173)，后端监听 `127.0.0.1:19201`。运行判题前，在配置好 Docker 的判题环境中从仓库根目录执行 `bash scripts/setup-judge-docker.sh`，构建 Java、C++ 和 Python 镜像。

# 判题沙箱虚拟机部署方案

> 目标：让 oj-judge 通过远程 Docker（Ubuntu 虚拟机）跑通 Java / C++ / Python 三种语言的判题。
>
> 适用场景：本地开发机（Windows）运行 oj-judge，Docker daemon 跑在另一台 Ubuntu VM 上。

## 一、整体架构

```
┌──────────────────────────┐      SSH 隧道（仅 22 端口）     ┌─────────────────────────────┐
│  开发机 (Windows)         │  ◄──────────────────────────► │  Ubuntu VM                   │
│  oj-judge (Java 进程)     │   docker-java → Netty          │  dockerd :127.0.0.1:2375     │
│  DOCKER_HOST=tcp://       │   tcp://127.0.0.1:2375         │  ├─ oj-judge-java            │
│     127.0.0.1:2375        │                                │  ├─ oj-judge-cpp             │
│  连 Nacos/MySQL/MQ/Redis  │                                │  └─ oj-judge-python          │
└──────────────────────────┘                                │  每次判题创建临时容器执行     │
                                                            └─────────────────────────────┘
```

**关键点**：判题容器是临时的 —— 创建 → `docker cp` 代码进去 → 启动跑 → `docker cp` 结果出来 → 删除。
VM 侧只需安装 Docker、备好三个判题镜像、开放 22 端口即可。

判题链路：用户提交 → `SubmitController` → RabbitMQ → `JudgeConsumer` → `JudgeServiceImpl.judge()`
→ `DockerSandbox.execute()`（本次部署的核心） → 更新 submission + 排行榜 + WebSocket 推送。

## 二、前置条件

| 项 | 要求 |
|----|------|
| 虚拟机 | Ubuntu 20.04+，systemd 管理（脚本依赖 systemd） |
| 网络 | 开发机能 SSH 到 VM（22 端口） |
| 权限 | VM 上有 root / sudo 账号 |
| 开发机 | oj-judge 已能正常连接 Nacos / MySQL / RabbitMQ / Redis |

> Nacos / MySQL / MQ / Redis 既可也在该 VM 上（见仓库 `docker-compose.yml`），也可在其它机器，不影响判题沙箱部署。

## 三、VM 侧部署

### 方式 A：一键脚本（推荐）

```bash
# 在仓库根目录，以 root 运行
sudo bash scripts/setup-judge-docker.sh
```

脚本会自动完成：检测 Docker → 让 dockerd 监听 `127.0.0.1:2375` → 构建三个加固版判题镜像（tag 成 `oj-judge-*`）→ 自检 → 打印连接提示。**幂等，可重复执行。**

### 方式 B：手动分步

#### 1. 安装 Docker

```bash
curl -fsSL https://get.docker.com | sh
sudo usermod -aG docker $USER   # 重新登录生效
docker --version
```

#### 2. 让 dockerd 监听回环 2375（SSH 隧道方式，不暴露公网）

```bash
sudo mkdir -p /etc/systemd/system/docker.service.d
sudo tee /etc/systemd/system/docker.service.d/override.conf >/dev/null <<'EOF'
# 2375 为明文无认证端口，仅绑定 127.0.0.1，切勿改成 0.0.0.0 暴露公网。
[Service]
ExecStart=
ExecStart=/usr/bin/dockerd -H fd:// -H tcp://127.0.0.1:2375 containerd:///run/containerd/containerd.sock
EOF
sudo systemctl daemon-reload && sudo systemctl restart docker
ss -lntp | grep 2375   # 应只看到 127.0.0.1:2375
```

> ⚠️ **不要**用 `/etc/docker/daemon.json` 的 `hosts` 配置 —— Ubuntu 的 `docker.service` 已带 `-H fd://`，两者会冲突报错。改 systemd override 才是正解。

#### 3. 构建加固版判题镜像

代码里镜像名是硬编码的，必须保证这三个 `oj-judge-*` 名字在 VM 上存在：

```bash
# 用仓库 docker/judge-*/Dockerfile 构建，tag 成代码使用的 oj-judge-* 镜像名
docker build -t oj-judge-java   -f docker/judge-java/Dockerfile   docker/judge-java
docker build -t oj-judge-cpp    -f docker/judge-cpp/Dockerfile    docker/judge-cpp
docker build -t oj-judge-python -f docker/judge-python/Dockerfile docker/judge-python
docker images | grep -E 'oj-judge'
```

> 也可直接 `docker pull` 官方镜像（更省事），但失去加固版带来的 `/judge` 目录预建与 nobody 写权限 —— **判题会因无法写 `output.txt` 而判 RE**，故推荐用加固版。

## 四、开发机侧配置

### 1. 建立 SSH 隧道

```bash
# Windows Git Bash / PowerShell 均可（需能 ssh 到 VM）
# 把 VM 的 2375 转发到本地 2375
ssh -fN -L 2375:127.0.0.1:2375 <user>@<VM_IP>
```

`-fN`：后台运行、不开远程 shell。隧道需保持，断开后判题将连不上 Docker。

### 2. 配置 DOCKER_HOST（任选一种）

`JudgeConfig` 读取顺序：`docker.host`(Nacos 配置) → `DOCKER_HOST` 环境变量 → 默认 unix socket。

**① 环境变量（最快，本地启动推荐）**
```bash
export DOCKER_HOST=tcp://127.0.0.1:2375   # Git Bash
```
IDEA：Run Configuration → Environment variables 添加 `DOCKER_HOST=tcp://127.0.0.1:2375`。

**② 写进 Nacos（团队共享）**

在 Nacos 的 `oj-judge-local.yaml`（`bootstrap.yml` 中 profile=local、file-extension=yaml）加：
```yaml
docker:
  host: tcp://127.0.0.1:2375
```

### 3. 连通性自检

```bash
docker -H tcp://127.0.0.1:2375 info        # 应显示 VM 的 docker 信息
curl http://127.0.0.1:2375/version | head   # 应返回 JSON
```

## 五、端到端验证

### 1. 单元测试

```bash
mvn -pl oj-modules/oj-judge test -Dtest=DockerSandboxTest
```
该测试为纯 mock，验证镜像名/命令结构未被破坏（通过即说明沙箱配置正确）。

### 2. 真实判题

启动 `OjJudgeApplication`，提交一道含测试用例的题目，观察日志关键行：

- `判题开始, submissionId=...`
- 容器创建 / 启动 / 移除无异常
- `判题完成, status=accepted, time=..ms, memory=..KB`

失败排查优先级：连不上 2375 → 镜像不存在 → nobody 写不了 `/judge`。

## 六、安全注意事项

| 项 | 说明 |
|----|------|
| 2375 明文无认证 | **务必**经 SSH 隧道或仅绑回环，切勿暴露公网。任何能连到 2375 的人都能以 root 执行任意命令。 |
| SSH 隧道 | 开发/演示场景首选 —— VM 只开 22，最省事。 |
| 生产环境 | 应使用 Docker TLS（`2376`）：生成 CA + 证书，dockerd 监听 2376；`JudgeConfig` 改为 `withDockerHost("tcp://host:2376").withDockerTlsVerify(true).withDockerCertPath(...)`。本方案未实现 TLS，仅作指引。 |
| 内网兜底 | 若必须用裸 TCP，用防火墙限源 IP：`sudo ufw allow from <开发机IP> to any port 2375`。 |

## 七、已知坑位与后续优化

| 类别 | 说明 | 本次处理 |
|------|------|----------|
| 镜像名一致性 | 代码硬编码 `oj-judge-*`，加固版须 tag 成同名 | ✅ 脚本/文档已处理 |
| nobody 写权限 | 判题容器以 nobody 运行，需可写 `/judge/output.txt` | ✅ 加固版镜像预建 `/judge` 并 chown |
| CPU 双重限制 | `withCpuCount` + `withNanoCPUs` 同设在 cgroup v2 可能冲突 | ✅ 已删除 `withCpuCount`，仅保留 `withNanoCPUs` |
| Python `resource` | 原加固版 `pip install resource` 是错的（内置模块） | ✅ 已删除 |
| MLE 检测偏弱 | 容器停止后 `stats` 采样内存可能不准，未单独判定 exitCode 137(OOM) | ⏳ 后续优化 |
| 编译超时计算 | 当前编译超时 = 运行 timeLimit+1s，偏短 | ⏳ 后续引入 `judge.compile-timeout` 独立配置 |
| MQ 可靠性 | 重试 header 并发计数、publisher confirm、死信 ACK 等（见 `docs/reviews/review-judge-module-2025-01-21.md`） | ⏳ 后续优化，本次不动状态机/MQ 逻辑 |

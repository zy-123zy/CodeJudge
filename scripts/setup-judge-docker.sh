#!/usr/bin/env bash
# ============================================================================
# H-OJ 判题沙箱 VM 侧一键部署脚本
#
# 在 Ubuntu 虚拟机上以 root（或 sudo）运行：
#   sudo bash scripts/setup-judge-docker.sh
#
# 作用：
#   1) 检测 Docker 是否安装
#   2) 让 dockerd 额外监听 127.0.0.1:2375（仅回环，配合 SSH 隧道使用，不暴露公网）
#   3) 构建三个加固版判题镜像，tag 成 oj-judge 代码使用的 oj-judge-* 镜像名：
#        oj-judge-java / oj-judge-cpp / oj-judge-python
#   4) 自检并打印开发机侧连接提示
#
# 说明：本脚本幂等，可重复执行。仅在 systemd 管理 docker 的 Linux 上生效。
# ============================================================================
set -euo pipefail

# ---------- 颜色输出 ----------
C_GREEN='\033[0;32m'; C_YELLOW='\033[1;33m'; C_RED='\033[0;31m'; C_RESET='\033[0m'
info()  { echo -e "${C_GREEN}[INFO]${C_RESET} $*"; }
warn()  { echo -e "${C_YELLOW}[WARN]${C_RESET} $*"; }
fatal() { echo -e "${C_RED}[FATAL]${C_RESET} $*" >&2; exit 1; }

# ---------- 0. 前置检查 ----------
[ "$(id -u)" -eq 0 ] || fatal "请使用 root 或 sudo 运行：sudo bash $0"
command -v systemctl >/dev/null 2>&1 || fatal "未检测到 systemctl，本脚本仅支持 systemd Linux（如 Ubuntu）"

# 脚本所在目录（用于定位 docker/judge-* Dockerfile）
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
DOCKER_DIR="${REPO_ROOT}/docker"

# ---------- 1. 检测 Docker ----------
install_docker_hint() {
    cat >&2 <<EOF
${C_YELLOW}[FATAL]${C_RESET} 未检测到 docker，请先安装：
  curl -fsSL https://get.docker.com | sh
  sudo usermod -aG docker \$USER   # 重新登录生效
安装后重新运行本脚本。
EOF
    exit 1
}
command -v docker >/dev/null 2>&1 || install_docker_hint
info "Docker 已安装：$(docker --version)"

# ---------- 2. 让 dockerd 监听 127.0.0.1:2375（SSH 隧道方式）----------
OVERRIDE_DIR="/etc/systemd/system/docker.service.d"
OVERRIDE_FILE="${OVERRIDE_DIR}/override.conf"
mkdir -p "${OVERRIDE_DIR}"

# 幂等：写一份固定的 override（fd:// 保留默认 + 回环 TCP）
cat > "${OVERRIDE_FILE}" <<'EOF'
# H-OJ judge sandbox: 让 dockerd 额外监听回环 2375，供开发机经 SSH 隧道连接。
# 2375 为明文无认证端口，仅绑定 127.0.0.1，切勿改成 0.0.0.0 暴露公网。
[Service]
ExecStart=
ExecStart=/usr/bin/dockerd -H fd:// -H tcp://127.0.0.1:2375 containerd:///run/containerd/containerd.sock
EOF
info "已写入 systemd override：${OVERRIDE_FILE}"

systemctl daemon-reload
systemctl restart docker
info "dockerd 已重启，现在监听 fd:// 与 127.0.0.1:2375"

# ---------- 3. 构建加固版判题镜像（tag 成代码使用的 oj-judge-* 镜像名）----------
build_image() {
    local lang="$1" dockerfile="$2" target_tag="$3"
    if [ ! -f "${dockerfile}" ]; then
        fatal "未找到 Dockerfile：${dockerfile}（请确认仓库完整）"
    fi
    info "构建 ${lang} 判题镜像 → ${target_tag}"
    docker build -t "${target_tag}" -f "${dockerfile}" "${REPO_ROOT}/docker/judge-${lang}"
    info "${target_tag} 构建完成"
}

build_image java   "${DOCKER_DIR}/judge-java/Dockerfile"   "oj-judge-java"
build_image cpp    "${DOCKER_DIR}/judge-cpp/Dockerfile"    "oj-judge-cpp"
build_image python "${DOCKER_DIR}/judge-python/Dockerfile" "oj-judge-python"

# ---------- 4. 自检 ----------
echo
info "========== 自检 =========="

# 4.1 docker info
if ! docker info >/dev/null 2>&1; then
    warn "docker info 执行失败，请检查 dockerd 是否正常启动：systemctl status docker"
else
    info "docker daemon 正常"
fi

# 4.2 2375 仅监听回环
if ss -lntp 2>/dev/null | grep -q ':2375'; then
    if ss -lntp 2>/dev/null | grep ':2375' | grep -q '0.0.0.0'; then
        warn "2375 绑定了 0.0.0.0，存在公网暴露风险，请检查 override.conf"
    else
        info "2375 已监听（仅回环，安全）"
    fi
else
    warn "未检测到 2375 监听，开发机将无法连接（检查 dockerd 是否启动）"
fi

# 4.3 三个判题镜像存在
miss=0
for img in oj-judge-java oj-judge-cpp oj-judge-python; do
    if docker image inspect "${img}" >/dev/null 2>&1; then
        info "镜像就绪：${img}"
    else
        warn "镜像缺失：${img}"
        miss=1
    fi
done
[ "${miss}" -eq 0 ] && info "全部判题镜像就绪" || warn "存在缺失镜像，判题可能失败"

# ---------- 5. 开发机侧连接提示 ----------
VM_IP="$(hostname -I 2>/dev/null | awk '{print $1}')"
[ -z "${VM_IP}" ] && VM_IP="<VM_IP>"

cat <<EOF

${C_GREEN}==========================================${C_RESET}
${C_GREEN} VM 侧部署完成！${C_RESET}
${C_GREEN}==========================================${C_RESET}

在【开发机】上执行以下两步：

1) 建立 SSH 隧道，把 VM 的 2375 转发到本地（VM 仅需开放 22 端口）：
   ssh -fN -L 2375:127.0.0.1:2375 <user>@${VM_IP}

2) 设置 DOCKER_HOST 指向本地转发端口（任选一种）：
   export DOCKER_HOST=tcp://127.0.0.1:2375        # Git Bash / 终端
   # 或在 IDEA Run Configuration → Environment variables 添加：
   #   DOCKER_HOST=tcp://127.0.0.1:2375

3) 连通性自检：
   docker -H tcp://127.0.0.1:2375 info            # 应显示 VM 的 docker 信息
   curl http://127.0.0.1:2375/version | head       # 应返回 JSON

详见 docs/deploy/judge-sandbox-vm.md。
EOF

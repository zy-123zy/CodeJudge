FROM gcc:11

# 安装基本工具并创建判题工作目录（procps 用于沙箱内资源采样）
RUN apt-get update && apt-get install -y --no-install-recommends \
    procps \
    && rm -rf /var/lib/apt/lists/* \
    && mkdir -p /judge && chown nobody:nogroup /judge

WORKDIR /judge

# 以非 root 用户运行用户代码（基础镜像已自带 nobody 用户，无需 adduser）
USER nobody

# 默认命令
CMD ["/bin/bash"]

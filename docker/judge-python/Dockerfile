FROM python:3.10-slim

# 创建判题工作目录并归属给非特权用户
# （resource 是 Python 内置模块，无需 pip install；CONTAINER_WORKDIR=/judge）
RUN mkdir -p /judge && chown nobody:nogroup /judge

WORKDIR /judge

# 以非 root 用户运行用户代码（基础镜像已自带 nobody 用户，无需 adduser）
USER nobody

# 默认命令
CMD ["/bin/bash"]

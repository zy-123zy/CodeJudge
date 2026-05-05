FROM eclipse-temurin:17-jdk

# 创建判题工作目录并归属给非特权用户
# （基础镜像已自带 nobody 用户，无需 adduser；CONTAINER_WORKDIR=/judge，沙箱须让 nobody 可写 output.txt/error.txt）
RUN mkdir -p /judge && chown nobody:nogroup /judge

WORKDIR /judge

# 以非 root 用户运行用户代码
USER nobody

# 默认命令
CMD ["/bin/bash"]

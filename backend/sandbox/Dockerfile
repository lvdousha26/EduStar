# OJ 判题沙箱 — 最小化 Linux 容器
# 构建: docker build -t edustar/sandbox:latest .
FROM debian:bookworm-slim

RUN apt-get update && apt-get install -y --no-install-recommends \
    libstdc++6 \
    libgcc-s1 \
    && rm -rf /var/lib/apt/lists/*

RUN useradd -m -u 1000 runner
USER runner
WORKDIR /work

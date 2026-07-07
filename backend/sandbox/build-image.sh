#!/bin/bash
# 构建 OJ 判题沙箱 Docker 镜像
docker build -t edustar/sandbox:latest "$(dirname "$0")"

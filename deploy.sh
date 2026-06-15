#!/usr/bin/env bash
# 一键部署：拉取代码 -> 打包 -> 停止旧实例 -> 启动新实例
set -euo pipefail

APP_HOME="$(cd "$(dirname "$0")" && pwd)"
cd "$APP_HOME"
PROFILE="${SPRING_PROFILES_ACTIVE:-prod}"

echo "==> [1/4] 拉取最新代码 ..."
if [ -d .git ]; then
  git pull --ff-only || echo "git pull 失败/跳过，使用当前本地代码继续。"
fi

echo "==> [2/4] 构建打包 (profile=$PROFILE, 跳过测试) ..."
if [ -x ./mvnw ]; then
  ./mvnw -B -P"$PROFILE" clean package -DskipTests
else
  mvn -B -P"$PROFILE" clean package -DskipTests
fi

echo "==> [3/4] 停止旧实例 ..."
bash "${APP_HOME}/stop.sh" || true

echo "==> [4/4] 启动新实例 ..."
SPRING_PROFILES_ACTIVE="$PROFILE" bash "${APP_HOME}/start.sh"

echo "部署完成。"

#!/usr/bin/env bash
# 启动博客应用（jar 直接部署方式，Docker 部署请使用 docker compose）
set -euo pipefail

APP_NAME="my-blog"
APP_HOME="$(cd "$(dirname "$0")" && pwd)"
JAR="${APP_HOME}/target/${APP_NAME}.jar"
PID_FILE="${APP_HOME}/${APP_NAME}.pid"
LOG_DIR="${APP_HOME}/logs"
PROFILE="${SPRING_PROFILES_ACTIVE:-prod}"
JAVA_OPTS="${JAVA_OPTS:--Xms256m -Xmx512m -XX:+UseG1GC -Dfile.encoding=UTF-8}"

mkdir -p "$LOG_DIR"

if [ -f "$PID_FILE" ] && kill -0 "$(cat "$PID_FILE")" 2>/dev/null; then
  echo "$APP_NAME 已在运行 (PID $(cat "$PID_FILE"))，无需重复启动。"
  exit 0
fi

if [ ! -f "$JAR" ]; then
  echo "未找到可执行 jar: $JAR" >&2
  echo "请先执行: mvn -Pprod clean package -DskipTests" >&2
  exit 1
fi

echo "正在启动 $APP_NAME (profile=$PROFILE) ..."
nohup java $JAVA_OPTS -jar "$JAR" --spring.profiles.active="$PROFILE" \
  > "${LOG_DIR}/startup.log" 2>&1 &
echo $! > "$PID_FILE"
echo "已启动。PID=$(cat "$PID_FILE")，日志: ${LOG_DIR}/startup.log"

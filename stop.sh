#!/usr/bin/env bash
# 停止博客应用：优先优雅停止，超时后强制结束
set -euo pipefail

APP_NAME="my-blog"
APP_HOME="$(cd "$(dirname "$0")" && pwd)"
PID_FILE="${APP_HOME}/${APP_NAME}.pid"

if [ ! -f "$PID_FILE" ]; then
  echo "$APP_NAME 未在运行（无 PID 文件）。"
  exit 0
fi

PID="$(cat "$PID_FILE")"
if ! kill -0 "$PID" 2>/dev/null; then
  echo "进程 $PID 已不存在，清理 PID 文件。"
  rm -f "$PID_FILE"
  exit 0
fi

echo "正在停止 $APP_NAME (PID $PID) ..."
kill "$PID"

# 最多等待 30 秒优雅退出
for _ in $(seq 1 30); do
  if ! kill -0 "$PID" 2>/dev/null; then
    rm -f "$PID_FILE"
    echo "已停止。"
    exit 0
  fi
  sleep 1
done

echo "优雅停止超时，强制结束 (kill -9 $PID)。"
kill -9 "$PID" 2>/dev/null || true
rm -f "$PID_FILE"
echo "已强制停止。"

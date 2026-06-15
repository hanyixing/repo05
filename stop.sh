#!/bin/bash
# ===== 优雅停止 Spring Boot 博客应用 =====

APP_NAME="my-blog"
JAR_NAME="my-blog-4.0.0-SNAPSHOT.jar"

# 查找进程 ID
PID=$(pgrep -f "$JAR_NAME" || true)

if [ -z "$PID" ]; then
    echo "$APP_NAME 未在运行"
    exit 0
fi

echo "正在停止 $APP_NAME (PID: $PID)..."

# 发送 SIGTERM 信号进行优雅关闭
kill "$PID"

# 等待优雅关闭（最多 30 秒）
TIMEOUT=30
while [ $TIMEOUT -gt 0 ]; do
    if ! pgrep -f "$JAR_NAME" > /dev/null 2>&1; then
        echo "$APP_NAME 已停止"
        exit 0
    fi
    sleep 1
    TIMEOUT=$((TIMEOUT - 1))
    if [ $((TIMEOUT % 5)) -eq 0 ]; then
        echo "等待关闭中... 剩余 ${TIMEOUT}s"
    fi
done

# 超时则强制终止
echo "优雅关闭超时，强制终止 $APP_NAME..."
kill -9 "$PID" 2>/dev/null || true
echo "$APP_NAME 已强制停止"

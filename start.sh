#!/bin/bash
# ===== 启动 Spring Boot 博客应用 =====

set -e

APP_NAME="my-blog"
JAR_NAME="my-blog-4.0.0-SNAPSHOT.jar"
JAR_PATH="target/$JAR_NAME"
PROFILE="${SPRING_PROFILES_ACTIVE:-prod}"
LOG_PATH="${LOG_PATH:-./logs}"

# 创建日志目录
mkdir -p "$LOG_PATH"

# 检查 JAR 文件是否存在
if [ ! -f "$JAR_PATH" ]; then
    echo "错误: 未找到 $JAR_PATH，请先执行 'mvn package' 构建"
    exit 1
fi

# 检查是否已在运行
if pgrep -f "$JAR_NAME" > /dev/null 2>&1; then
    echo "$APP_NAME 已在运行 (PID: $(pgrep -f "$JAR_NAME"))"
    exit 1
fi

echo "正在启动 $APP_NAME..."
echo "Profile: $PROFILE"
echo "JAR: $JAR_PATH"

# 后台启动应用
nohup java \
    -Xms512m \
    -Xmx1024m \
    -XX:+UseG1GC \
    -jar "$JAR_PATH" \
    --spring.profiles.active="$PROFILE" \
    > "$LOG_PATH/startup.log" 2>&1 &

APP_PID=$!

echo "$APP_NAME 启动成功"
echo "PID: $APP_PID"
echo "日志: tail -f $LOG_PATH/startup.log"
echo "访问: http://localhost:28083"

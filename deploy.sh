#!/bin/bash
# ===== 一键部署 Spring Boot 博客应用 =====

set -e

APP_NAME="my-blog"
PROFILE="${SPRING_PROFILES_ACTIVE:-prod}"

echo "=========================================="
echo "  部署 $APP_NAME"
echo "  Profile: $PROFILE"
echo "=========================================="
echo ""

# Step 1: 停止现有应用
echo "[1/4] 停止现有应用..."
./stop.sh || true
echo ""

# Step 2: Maven 构建
echo "[2/4] Maven 构建中..."
mvn clean package -P"$PROFILE" -DskipTests
echo ""

# Step 3: 启动应用
echo "[3/4] 启动应用..."
./start.sh
echo ""

# Step 4: 验证部署
echo "[4/4] 验证部署..."
sleep 5

JAR_NAME="my-blog-4.0.0-SNAPSHOT.jar"
if pgrep -f "$JAR_NAME" > /dev/null 2>&1; then
    echo "部署成功"
    echo "应用运行在 http://localhost:28083"
    echo ""
    echo "检查状态: curl http://localhost:28083"
    echo "查看日志: tail -f logs/startup.log"
else
    echo "部署失败"
    echo "请检查 logs/startup.log 查看错误信息"
    exit 1
fi

echo ""
echo "=========================================="
echo "  部署完成"
echo "=========================================="

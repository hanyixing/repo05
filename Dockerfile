# ===== 多阶段构建 Spring Boot 博客应用 =====

# Stage 1: 使用 Maven 构建
FROM maven:3.8.6-openjdk-8-slim AS build
WORKDIR /app

# 先复制 pom.xml，利用 Docker 层缓存加速依赖下载
COPY pom.xml .
RUN mvn dependency:go-offline -B

# 复制源码并构建
COPY src ./src
RUN mvn clean package -DskipTests -Pprod -B

# Stage 2: 精简 JRE 运行时
FROM openjdk:8-jre-slim

LABEL maintainer="blog@example.com"
LABEL description="Spring Boot Blog Application"

WORKDIR /app

# 创建非 root 用户（安全最佳实践）
RUN groupadd -r spring && useradd -r -g spring spring

# 创建上传目录和日志目录
RUN mkdir -p /opt/deploy/upload /app/logs && \
    chown -R spring:spring /app /opt/deploy/upload

# 从构建阶段复制 jar
COPY --from=build /app/target/*.jar app.jar

# 安装 curl 用于健康检查
RUN apt-get update && apt-get install -y --no-install-recommends curl && \
    rm -rf /var/lib/apt/lists/*

# 切换到非 root 用户
USER spring:spring

# 暴露应用端口
EXPOSE 28083

# JVM 参数：容器感知 + 内存比例控制
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"

# 健康检查
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD curl -f http://localhost:28083/ || exit 1

# 启动应用
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar --spring.profiles.active=${SPRING_PROFILES_ACTIVE:-prod}"]

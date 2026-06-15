# syntax=docker/dockerfile:1
# ===== 构建阶段：使用 Maven + JDK8 编译打包 =====
FROM maven:3.8-eclipse-temurin-8 AS build
WORKDIR /build
# 先拷贝 pom 预拉取依赖，利用 Docker 层缓存加速后续构建
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
# 再拷贝源码并打包（测试在 CI 中执行，镜像构建阶段跳过测试以保证可离线/无DB构建）
COPY src ./src
RUN mvn -B -q -Pprod clean package -DskipTests

# ===== 运行阶段：仅包含 JRE 与可执行 jar，体积更小更安全 =====
FROM eclipse-temurin:8-jre
LABEL org.opencontainers.image.title="my-blog" \
      org.opencontainers.image.description="Personal blog system (Spring Boot)" \
      org.opencontainers.image.source="http://13blog.site"

# 时区、默认激活的环境、JVM 参数（可在运行时通过 -e 覆盖）
ENV TZ=Asia/Shanghai \
    SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-Xms256m -Xmx512m -XX:+UseG1GC -Dfile.encoding=UTF-8"

WORKDIR /app
# 以非 root 用户运行，并准备日志与上传目录（上传路径见 Constants.FILE_UPLOAD_DIC）
RUN groupadd -r blog && useradd -r -g blog blog \
    && mkdir -p /app/logs /opt/deploy/upload \
    && chown -R blog:blog /app /opt/deploy/upload

COPY --from=build /build/target/my-blog.jar /app/my-blog.jar
RUN chown blog:blog /app/my-blog.jar
USER blog

EXPOSE 28083

# 通过 bash /dev/tcp 探测端口，无需在镜像内额外安装 curl/wget
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD bash -c 'exec 3<>/dev/tcp/127.0.0.1/28083' || exit 1

# 使用 sh -c 以便展开 JAVA_OPTS；SPRING_PROFILES_ACTIVE 由 Spring 自动读取
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/my-blog.jar"]

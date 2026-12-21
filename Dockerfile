# syntax=docker/dockerfile:1
# ============================================================
# 三阶段构建：
# 1) 在 node:20-slim 中构建 Vue 前端
# 2) 在 maven 镜像中合并前端产物并打包 Spring Boot JAR
# 3) 在 JRE 镜像中运行 JAR
# ============================================================

# ---------- Stage 1：构建 Vue 前端 ----------
FROM node:20-slim AS frontend-build
WORKDIR /build/frontend

# 前端使用 pnpm-lock.yaml 锁定依赖版本，固定在 pnpm 9
RUN npm install -g pnpm@9.15.9

# 先复制依赖清单以复用 Docker 构建缓存
COPY frontend/package.json frontend/pnpm-lock.yaml frontend/pnpm-workspace.yaml ./
RUN pnpm install --frozen-lockfile

# 复制前端源码并执行 Vite 生产构建，产物位于 /build/frontend/dist
COPY frontend/ ./
RUN pnpm build

# ---------- Stage 2：打包 Spring Boot JAR ----------
FROM maven:3.9-eclipse-temurin-21 AS backend-build
WORKDIR /build/backend

# 复制 backend/ 下的 Maven 工程
COPY backend/pom.xml ./
COPY backend/src ./src

# 将 Stage 1 的 Vue 构建产物复制到 Spring Boot 静态资源目录（/app/ 部署路径）
COPY --from=frontend-build /build/frontend/dist/ ./src/main/resources/static/app/

# 打包可执行 JAR；单元测试不放入镜像构建流程
RUN mvn -B -DskipTests clean package

# ---------- Stage 3：运行 Spring Boot ----------
FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app

# 创建上传目录；Compose 会用命名卷挂载该目录以持久化上传文件
RUN mkdir -p /app/uploads
ENV TZ=Asia/Shanghai \
    UPLOAD_DIR=/app/uploads

# 只复制可执行 JAR，不携带 Maven 与 Node 构建工具
COPY --from=backend-build /build/backend/target/lab-reservation-system.jar /app/app.jar

# 对外提供 HTTP 服务
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]

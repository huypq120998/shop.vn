# Build 3 bước, ra MỘT app: Spring Boot phục vụ cả API lẫn trang Vue.

# 1. Build trang Vue thành file tĩnh (HTML, JS, CSS)
FROM node:22-alpine AS web
WORKDIR /web
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# 2. Build Spring Boot, chép trang Vue vào thư mục static để Spring phục vụ
FROM maven:3.9-eclipse-temurin-21 AS api
WORKDIR /api
COPY backend/pom.xml .
RUN mvn -q dependency:go-offline
COPY backend/src src
COPY --from=web /web/dist src/main/resources/static
RUN mvn -q package -DskipTests

# 3. Chỉ giữ Java để chạy, bỏ Node và Maven cho nhẹ
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=api /api/target/shopvn.jar app.jar
# Máy chủ miễn phí ít RAM: cho Java dùng tối đa 75% bộ nhớ của container
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]

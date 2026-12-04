# Stage 1: Build React/Vite frontend
FROM node:22-alpine AS frontend-build
WORKDIR /workspace/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# Stage 2: Build Spring Boot executable JAR (with synced frontend static assets)
FROM eclipse-temurin:21-jdk-alpine AS backend-build
WORKDIR /workspace/backend
COPY backend/gradlew backend/gradlew.bat backend/build.gradle backend/settings.gradle backend/gradle.properties ./
COPY backend/gradle ./gradle
COPY backend/src ./src
COPY --from=frontend-build /workspace/frontend/dist /workspace/frontend/dist
RUN chmod +x ./gradlew && ./gradlew bootJar --no-daemon -x test

# Stage 3: Minimal runtime image
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S appgroup && adduser -S appuser -G appgroup \
    && mkdir -p /app/uploads \
    && chown -R appuser:appgroup /app

COPY --from=backend-build /workspace/backend/build/libs/*.jar /app/app.jar
USER appuser

ENV PORT=8080
ENV UPLOAD_DIR=/app/uploads
ENV UPLOAD_STORAGE=database
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=65.0 -Xss512k"
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
  CMD wget -qO- http://localhost:${PORT}/api/health >/dev/null || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]

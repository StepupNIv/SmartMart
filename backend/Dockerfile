# ============================================================
# Stage 1: Build Stage
# ============================================================
FROM maven:3.9.5-eclipse-temurin-17-alpine AS builder

LABEL maintainer="SmartMart DevOps Team"
LABEL description="SmartMart Grocery Store - Spring Boot Backend"

WORKDIR /app

# Copy pom.xml first for dependency caching
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source code
COPY src ./src

# Build the application (skip tests in Docker build - run separately in CI)
RUN mvn clean package -DskipTests -B

# ============================================================
# Stage 2: Runtime Stage
# ============================================================
FROM eclipse-temurin:17-jre-alpine AS runtime

# Security: run as non-root user
RUN addgroup -g 1001 -S smartmart && \
    adduser -u 1001 -S smartmart -G smartmart

# Install curl for health check
RUN apk add --no-cache curl

# Create log directory
RUN mkdir -p /var/log/smartmart && \
    chown -R smartmart:smartmart /var/log/smartmart

WORKDIR /app

# Copy the built JAR from builder
COPY --from=builder /app/target/smartmart-backend.jar app.jar
COPY --from=builder --chown=smartmart:smartmart /app/target/smartmart-backend.jar app.jar

# Set ownership
RUN chown -R smartmart:smartmart /app

# Switch to non-root user
USER smartmart

# Expose application port
EXPOSE 8080

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD curl -f http://localhost:8080/actuator/health || exit 1

# JVM tuning for containers
ENV JAVA_OPTS="-Xms256m -Xmx512m \
    -XX:+UseContainerSupport \
    -XX:MaxRAMPercentage=75.0 \
    -XX:+UseG1GC \
    -XX:+HeapDumpOnOutOfMemoryError \
    -XX:HeapDumpPath=/var/log/smartmart/heapdump.hprof \
    -Djava.security.egd=file:/dev/./urandom"

# Entry point
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]

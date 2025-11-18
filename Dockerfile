# ---- build stage ----
FROM maven:3.9.8-eclipse-temurin-17 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn -q -B -e -DskipTests dependency:go-offline

COPY src ./src

# Boot jar üret ve "original-*.jar" HARİÇ kalarak kopyala
RUN mvn -q -B -DskipTests package && \
    JAR=$(find target -maxdepth 1 -type f -name "*.jar" ! -name "original-*.jar" | head -n1) && \
    echo "Boot JAR: $JAR" && test -n "$JAR" && cp "$JAR" /app/app.jar

# ---- run stage ----
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Create non-root user for security
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

COPY --from=build /app/app.jar /app/app.jar

# JVM optimization flags for production
# -XX:+UseG1GC: G1 garbage collector (better for low latency)
# -XX:+UseContainerSupport: Use container-aware memory settings
# -XX:MaxRAMPercentage=75.0: Use 75% of container memory for heap
# -XX:+ExitOnOutOfMemoryError: Exit if OOM instead of hanging
# -XX:+AlwaysPreTouch: Pre-touch memory pages on startup
ENV JAVA_OPTS="-XX:+UseG1GC -XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError -XX:+AlwaysPreTouch"

EXPOSE 8080
ENTRYPOINT ["sh","-c","java $JAVA_OPTS -jar /app/app.jar"]

# ---- build stage ----
FROM maven:3.9.8-eclipse-temurin-17 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn -q -B -e -DskipTests dependency:go-offline

COPY src ./src


RUN mvn -q -B -DskipTests package && \
    JAR=$(find target -maxdepth 1 -type f -name "*.jar" ! -name "original-*.jar" | head -n1) && \
    echo "Boot JAR: $JAR" && test -n "$JAR" && cp "$JAR" /app/app.jar


FROM eclipse-temurin:17-jre-alpine
WORKDIR /app


RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

COPY --from=build /app/app.jar /app/app.jar


ENV JAVA_OPTS="-XX:+UseG1GC -XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError -XX:+AlwaysPreTouch"

EXPOSE 8080
ENTRYPOINT ["sh","-c","java $JAVA_OPTS -jar /app/app.jar"]

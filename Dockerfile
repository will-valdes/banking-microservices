FROM eclipse-temurin:17-jdk-alpine AS builder

WORKDIR /workspace

COPY gradlew settings.gradle build.gradle ./
COPY gradle/ gradle/
COPY customer-service/build.gradle customer-service/build.gradle
COPY account-service/build.gradle account-service/build.gradle
COPY customer-service/src/ customer-service/src/
COPY account-service/src/ account-service/src/

ARG SERVICE_MODULE
RUN test "$SERVICE_MODULE" = "customer-service" -o "$SERVICE_MODULE" = "account-service" \
    && chmod +x gradlew \
    && ./gradlew ":${SERVICE_MODULE}:bootJar" --no-daemon -x test

RUN mkdir -p /output \
    && cp "/workspace/${SERVICE_MODULE}/build/libs/${SERVICE_MODULE}-0.0.1-SNAPSHOT.jar" /output/app.jar

FROM eclipse-temurin:17-jre-alpine AS runtime

RUN addgroup -S appgroup && adduser -S -G appgroup appuser
WORKDIR /app
COPY --from=builder --chown=appuser:appgroup /output/app.jar /app/app.jar
USER appuser

EXPOSE 8081 8082
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]

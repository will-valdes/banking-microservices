FROM eclipse-temurin:17-jdk-alpine AS builder

WORKDIR /workspace

COPY gradlew settings.gradle build.gradle ./
COPY gradle/ gradle/
COPY customer-service/build.gradle customer-service/build.gradle
COPY account-service/build.gradle account-service/build.gradle
COPY account-service/src/ account-service/src/

RUN chmod +x gradlew \
    && ./gradlew :account-service:bootJar --no-daemon -x test

FROM eclipse-temurin:17-jre-alpine AS runtime

RUN addgroup -S appgroup && adduser -S -G appgroup appuser
WORKDIR /app
COPY --from=builder --chown=appuser:appgroup \
    /workspace/account-service/build/libs/account-service-0.0.1-SNAPSHOT.jar /app/app.jar
USER appuser

EXPOSE 8082
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]

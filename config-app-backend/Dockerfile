# Stage 1: Build
FROM eclipse-temurin:21-jdk-alpine AS build
RUN apk add --no-cache maven
WORKDIR /app
COPY config-app-backend/pom.xml ./pom.xml
COPY config-app-backend/src ./src
COPY config-app-backend/checkstyle.xml .
COPY config-app-backend/owasp-suppressions.xml .
COPY specs/001-config-app/contracts/config-api.yaml /specs/001-config-app/contracts/config-api.yaml
RUN --mount=type=cache,target=/root/.m2 \
    mvn package -DskipTests -q

# Stage 2: Runtime
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
COPY --from=build /app/target/*.jar app.jar
USER appuser
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=3s --start-period=30s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]

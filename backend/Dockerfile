FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn --batch-mode -DskipTests package

FROM eclipse-temurin:21-jre
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /build/target/tasklink-backend-*.jar ./tasklink.jar
RUN groupadd --system --gid 10001 tasklink \
    && useradd --system --uid 10001 --gid tasklink --no-create-home tasklink
RUN mkdir -p /app/data && chown -R tasklink:tasklink /app
USER tasklink
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=45s CMD curl --fail --silent http://127.0.0.1:8080/api/health || exit 1
ENTRYPOINT ["java", "-jar", "/app/tasklink.jar"]

FROM eclipse-temurin:21-jdk-alpine AS build

WORKDIR /workspace

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x ./mvnw

COPY src/ src/
RUN ./mvnw clean package -DskipTests
RUN cp target/tasklink-backend-*.jar app.jar

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

RUN addgroup -S tasklink \
    && adduser -S tasklink -G tasklink \
    && mkdir -p /app/data \
    && chown -R tasklink:tasklink /app

COPY --from=build --chown=tasklink:tasklink /workspace/app.jar /app/app.jar

USER tasklink

ENV PORT=8080
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "exec java -jar /app/app.jar --server.port=${PORT:-8080}"]

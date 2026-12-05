# Registry manifest digests resolved 2026-12-04; updates require explicit rebuild/reverification.
FROM maven:3.9.11-eclipse-temurin-21-alpine@sha256:922927df2c662cdd47ddb116443d6bec4696cfae3de1a0ddac8fcc7b87ce61ae AS build
WORKDIR /build
COPY pom.xml ./
COPY src ./src
COPY results/phase3/validation/selection-decision.json /build/results/phase3/validation/selection-decision.json
COPY results/phase3/final/decision.json /build/results/phase3/final/decision.json
COPY results/phase3/final/frozen-manifest.json /build/results/phase3/final/frozen-manifest.json
RUN mvn -q verify
FROM eclipse-temurin:21-jre-alpine@sha256:5d7689f47d670aca766b9503a70bccc2d73b4eb9221ae8f714ae958313c4ce70
RUN addgroup -S amme && adduser -S -G amme amme
WORKDIR /app
COPY --from=build /build/target/amme-1.0.0-server.jar /app/server.jar
COPY results/benchmark.json /app/results/benchmark.json
COPY results/phase2/continuation/publication.json /app/results/phase2/continuation/publication.json
COPY results/phase3/validation/selection-decision.json /app/results/phase3/validation/selection-decision.json
COPY results/phase3/final/decision.json /app/results/phase3/final/decision.json
USER amme
ENV SERVER_ADDRESS=0.0.0.0 JAVA_TOOL_OPTIONS="-Xmx256m -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/server.jar"]

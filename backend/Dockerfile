FROM maven:3.9-eclipse-temurin-17 AS build

ARG SERVICE
WORKDIR /workspace
COPY ${SERVICE}/pom.xml ./pom.xml
COPY ${SERVICE}/src ./src
RUN mvn -B -ntp -Dmaven.test.skip=true package
# Pin the instrumentation artifact independently of application dependencies.
RUN mvn -B -ntp org.apache.maven.plugins:maven-dependency-plugin:3.9.0:copy \
    -Dartifact=io.opentelemetry.javaagent:opentelemetry-javaagent:2.22.0 \
    -DoutputDirectory=/otel

FROM eclipse-temurin:17-jre
WORKDIR /app
RUN groupadd --system app && useradd --system --gid app app
COPY --from=build /workspace/target/*.jar /app/app.jar
COPY --from=build /otel/opentelemetry-javaagent-2.22.0.jar /app/opentelemetry-javaagent.jar
# Opt in through the telemetry overlay; normal deployments do not export data.
ENV OTEL_SDK_DISABLED=true
USER app
ENTRYPOINT ["java", "-javaagent:/app/opentelemetry-javaagent.jar", "-jar", "/app/app.jar"]

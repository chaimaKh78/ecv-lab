FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app

# 1. only the dependency list first
COPY pom.xml .
# 2. download all dependencies -> this layer stays cached until pom.xml changes
RUN mvn -B dependency:go-offline

# 3. then the code (changes often)
COPY src ./src
# 4. compile and package into a jar
RUN mvn -B package -DskipTests

# ---------- runtime stage: only what is needed to RUN the app ----------
FROM eclipse-temurin:21.0.6_7-jre-noble

# create an unprivileged system user and group called "app" (needs root, so it comes first)
RUN groupadd --system app && useradd --system --gid app --no-create-home app

WORKDIR /app
COPY --from=build --chown=app:app /app/target/app.jar app.jar
# NEW ① download the OpenTelemetry Java agent (pinned version)
ADD --chown=app:app https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/download/v2.10.0/opentelemetry-javaagent.jar /app/opentelemetry-javaagent.jar

# from here on, everything runs as "app", not root
USER app
# Java must respect the container's memory limit (Kubernetes "limits.memory")
# NEW ② load the agent when Java starts (added to the JVM options you already have)
ENV JAVA_TOOL_OPTIONS="-javaagent:/app/opentelemetry-javaagent.jar -XX:MaxRAMPercentage=75 -XX:+UseSerialGC"
# documentation: this service listens on port 8081
EXPOSE 8081

# start the app (exec form: Java runs as PID 1 and receives stop signals)
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
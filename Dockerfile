FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY pom.xml .
COPY src ./src

RUN --mount=type=cache,target=/root/.m2 \
    set -e; \
    printf '%s\n' \
      '<?xml version="1.0" encoding="UTF-8"?>' \
      '<settings xmlns="http://maven.apache.org/SETTINGS/1.0.0">' \
      '  <mirrors>' \
      '    <mirror>' \
      '      <id>maven-central-gcs</id>' \
      '      <name>Maven Central mirror on Google Cloud Storage</name>' \
      '      <url>https://maven-central.storage-download.googleapis.com/maven2</url>' \
      '      <mirrorOf>central</mirrorOf>' \
      '    </mirror>' \
      '  </mirrors>' \
      '</settings>' > /tmp/mirror-settings.xml; \
    for attempt in 1 2 3 4 5 6; do \
      echo "Maven build attempt $attempt"; \
      if [ "$attempt" -le 4 ]; then settings="-s /tmp/mirror-settings.xml"; else settings=""; fi; \
      if mvn -B -U $settings package -DskipTests \
             -Dmaven.wagon.http.pool=false \
             -Dmaven.wagon.httpconnectionManager.ttlSeconds=25 \
             -Dmaven.wagon.http.retryHandler.count=5 \
             -Dmaven.wagon.rto=60000; then \
        echo "Build succeeded on attempt $attempt"; \
        exit 0; \
      fi; \
      echo "Attempt $attempt failed, retrying in $((attempt * 5)) seconds"; \
      sleep $((attempt * 5)); \
    done; \
    echo "Build failed after 6 attempts"; \
    exit 1

FROM maven:3.9-eclipse-temurin-21 AS runtime
WORKDIR /app

COPY --from=build /workspace/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
FROM eclipse-temurin:25-jdk-jammy AS build
WORKDIR /workspace

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY src/ src/
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw --batch-mode --no-transfer-progress clean verify

FROM eclipse-temurin:25-jdk-jammy AS model-provision
ARG INCLUDE_LOCAL_MODELS=false
WORKDIR /provision
COPY scripts/provision-models.sh ./provision-models.sh
COPY model-notices/ /model-notices/
RUN chmod +x ./provision-models.sh \
    && mkdir -p /models \
    && if [ "$INCLUDE_LOCAL_MODELS" = "true" ]; then \
         apt-get update \
         && apt-get install -y --no-install-recommends curl coreutils \
         && ./provision-models.sh /models \
         && rm -rf /var/lib/apt/lists/*; \
       fi

FROM eclipse-temurin:25-jre-jammy AS runtime
WORKDIR /app
ENV SPRING_PROFILES_ACTIVE=cloud \
    JAVA_TOOL_OPTIONS="-Djava.awt.headless=true -XX:MaxRAMPercentage=45.0 -XX:InitialRAMPercentage=10.0 -XX:+ExitOnOutOfMemoryError"
RUN groupadd --system --gid 10001 appuser \
    && useradd --system --uid 10001 --gid appuser --home-dir /app --shell /usr/sbin/nologin appuser \
    && mkdir -p /app/models \
    && apt-get update \
    && apt-get install -y --no-install-recommends libgomp1 \
    && rm -rf /var/lib/apt/lists/* \
    && chown -R appuser:appuser /app
COPY --from=model-provision --chown=appuser:appuser /models/ /app/models/
COPY --from=model-provision --chown=appuser:appuser /model-notices/ /app/model-notices/
COPY --from=build --chown=appuser:appuser /workspace/target/oc-work-done-backend-0.1.0-SNAPSHOT.jar /app/app.jar
USER appuser
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

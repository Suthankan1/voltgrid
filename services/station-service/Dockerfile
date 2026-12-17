FROM maven:3.9.16-eclipse-temurin-25@sha256:93b8a14ea2f412782e4e842651273b4d903e35cc496284f178fbbe2d67d00976 AS build

WORKDIR /workspace/services/station-service

COPY services/station-service/pom.xml ./

RUN mvn -q -DskipTests dependency:go-offline

COPY contracts/authorization/v1 /workspace/contracts/authorization/v1
COPY services/station-service/src src

RUN mvn -q -DskipTests package \
    && cp target/station-service-0.0.1-SNAPSHOT.jar application.jar \
    && java -Djarmode=tools \
        -jar application.jar \
        extract \
        --layers \
        --destination extracted


FROM eclipse-temurin:25-jre-noble AS runtime

WORKDIR /application

# Create the runtime user, then remove shadow-utils account tools (login/passwd).
# CVE-2026-150246 has no Ubuntu noble fixed package yet; these binaries are unused
# after image build (no AccountsService; process runs as non-root).
RUN groupadd --system voltgrid \
    && useradd \
        --system \
        --gid voltgrid \
        --home-dir /application \
        --shell /usr/sbin/nologin \
        voltgrid \
    && apt-get update \
    && apt-get purge -y --allow-remove-essential --auto-remove login passwd \
    && rm -rf /var/lib/apt/lists/*

COPY --from=build \
    --chown=voltgrid:voltgrid \
    /workspace/services/station-service/extracted/dependencies/ ./

COPY --from=build \
    --chown=voltgrid:voltgrid \
    /workspace/services/station-service/extracted/spring-boot-loader/ ./

COPY --from=build \
    --chown=voltgrid:voltgrid \
    /workspace/services/station-service/extracted/snapshot-dependencies/ ./

COPY --from=build \
    --chown=voltgrid:voltgrid \
    /workspace/services/station-service/extracted/application/ ./

USER voltgrid

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "application.jar"]
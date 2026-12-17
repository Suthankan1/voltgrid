FROM maven:3.9.16-eclipse-temurin-25@sha256:93b8a14ea2f412782e4e842651273b4d903e35cc496284f178fbbe2d67d00976 AS build

WORKDIR /workspace/services/authorization-service

COPY services/authorization-service/pom.xml ./

RUN mvn -q -DskipTests dependency:go-offline

COPY contracts/authorization/v1 /workspace/contracts/authorization/v1
COPY services/authorization-service/src src

RUN mvn -q -DskipTests package \
    && cp target/authorization-service-0.0.1-SNAPSHOT.jar application.jar \
    && java -Djarmode=tools \
        -jar application.jar \
        extract \
        --layers \
        --destination extracted


# Rebuild the probe so golang.org/x/net is at a Trivy-clean release (v0.64.0+).
# Upstream v0.4.64 still vendors x/net v0.62.0 (CVE-2026-97044 / CVE-2026-97047).
FROM golang:1.27.5-bookworm@sha256:d4287285014a0f2664e06158c254c19ac707abbdc2120e66cf6a5b6b6d29ed8f AS grpc-health-probe

WORKDIR /src

ADD https://github.com/grpc-ecosystem/grpc-health-probe/archive/refs/tags/v0.4.64.tar.gz /tmp/grpc-health-probe.tar.gz

RUN echo "d85ccffdbd39c1b77fdbc4e74c125f3c144cdbb915142607aa878a5b56ffc207  /tmp/grpc-health-probe.tar.gz" \
        | sha256sum -c - \
    && tar -xzf /tmp/grpc-health-probe.tar.gz --strip-components=1 \
    && rm /tmp/grpc-health-probe.tar.gz \
    && go get golang.org/x/net@v0.64.0 \
    && go mod tidy \
    && CGO_ENABLED=0 go build -trimpath -ldflags="-s -w" -o /out/grpc_health_probe .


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

COPY --from=grpc-health-probe \
    /out/grpc_health_probe /usr/local/bin/grpc_health_probe

COPY --from=build \
    --chown=voltgrid:voltgrid \
    /workspace/services/authorization-service/extracted/dependencies/ ./

COPY --from=build \
    --chown=voltgrid:voltgrid \
    /workspace/services/authorization-service/extracted/spring-boot-loader/ ./

COPY --from=build \
    --chown=voltgrid:voltgrid \
    /workspace/services/authorization-service/extracted/snapshot-dependencies/ ./

COPY --from=build \
    --chown=voltgrid:voltgrid \
    /workspace/services/authorization-service/extracted/application/ ./

USER voltgrid

EXPOSE 9090 8082

ENTRYPOINT ["java", "-jar", "application.jar"]

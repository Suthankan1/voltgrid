FROM maven:3.9.16-eclipse-temurin-25@sha256:93b8a14ea2f412782e4e842651273b4d903e35cc496284f178fbbe2d67d00976 AS build

WORKDIR /workspace/services/operations-service

COPY services/operations-service/pom.xml ./

RUN mvn -q -DskipTests dependency:go-offline

COPY services/operations-service/src src

RUN mvn -q -DskipTests package \
    && cp target/operations-service-0.0.1-SNAPSHOT.jar application.jar \
    && java -Djarmode=tools \
        -jar application.jar \
        extract \
        --layers \
        --destination extracted


FROM eclipse-temurin:25-jre-noble AS runtime

WORKDIR /application

RUN groupadd --system voltgrid \
    && useradd \
        --system \
        --gid voltgrid \
        --home-dir /application \
        --shell /usr/sbin/nologin \
        voltgrid

COPY --from=build \
    --chown=voltgrid:voltgrid \
    /workspace/services/operations-service/extracted/dependencies/ ./

COPY --from=build \
    --chown=voltgrid:voltgrid \
    /workspace/services/operations-service/extracted/spring-boot-loader/ ./

COPY --from=build \
    --chown=voltgrid:voltgrid \
    /workspace/services/operations-service/extracted/snapshot-dependencies/ ./

COPY --from=build \
    --chown=voltgrid:voltgrid \
    /workspace/services/operations-service/extracted/application/ ./

USER voltgrid

EXPOSE 8081

ENTRYPOINT ["java", "-jar", "application.jar"]
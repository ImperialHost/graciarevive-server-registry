# ==============================================================================
# Etapa 1: Compilarea proiectului cu BellSoft Liberica JDK 21 și Maven
# ==============================================================================
FROM bellsoft/liberica-openjdk-alpine:21 AS build

# Setăm UTF-8 și pentru etapa de compilare Maven
ENV LANG=C.UTF-8
ENV LC_ALL=C.UTF-8

RUN apk add --no-cache maven

WORKDIR /workspace

COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests -B

# ==============================================================================
# Etapa 2: Imaginea finală de rulare (BellSoft Liberica JRE 21 Alpine)
# ==============================================================================
FROM bellsoft/liberica-openjre-alpine:21

WORKDIR /app

RUN addgroup -S gracia && adduser -S gracia -G gracia \
    && mkdir -p /app/config /app/schema /app/hexid /app/logs \
    && chown -R gracia:gracia /app

COPY --from=build /workspace/target/server_registry.jar /app/server_registry.jar
COPY --from=build /workspace/src/main/resources/config/ /app/config/
COPY --from=build /workspace/src/main/resources/schema/ /app/schema/

USER gracia

ENV LANG=C.UTF-8
ENV LC_ALL=C.UTF-8

# Păstrăm un singur ENTRYPOINT cu toate flag-urile de encoding
ENTRYPOINT ["java", "-Xms32M", "-Xmx128M", "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-Dsun.stdout.encoding=UTF-8", "-Dsun.stderr.encoding=UTF-8", "-Duser.timezone=UTC", "-Dlogback.statusListenerClass=ch.qos.logback.core.status.NopStatusListener", "-jar", "/app/server_registry.jar"]

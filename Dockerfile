# ==============================================================================
# Facturitas v2.0 — Contenedor único (React 19 SPA + Spring Boot 3.2 / Java 21)
# Optimizado para Railway Free Plan (512 MB RAM, Serverless sleep-friendly)
# ==============================================================================

# --- Etapa 1: Build del frontend (React + Vite) ---
FROM node:20-alpine AS frontend-build
WORKDIR /app/frontend

COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci

COPY frontend/ ./
RUN npm run build

# --- Etapa 2: Build del backend con el frontend embebido en classpath:/static ---
FROM eclipse-temurin:21-jdk-alpine AS backend-build
WORKDIR /app/backend

COPY backend/gradlew backend/gradlew.bat backend/settings.gradle backend/build.gradle backend/gradle.properties ./
COPY backend/gradle ./gradle
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew && ./gradlew dependencies --no-daemon || true

COPY backend/src ./src
COPY --from=frontend-build /app/frontend/dist ./src/main/resources/static

RUN ./gradlew bootJar --no-daemon -x test && \
    BOOT_JAR=$(ls build/libs/*.jar | grep -v -- '-plain\.jar$' | head -n 1) && \
    mkdir -p /app/extracted && \
    java -Djarmode=layertools -jar "$BOOT_JAR" extract --destination /app/extracted

# --- Etapa 3: Runtime liviano (JRE 21 Alpine + usuario no-root + cold start rápido en 512 MB) ---
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

# Zona horaria Argentina para fechas fiscales y reportes
RUN apk add --no-cache tzdata && \
    addgroup -S facturitas && \
    adduser -S facturitas -G facturitas

ENV TZ=America/Argentina/Buenos_Aires
ENV PORT=8080
# TieredStopAtLevel=1 + JAR desempaquetado en capas reducen ~35-45% el cold start y el pico de RAM
ENV JAVA_OPTS="-XX:+UseContainerSupport -Xmx300m -Xms128m -Xss512k -XX:MaxMetaspaceSize=128m -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -XX:+ExitOnOutOfMemoryError"
# Optimizaciones de arranque Spring Boot para Serverless (Flyway ya valida/migra el esquema)
ENV SPRING_LAZY_INIT=true
ENV JPA_DDL_AUTO=none
ENV JPA_BOOTSTRAP_MODE=deferred

COPY --from=backend-build --chown=facturitas:facturitas /app/extracted/dependencies/ ./
COPY --from=backend-build --chown=facturitas:facturitas /app/extracted/spring-boot-loader/ ./
COPY --from=backend-build --chown=facturitas:facturitas /app/extracted/snapshot-dependencies/ ./
COPY --from=backend-build --chown=facturitas:facturitas /app/extracted/application/ ./

USER facturitas
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS org.springframework.boot.loader.launch.JarLauncher"]

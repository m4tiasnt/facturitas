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

RUN ./gradlew bootJar --no-daemon -x test

# --- Etapa 3: Runtime liviano (JRE 21 Alpine + usuario no-root + tuning 512 MB) ---
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

# Zona horaria Argentina para fechas fiscales y reportes
RUN apk add --no-cache tzdata && \
    addgroup -S facturitas && \
    adduser -S facturitas -G facturitas

ENV TZ=America/Argentina/Buenos_Aires
ENV PORT=8080
ENV JAVA_OPTS="-XX:+UseContainerSupport -Xmx300m -Xms128m -Xss512k -XX:MaxMetaspaceSize=128m -XX:+UseSerialGC -XX:+ExitOnOutOfMemoryError"

COPY --from=backend-build /app/backend/build/libs/*.jar /app/app.jar
RUN chown facturitas:facturitas /app/app.jar

USER facturitas
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]

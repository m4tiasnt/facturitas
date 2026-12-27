# Despliegue gratuito en Railway (Contenedor único + PostgreSQL)

Facturitas v2.0 está configurado para correr en **Railway (Free Plan)** en un único proyecto con **2 servicios**:
1. **App** (Spring Boot 3.2 + React 19 SPA embebida, compilada desde el `Dockerfile` raíz).
2. **PostgreSQL** (servicio administrado en 1 clic de Railway).

## Paso a paso en Railway

1. Creá un proyecto nuevo en Railway y agregá una base de datos **PostgreSQL** (`+ New` → `Database` → `Add PostgreSQL`).
2. Agregá el servicio de la app (`+ New` → `GitHub Repo` → seleccioná este repositorio). Railway detectará automáticamente `Dockerfile` y `railway.json`.
3. En la pestaña **Variables** del servicio de la app, configurá:

```env
PGHOST=${{Postgres.PGHOST}}
PGPORT=${{Postgres.PGPORT}}
PGDATABASE=${{Postgres.PGDATABASE}}
PGUSER=${{Postgres.PGUSER}}
PGPASSWORD=${{Postgres.PGPASSWORD}}
JWT_SECRET=<generá-una-clave-aleatoria-de-al-menos-32-caracteres>
APP_DEMO_MODE=true
SWAGGER_ENABLED=false
DB_POOL_MAX=5
DB_POOL_MIN_IDLE=0
DB_POOL_IDLE_TIMEOUT_MS=30000
```

4. En **Settings → Networking**, generá el dominio público (`*.up.railway.app`).
5. En **Settings → Deploy**, verificá que **Serverless** esté activado (en el plan Free viene activo para dormir los servicios tras inactividad y cuidar los USD 5/mes de crédito).

## Qué está optimizado automáticamente

- **RAM (512 MB):** `Dockerfile` usa `eclipse-temurin:21-jre-alpine`, `UseSerialGC`, `-Xmx300m`, `-XX:MaxMetaspaceSize=128m` y `-Xss512k`.
- **Sleep real en modo Serverless:** HikariCP usa `minimum-idle=0`, `idle-timeout=30000` y `keepalive-time=0` para cerrar conexiones inactivas y no bloquear el sleep de Railway.
- **Cold start y 502 en el frontend:** `api/client.ts` reintenta automáticamente lecturas (`GET`/`HEAD`) y `POST /api/auth/login` ante `502`/`503`/`504` o errores transitorios de red, mostrando un aviso claro en `/login` mientras despierta el contenedor.
- **Prueba local idéntica a Railway:** ejecutá `docker compose up --build` en la raíz del proyecto (limita el contenedor a `512m` de RAM).

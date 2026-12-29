# Despliegue gratuito en Railway (Backend + PostgreSQL) + Cloudflare Workers (Frontend)

Facturitas v2.0 corre en producción con el **backend y PostgreSQL en Railway (Free Plan)** y el **frontend React 19 SPA en Cloudflare Workers** (`frontend/wrangler.jsonc`):
1. **API Backend** en Railway (Spring Boot 3.2, compilada desde el `Dockerfile` raíz, sin Node ni assets del frontend).
2. **PostgreSQL** (servicio administrado en 1 clic de Railway).
3. **Frontend SPA** en Cloudflare Workers (carga instantánea en edge, incluso cuando Railway está dormido).

## Paso a paso en Railway

1. Creá un proyecto nuevo en Railway y agregá una base de datos **PostgreSQL** (`+ New` → `Database` → `Add PostgreSQL`).
2. Agregá el servicio del backend (`+ New` → `GitHub Repo` → seleccioná este repositorio). Railway detectará automáticamente `Dockerfile` y `railway.json` (con `watchPatterns` para no reconstruir el backend en cambios que solo afecten `frontend/`).
3. En la pestaña **Variables** del servicio del backend, configurá:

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
CORS_ALLOWED_ORIGINS=https://<tu-worker>.workers.dev
```

4. En **Settings → Networking**, generá el dominio público (`*.up.railway.app`).
5. En **Settings → Deploy**, verificá que **Serverless** esté activado (en el plan Free viene activo para dormir los servicios tras inactividad y cuidar los USD 5/mes de crédito).

## Frontend en Cloudflare Workers

Desplegá `frontend/` en Cloudflare Workers (`frontend/wrangler.jsonc`, build `npm run build`, deploy `npx wrangler deploy`) configurando:
- **`VITE_API_URL`** (en build) apuntando a la URL pública de Railway (`https://<tu-backend>.up.railway.app`).
- **`CORS_ALLOWED_ORIGINS`** en Railway con el dominio exacto del Worker (separados por coma si usás más de uno).

## Qué está optimizado automáticamente

- **RAM (512 MB) y Cold Start rápido:** `Dockerfile` compila solo el backend (sin etapa Node), extrae el JAR en capas (`layertools`), usa `eclipse-temurin:21-jre-alpine`, `UseSerialGC`, `-XX:TieredStopAtLevel=1`, `-Xmx300m`, `-XX:MaxMetaspaceSize=128m`, `SPRING_LAZY_INIT=true`, `JPA_DDL_AUTO=none` (Flyway gestiona el esquema) y `JPA_BOOTSTRAP_MODE=deferred`.
- **Sleep real en modo Serverless:** HikariCP usa `minimum-idle=0`, `idle-timeout=30000` y `keepalive-time=0` para cerrar conexiones inactivas y no bloquear el sleep de Railway.
- **Cold start y 502 en el frontend:** `api/client.ts` reintenta automáticamente lecturas (`GET`/`HEAD`) y `POST /api/auth/login` ante `502`/`503`/`504` o errores transitorios de red, mostrando un aviso claro mientras despierta el contenedor.
- **Prueba local de la API en contenedor:** ejecutá `docker compose up --build` en la raíz del proyecto (limita el contenedor backend a `512m` de RAM en `http://localhost:8080`). Para el frontend local, corré `npm run dev` dentro de `frontend/`.

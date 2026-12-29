<picture>
  <source media="(prefers-color-scheme: dark)" srcset="./docs/brand/facturitas-horizontal-dark.svg" />
  <source media="(prefers-color-scheme: light)" srcset="./docs/brand/facturitas-horizontal-light.svg" />
  <img alt="Facturitas" src="./docs/brand/facturitas-horizontal-light.svg" width="340" />
</picture>

**Facturitas v2.0** es una plataforma full-stack de gestión comercial y **facturación electrónica ARCA / AFIP** para PyMEs, estudios y profesionales independientes en Argentina: comprobantes A/B/C, notas de crédito/débito, presupuestos, abonos mensuales, cobranzas, cuenta corriente, inventario y auditoría.

![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot 3.2](https://img.shields.io/badge/Spring%20Boot-3.2-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL 14+](https://img.shields.io/badge/PostgreSQL-14+-4169E1?logo=postgresql&logoColor=white)
![React 19](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=132520)
![TypeScript](https://img.shields.io/badge/TypeScript-5-3178C6?logo=typescript&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Ready-2496ED?logo=docker&logoColor=white)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](./LICENSE)
[![English](https://img.shields.io/badge/Lang-English-0F6B54)](README.en.md)

---

## Funcionalidades principales

### Facturación electrónica y ARCA / AFIP
- **Gateway ARCA enchufable (`ArcaGateway`):** listo para usar sin certificados en modo **Simulación** (`ArcaSimuladoGateway`) y compatible con **Homologación / Producción** real vía perfil `arca-real` (**WSAA** PKCS#7/CMS con BouncyCastle + **WSFEv1** SOAP).
- **Comprobantes A / B / C y Notas de crédito / débito:** resolución automática de letra según condición frente al IVA, discriminación por alícuota (`21%`, `10,5%`, `27%`, `0%`), venta rápida a **Consumidor Final**, validación en vivo de **CUIT/CUIL (Módulo 11)**, envío individual o en lote y **PDFs A4 con QR fiscal ARCA**.
- **Inmutabilidad fiscal:** los comprobantes `AUTORIZADA` nunca se editan ni eliminan; toda corrección emite una Nota de crédito asociada (`CbtesAsoc`).

### Gestión comercial, cobranzas y enlaces públicos
- **Presupuestos y Abonos mensuales:** cotizaciones en PDF convertibles en 1 clic a borrador de factura, y plantillas recurrentes (mensual, bimestral, trimestral) con generación masiva de borradores del período.
- **Cobranzas y Cuenta corriente:** cobros parciales o totales, emisión de **Recibo X en PDF**, saldo acumulado por cliente y flujo directo por **WhatsApp** (envío de comprobantes, recibos y recordatorios con Alias/CBU).
- **Enlaces públicos de solo lectura:** `/p/:token` para presupuestos con aprobación o rechazo online del cliente, y `/c/:token` para compartir comprobantes autorizados sin requerir login.

### Inventario, contabilidad y auditoría
- **Stock y precios en vivo:** artículos físicos y servicios, libro inmutable de movimientos con descuento automático al autorizar ventas, reintegro automático al emitir Notas de crédito, alertas de stock bajo y **actualización masiva de precios** por porcentaje con vista previa.
- **Control contable:** monitor de **recategorización Monotributo** (últimos 12 meses, categorías A–K) y **Libro IVA Ventas** exportable en Excel (`.xlsx`) y TXT compatible con **Libro IVA Digital ARCA**.
- **Auditoría y seguridad RBAC:** bitácora inmutable con diff `antes → después` y exportación CSV; autenticación **JWT** con 4 roles (`ADMIN`, `ENCARGADO`, `FACTURADOR`, `CONTADOR`), cambio de clave propio y restablecimiento temporal por administrador sin SMTP.

---

## Arquitectura y stack

| Capa | Tecnologías |
| :--- | :--- |
| **Backend** | Java 21, Spring Boot 3.2, Spring Security (JWT), Spring Data JPA, Flyway (`V1`–`V8`), iText 9 (PDF), Apache POI (Excel), BouncyCastle + JAX-WS (ARCA) |
| **Frontend** | React 19, TypeScript 5, Tailwind CSS v4, Vite 6, Motion 12, code-splitting por ruta (`React.lazy`), paleta `Ctrl K` / `⌘K` |
| **Base de datos** | PostgreSQL 14+ con precisión monetaria `NUMERIC(14,2)` / `BigDecimal` |
| **Despliegue** | Backend API en Docker ([`Dockerfile`](./Dockerfile)) + [`docker-compose.yml`](./docker-compose.yml) en Railway ([`railway.json`](./railway.json)) y frontend en Cloudflare Workers ([`frontend/wrangler.jsonc`](./frontend/wrangler.jsonc)) |

---

## Ciclo de vida del comprobante

| Estado | Editar | Autorizar ARCA | Nota de crédito | Anular | Eliminar |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **BORRADOR** | Sí | Sí | No | Sí | Sí (baja física) |
| **EN_PROCESO** | No | No | No | No | No |
| **AUTORIZADA** | No | No | Sí (emite NC asociada) | No | No |
| **RECHAZADA** | Sí | Sí | No | Sí | No |
| **ANULADA** | No | No | No | No | No |

---

## Puesta en marcha

### Opción 1 — Con Docker Compose (más rápida)

Levanta PostgreSQL 16 + la API Spring Boot con las migraciones y datos de ejemplo ya cargados:

```bash
docker compose up --build
```

API disponible en **`http://localhost:8080`** (para la interfaz web, corré `npm run dev` en `frontend/`).

---

### Opción 2 — Desarrollo local

#### Requisitos previos
- **Java 21** (`JAVA_HOME` apuntando a JDK 21)
- **Node.js 20+** con `npm`
- **PostgreSQL 14+**
- *(Opcional)* Certificado X.509 y clave privada de Homologación ARCA solo para el perfil `arca-real`.

#### 1. Base de datos
```sql
CREATE DATABASE factura_arca;
```
Por defecto conecta a `jdbc:postgresql://localhost:5432/factura_arca` (`postgres` / `postgres`, sobreescribible vía `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`). Al iniciar, **Flyway** aplica `V1`–`V8` y carga datos iniciales realistas.

#### 2. Backend (Spring Boot)
```powershell
# PowerShell (Windows)
$env:JAVA_HOME="<ruta-a-tu-jdk-21>"
cd backend
.\gradlew.bat bootRun
```
```bash
# Linux / macOS
cd backend
./gradlew bootRun
```
- API REST: `http://localhost:8080/api`
- Swagger / OpenAPI: `http://localhost:8080/swagger-ui.html`
- Healthcheck: `http://localhost:8080/actuator/health`
- Panel demo en `/login`: activable con `APP_DEMO_MODE=true` (solo en modo `SIMULACION`).

> Para conectar con **ARCA Homologación real**, colocá `backend/afip_private.key` y `backend/afip_certificado.crt` (excluidos de Git), definí `ARCA_CUIT` y ejecutá con `--args='--spring.profiles.active=arca-real'`.

#### 3. Frontend (React + Vite)
```bash
cd frontend
npm install
npm run dev
```
Aplicación disponible en **`http://localhost:5173`**.

---

### Usuarios de prueba (seed inicial)

| Usuario | Contraseña | Rol | Permisos principales |
| :--- | :--- | :--- | :--- |
| `admin` | `admin123` | `ADMIN` | Acceso total, usuarios, puntos de venta, configuración fiscal y auditoría |
| `encargado` | `facturador123` | `ENCARGADO` | Operación comercial + catálogo, stock, ajuste masivo de precios y notas de crédito |
| `facturador` | `facturador123` | `FACTURADOR` | Emisión de comprobantes, presupuestos, abonos, cobranzas y clientes |
| `contador` | `facturador123` | `CONTADOR` | Solo lectura: finanzas, Monotributo, reportes, Libro IVA Ventas y auditoría |

---

## Despliegue y documentación

- **[`docs/deploy-railway.md`](./docs/deploy-railway.md)** — Guía paso a paso para desplegar el backend y PostgreSQL gratis en Railway y el frontend en Cloudflare Workers.
- **[`PRODUCT.md`](./PRODUCT.md)** — Alcance del producto, roles y principios de diseño.
- **[`DESIGN.md`](./DESIGN.md)** — Sistema de diseño *Estudio Verde*, tipografía y patrones de interfaz.
- **[`docs/brand/BRAND-GUIDELINES.md`](./docs/brand/BRAND-GUIDELINES.md)** — Manual de identidad visual y marca vectorial.

---

## Equipo y origen del proyecto

Nacido en equipo para la cátedra **Desarrollo de Software (UTN FRM)** y evolucionado a **Facturitas v2.0**.

- **Equipo original:** Franco Castellarin, Matías Oliva, Thiago Sinatra, Mailén Claros y Karina Vega.
- **Repositorio original de la cursada:** [TPs-Desarrollo-de-Software](https://github.com/m4tiasnt/TPs-Desarrollo-de-Software)

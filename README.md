<picture>
  <source media="(prefers-color-scheme: dark)" srcset="./docs/brand/facturitas-horizontal-dark.svg" />
  <source media="(prefers-color-scheme: light)" srcset="./docs/brand/facturitas-horizontal-light.svg" />
  <img alt="Facturitas" src="./docs/brand/facturitas-horizontal-light.svg" width="340" />
</picture>

**Facturitas v2.0** es una plataforma full-stack de **facturación electrónica ARCA / AFIP**, **presupuestos**, **abonos mensuales**, **cobranzas y cuenta corriente**, **stock** y **auditoría** para PyMEs y profesionales en Argentina — construida con **Java 21**, **Spring Boot 3.2**, **PostgreSQL**, **Flyway**, **React 19**, **TypeScript**, **Tailwind CSS v4** y **Vite 6**.

![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot 3](https://img.shields.io/badge/Spring%20Boot-3.2-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-14+-4169E1?logo=postgresql&logoColor=white)
![React 19](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=132520)
![TypeScript](https://img.shields.io/badge/TypeScript-5-3178C6?logo=typescript&logoColor=white)
![Vite](https://img.shields.io/badge/Vite-6-646CFF?logo=vite&logoColor=white)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](./LICENSE)
[![English](https://img.shields.io/badge/Lang-English-0F6B54)](README.en.md)

---

## Destacados v2.0

- **Integración fiscal ARCA / AFIP (Simulada o Real):** Arquitectura enchufable (`ArcaGateway`) con modo **Simulación** listo para usar sin certificados (`ArcaSimuladoGateway`) y modo **Homologación / Producción** real vía perfil `arca-real` (**WSAA** PKCS#7/CMS con BouncyCastle + **WSFEv1** SOAP).
- **Facturación completa A / B / C y Notas de crédito / débito:** Resolución automática de letra según condición del emisor y receptor, discriminación real de IVA por alícuota (`21%`, `10,5%`, `27%`, `0%`), venta rápida a **Consumidor Final** (`clienteId: null`), validación en vivo de **CUIT/CUIL (Módulo 11)**, duplicado, envío individual o en lote (`TransactionTemplate` por comprobante) y **PDFs con QR fiscal ARCA**.
- **Abonos mensuales (facturación recurrente):** Plantillas mensuales/bimestrales/trimestrales creables desde cero o en 1 clic desde cualquier factura, con generación masiva de borradores del período listos para autorizar en lote.
- **Presupuestos, Enlaces públicos y Cobranzas:** Cotizaciones comerciales en PDF convertibles en 1 clic a borrador de factura, **enlaces públicos de solo lectura** (`/p/:token` con aprobación/rechazo online y `/c/:token` para comprobantes autorizados); registro de cobros parciales o totales, **Recibo X en PDF**, **Cuenta corriente** por cliente con saldo acumulado e integración directa con **WhatsApp** (envío de PDF, recibos y recordatorios de saldo con Alias/CBU).
- **Inventario y precios en vivo:** Artículos físicos y servicios, libro inmutable de `movimientos_stock` con descuento automático al autorizar ventas y reintegro automático al emitir Notas de crédito, alertas de stock bajo y **actualización masiva de precios** por porcentaje con vista previa y redondeo.
- **Control contable y Auditoría:** Monitor de **recategorización Monotributo** (últimos 12 meses con escalas referenciales A–K), **Libro IVA Ventas** (resumen por alícuota, Excel `.xlsx` y TXT compatible con **Libro IVA Digital ARCA**) y registro inmutable de **Auditoría** con diff `antes → después`, exportación CSV y trazabilidad por comprobante.
- **Seguridad JWT + 4 roles RBAC:** `ADMIN`, `ENCARGADO`, `FACTURADOR` y `CONTADOR` (solo lectura), cambio de contraseña propio (`PUT /api/auth/cambiar-clave`) y restablecimiento de clave temporal por administrador sin dependencias SMTP.
- **Frontend `Estudio Verde`:** React 19 + Tailwind v4 + Motion 12, code-splitting por ruta (`React.lazy`), paleta global `Ctrl K` / `⌘K`, recuperación automática de borradores locales y `0` hallazgos en auditoría UI.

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

### Requisitos previos
- **Java 21** (`JAVA_HOME` apuntando a JDK 21 — requerido por Gradle 8.7)
- **Node.js 20+** con `npm`
- **PostgreSQL 14+** (probado en PostgreSQL 18)
- *(Opcional)* Certificado X.509 y clave privada de Homologación ARCA solo si activás el perfil `arca-real`.

### 1. Base de datos
Creá la base vacía `factura_arca` en PostgreSQL:
```sql
CREATE DATABASE factura_arca;
```
Por defecto el backend conecta a `jdbc:postgresql://localhost:5432/factura_arca` (`postgres` / `postgres`, sobreescribible vía `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`). Al arrancar, **Flyway** aplica automáticamente las migraciones `V1` a `V8` y carga datos iniciales realistas.

### 2. Backend (Spring Boot)
```powershell
# PowerShell (Windows) — apuntá JAVA_HOME a tu instalación local de JDK 21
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
- Modo demo en `/login`: activable en entornos locales/demo con `APP_DEMO_MODE=true` (solo funciona en modo `SIMULACION`).

> Para conectar con **ARCA Homologación real**, colocá `backend/afip_private.key` y `backend/afip_certificado.crt` (excluidos de Git), definí `ARCA_CUIT` y levantá con `--args='--spring.profiles.active=arca-real'`.

### 3. Frontend (React + Vite)
```bash
cd frontend
npm install
npm run dev
```
Aplicación disponible en `http://localhost:5173`.

### Usuarios de prueba (seed `V2` + `V4`)

| Usuario | Contraseña | Rol | Permisos principales |
| :--- | :--- | :--- | :--- |
| `admin` | `admin123` | `ADMIN` | Acceso total, usuarios, puntos de venta, configuración fiscal y auditoría |
| `encargado` | `facturador123` | `ENCARGADO` | Operación comercial + catálogo, stock, ajuste masivo de precios y notas de crédito |
| `facturador` | `facturador123` | `FACTURADOR` | Emisión de comprobantes, presupuestos, abonos, cobranzas y clientes |
| `contador` | `facturador123` | `CONTADOR` | Solo lectura: finanzas, Monotributo, reportes, Libro IVA Ventas y auditoría |

---

## Documentación técnica y arquitectura

- **[`DESIGN.md`](./DESIGN.md)** — Sistema de diseño *Estudio Verde*, tipografía, marca y patrones UI/UX.
- **[`PRODUCT.md`](./PRODUCT.md)** — Alcance del producto, roles, restricciones y principios.
- **[`docs/v2-tracker.md`](./docs/v2-tracker.md)** — Tracker de fases (`Phase 1–4`), historial de migraciones (`V1`–`V8`) y contrato completo de la API REST.
- **[`docs/v2-frontend-handoff.md`](./docs/v2-frontend-handoff.md)** — Guía de contexto y handoff técnico para continuar hacia Fase 4 (Docker, CI y deploy).
- **[`docs/brand/BRAND-GUIDELINES.md`](./docs/brand/BRAND-GUIDELINES.md)** — Manual de identidad visual y geometría del logo.

---

## Equipo y origen del proyecto

Nacido en equipo para la cátedra **Desarrollo de Software (UTN FRM)** y evolucionado a **Facturitas v2.0**.

- **Equipo original:** Franco Castellarin, Matías Oliva, Thiago Sinatra, Mailén Claros y Karina Vega.
- **Repositorio original de la cursada:** [TPs-Desarrollo-de-Software](https://github.com/m4tiasnt/TPs-Desarrollo-de-Software)

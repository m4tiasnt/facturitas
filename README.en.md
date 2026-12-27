<picture>
  <source media="(prefers-color-scheme: dark)" srcset="./docs/brand/facturitas-horizontal-dark.svg" />
  <source media="(prefers-color-scheme: light)" srcset="./docs/brand/facturitas-horizontal-light.svg" />
  <img alt="Facturitas" src="./docs/brand/facturitas-horizontal-light.svg" width="340" />
</picture>

**Facturitas v2.0** is a full-stack **ARCA / AFIP electronic invoicing**, **quotes**, **recurring subscriptions**, **collections & accounts receivable**, **inventory**, and **audit trail** platform built for Argentine SMBs and accountants — powered by **Java 21**, **Spring Boot 3.2**, **PostgreSQL**, **Flyway**, **React 19**, **TypeScript**, **Tailwind CSS v4**, and **Vite 6**.

![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot 3](https://img.shields.io/badge/Spring%20Boot-3.2-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-14+-4169E1?logo=postgresql&logoColor=white)
![React 19](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=132520)
![TypeScript](https://img.shields.io/badge/TypeScript-5-3178C6?logo=typescript&logoColor=white)
![Vite](https://img.shields.io/badge/Vite-6-646CFF?logo=vite&logoColor=white)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](./LICENSE)
[![Español](https://img.shields.io/badge/Lang-Espa%C3%B1ol-0F6B54)](README.md)

---

## v2.0 Highlights

- **Pluggable ARCA / AFIP Gateway (`ArcaGateway`):** Ships ready to run with zero certificates via `ArcaSimuladoGateway` (default) and switches seamlessly to live **WSAA** (PKCS#7/CMS via BouncyCastle) + **WSFEv1** SOAP authorization under the `arca-real` Spring profile.
- **Full A / B / C Invoicing & Credit/Debit Notes:** Automatic fiscal letter resolution based on emitter/recipient VAT status, real per-line VAT rates (`21%`, `10.5%`, `27%`, `0%`), anonymous **Consumidor Final** sales (`clienteId: null`), live Argentine **CUIT/CUIL Modulo-11** validation, single & batch ARCA submission (per-invoice transactional isolation), and official A4 PDFs with fiscal QR codes.
- **Recurring Monthly Subscriptions (`Abonos mensuales`):** Monthly/bimonthly/quarterly templates (creatable from scratch or in 1 click from any existing invoice) with batch draft generation ready for bulk ARCA authorization.
- **Quotes, Public Share Links & Collections (`Presupuestos` & `Cobranzas`):** Non-fiscal quote PDFs with 1-click conversion to draft invoices, **public read-only links** (`/p/:token` with online client approve/reject and `/c/:token` for authorized invoices); partial/full payment ledger, **Recibo X PDF** generation, running-balance client **Cuenta corriente**, and direct **WhatsApp Level 1** workflows (PDF + WhatsApp, payment receipts, and balance reminders with Alias/CBU).
- **Live Inventory & Pricing Tools:** Products & services, append-only `movimientos_stock` ledger with automatic deduction on sale authorization and restocking on Credit Notes, low-stock alerts, and bulk percentage price updates with dry-run preview & rounding.
- **Accounting & Immutable Audit Trail:** Rolling 12-month **Monotributo** recategorization gauge, **Libro IVA Ventas** (aliquot breakdown, multi-sheet `.xlsx`, and ARCA **Libro IVA Digital `.txt`**), and an immutable `auditoria_eventos` ledger with field-level `before → after` diffs, CSV export, and per-invoice traceability timeline.
- **JWT Auth + 4-Role RBAC:** `ADMIN`, `ENCARGADO`, `FACTURADOR`, and read-only `CONTADOR`, with self-service password change (`PUT /api/auth/cambiar-clave`) and admin temporary password reset (zero SMTP required).
- **`Estudio Verde` Frontend:** React 19 + Tailwind CSS v4 + Motion 12, route-level `React.lazy` code-splitting, OS-aware global Command Palette (`Ctrl K` / `⌘K`), per-user local draft recovery, and zero UI audit findings.

---

## Invoice Lifecycle

| Status | Edit | Authorize ARCA | Credit Note | Void | Delete |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **BORRADOR** | Yes | Yes | No | Yes | Yes (hard delete) |
| **EN_PROCESO** | No | No | No | No | No |
| **AUTORIZADA** | No | No | Yes (issues linked NC) | No | No |
| **RECHAZADA** | Yes | Yes | No | Yes | No |
| **ANULADA** | No | No | No | No | No |

---

## Quick Start

### Prerequisites
- **Java 21** (`JAVA_HOME` pointing to JDK 21 — required by Gradle 8.7)
- **Node.js 20+** with `npm`
- **PostgreSQL 14+** (tested on PostgreSQL 18)
- *(Optional)* ARCA Homologación X.509 certificate & private key only if enabling the `arca-real` profile.

### 1. Database
```sql
CREATE DATABASE factura_arca;
```
Defaults to `jdbc:postgresql://localhost:5432/factura_arca` (`postgres` / `postgres`, configurable via `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`). **Flyway** runs migrations `V1`–`V8` and seeds realistic demo data on startup.

### 2. Backend (Spring Boot)
```powershell
# PowerShell (Windows) — point JAVA_HOME to your local JDK 21 installation
$env:JAVA_HOME="<path-to-jdk-21>"
cd backend
.\gradlew.bat bootRun
```
```bash
# Linux / macOS
cd backend
./gradlew bootRun
```
- REST API: `http://localhost:8080/api`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Health: `http://localhost:8080/actuator/health`
- Demo quick-fill panel on `/login`: opt-in via `APP_DEMO_MODE=true` (strictly disabled outside `SIMULACION`).

> To connect to **live ARCA Homologación**, place `backend/afip_private.key` and `backend/afip_certificado.crt` (gitignored), set `ARCA_CUIT`, and start with `--args='--spring.profiles.active=arca-real'`.

### 3. Frontend (React + Vite)
```bash
cd frontend
npm install
npm run dev
```
Web app available at `http://localhost:5173`.

### Seed Accounts (`V2` + `V4`)

| Username | Password | Role | Access Scope |
| :--- | :--- | :--- | :--- |
| `admin` | `admin123` | `ADMIN` | Full access, users, points of sale, fiscal config & audit log |
| `encargado` | `facturador123` | `ENCARGADO` | Commercial ops + catalog, stock, bulk price updates & credit notes |
| `facturador` | `facturador123` | `FACTURADOR` | Invoicing, quotes, subscriptions, collections & clients |
| `contador` | `facturador123` | `CONTADOR` | Read-only: financial KPIs, Monotributo, reports, Libro IVA Ventas & audit log |

---

## Documentation Index

- **[`DESIGN.md`](./DESIGN.md)** — *Estudio Verde* design system, typography, brand emblem & interaction patterns.
- **[`PRODUCT.md`](./PRODUCT.md)** — Product purpose, personas, capabilities, and scope constraints.
- **[`docs/v2-tracker.md`](./docs/v2-tracker.md)** — Phase 1–4 tracker, Flyway `V1`–`V8` log, and complete REST API contract.
- **[`docs/v2-frontend-handoff.md`](./docs/v2-frontend-handoff.md)** — Complete architecture & context handoff for upcoming Phase 4 (Docker, CI & deployment).
- **[`docs/brand/BRAND-GUIDELINES.md`](./docs/brand/BRAND-GUIDELINES.md)** — Brand mark specifications and color rules.

---

## Team & Project Origin

Originally built for the **Software Development** course at **UTN FRM (Universidad Tecnológica Nacional — Facultad Regional Mendoza)** and evolved into **Facturitas v2.0**.

- **Original Team:** Franco Castellarin, Matías Oliva, Thiago Sinatra, Mailén Claros, and Karina Vega.
- **Original coursework repository:** [TPs-Desarrollo-de-Software](https://github.com/m4tiasnt/TPs-Desarrollo-de-Software)

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="./docs/brand/facturitas-horizontal-dark.svg" />
  <source media="(prefers-color-scheme: light)" srcset="./docs/brand/facturitas-horizontal-light.svg" />
  <img alt="Facturitas" src="./docs/brand/facturitas-horizontal-light.svg" width="340" />
</picture>

**Facturitas v2.0** is a full-stack commercial operations and **ARCA / AFIP electronic invoicing** platform for Argentine SMBs, studios, and accountants: A/B/C invoices, credit/debit notes, quotes, recurring subscriptions, collections, accounts receivable, inventory, and audit trail.

![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot 3.2](https://img.shields.io/badge/Spring%20Boot-3.2-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL 14+](https://img.shields.io/badge/PostgreSQL-14+-4169E1?logo=postgresql&logoColor=white)
![React 19](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=132520)
![TypeScript](https://img.shields.io/badge/TypeScript-5-3178C6?logo=typescript&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Ready-2496ED?logo=docker&logoColor=white)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](./LICENSE)
[![Español](https://img.shields.io/badge/Lang-Espa%C3%B1ol-0F6B54)](README.md)

---

## Key Capabilities

### Electronic Invoicing & ARCA / AFIP
- **Pluggable ARCA Gateway (`ArcaGateway`):** works out of the box with zero certificates via `ArcaSimuladoGateway` (default) and switches to live **Homologación / Producción** under the `arca-real` profile (**WSAA** PKCS#7/CMS via BouncyCastle + **WSFEv1** SOAP).
- **A / B / C Invoices & Credit/Debit Notes:** automatic fiscal letter resolution by emitter/recipient VAT condition, per-line VAT breakdown (`21%`, `10.5%`, `27%`, `0%`), quick **Consumidor Final** sales, live Argentine **CUIT/CUIL Modulo-11** validation, single & batch submission, and A4 PDFs with fiscal QR codes.
- **Fiscal Immutability:** `AUTORIZADA` invoices can never be edited or deleted; corrections are handled through linked electronic Credit Notes (`CbtesAsoc`).

### Sales, Collections & Public Share Links
- **Quotes & Recurring Subscriptions (`Presupuestos` & `Abonos`):** non-fiscal PDF quotes convertible in 1 click to draft invoices, plus monthly/bimonthly/quarterly recurring templates with batch period draft generation.
- **Collections & Accounts Receivable (`Cobranzas`):** partial/full payment recording, **Recibo X PDF** generation, running-balance client ledger, and direct **WhatsApp** sharing (PDFs, receipts, and balance reminders with Alias/CBU).
- **Public Read-Only Links:** `/p/:token` for quotes with online client approve/reject, and `/c/:token` for sharing authorized invoices without requiring login.

### Inventory, Accounting & Audit Trail
- **Live Inventory & Pricing:** physical items and services, append-only stock movement ledger with automatic deduction on authorized sales, automatic restocking on Credit Notes, low-stock alerts, and bulk percentage price updates with preview.
- **Accounting Controls:** rolling 12-month **Monotributo** recategorization monitor (categories A–K) and **Libro IVA Ventas** exportable to Excel (`.xlsx`) and ARCA **Libro IVA Digital** `.txt`.
- **Audit Trail & 4-Role RBAC:** immutable event ledger with `before → after` field diffs and CSV export; **JWT** authentication across 4 roles (`ADMIN`, `ENCARGADO`, `FACTURADOR`, `CONTADOR`), self-service password change, and admin temporary reset with zero SMTP dependency.

---

## Architecture & Stack

| Layer | Technologies |
| :--- | :--- |
| **Backend** | Java 21, Spring Boot 3.2, Spring Security (JWT), Spring Data JPA, Flyway (`V1`–`V2`), iText 9 (PDF), Apache POI (Excel), BouncyCastle + JAX-WS (ARCA) |
| **Frontend** | React 19, TypeScript 5, Tailwind CSS v4, Vite 6, Motion 12, route-level `React.lazy` code-splitting, `Ctrl K` / `⌘K` Command Palette |
| **Database** | PostgreSQL 14+ with `NUMERIC(14,2)` / `BigDecimal` monetary precision |
| **Deployment** | Backend API in Docker ([`Dockerfile`](./Dockerfile)) + [`docker-compose.yml`](./docker-compose.yml) on Railway ([`railway.json`](./railway.json)) and frontend on Cloudflare Workers ([`frontend/wrangler.jsonc`](./frontend/wrangler.jsonc)) |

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

### Option 1 — Docker Compose (fastest)

Starts PostgreSQL 16 + the Spring Boot API with migrations and realistic seed data automatically applied:

```bash
docker compose up --build
```

API available at **`http://localhost:8080`** (for the web UI, run `npm run dev` inside `frontend/`).

---

### Option 2 — Local Development

#### Prerequisites
- **Java 21** (`JAVA_HOME` pointing to JDK 21)
- **Node.js 20+** with `npm`
- **PostgreSQL 14+**
- *(Optional)* ARCA Homologación X.509 certificate & private key only if enabling the `arca-real` profile.

#### 1. Database
```sql
CREATE DATABASE factura_arca;
```
Defaults to `jdbc:postgresql://localhost:5432/factura_arca` (`postgres` / `postgres`, configurable via `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`). **Flyway** applies `V1`–`V2` and seeds demo data on startup.

#### 2. Backend (Spring Boot)
```powershell
# PowerShell (Windows)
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
- Healthcheck: `http://localhost:8080/actuator/health`
- Demo panel on `/login`: opt-in via `APP_DEMO_MODE=true` (disabled outside `SIMULACION`).

> To connect to **live ARCA Homologación**, place `backend/afip_private.key` and `backend/afip_certificado.crt` (gitignored), set `ARCA_CUIT`, and run with `--args='--spring.profiles.active=arca-real'`.

#### 3. Frontend (React + Vite)
```bash
cd frontend
npm install
npm run dev
```
Web app available at **`http://localhost:5173`**.

---

### Seed Accounts

| Username | Password | Role | Access Scope |
| :--- | :--- | :--- | :--- |
| `admin` | `admin123` | `ADMIN` | Full access, users, points of sale, fiscal config & audit log |
| `encargado` | `facturador123` | `ENCARGADO` | Commercial ops + catalog, stock, bulk price updates & credit notes |
| `facturador` | `facturador123` | `FACTURADOR` | Invoicing, quotes, subscriptions, collections & clients |
| `contador` | `facturador123` | `CONTADOR` | Read-only: financial KPIs, Monotributo, reports, Libro IVA Ventas & audit log |

---

## Deployment & Documentation

- **[`docs/deploy-railway.md`](./docs/deploy-railway.md)** — Step-by-step guide to deploy the backend and PostgreSQL on Railway Free Plan and the frontend on Cloudflare Workers.
- **[`PRODUCT.md`](./PRODUCT.md)** — Product purpose, personas, capabilities, and scope constraints.
- **[`DESIGN.md`](./DESIGN.md)** — *Estudio Verde* design system, typography, and UI/UX patterns.
- **[`docs/brand/BRAND-GUIDELINES.md`](./docs/brand/BRAND-GUIDELINES.md)** — Brand mark specifications and visual identity rules.

---

## Team & Project Origin

Originally built for the **Software Development** course at **UTN FRM (Universidad Tecnológica Nacional — Facultad Regional Mendoza)** and evolved into **Facturitas v2.0**.

- **Original Team:** Franco Castellarin, Matías Oliva, Thiago Sinatra, Mailén Claros, and Karina Vega.
- **Original coursework repository:** [TPs-Desarrollo-de-Software](https://github.com/m4tiasnt/TPs-Desarrollo-de-Software)

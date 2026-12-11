<picture>
  <source media="(prefers-color-scheme: dark)" srcset="./docs/brand/facturitas-horizontal-dark.svg" />
  <source media="(prefers-color-scheme: light)" srcset="./docs/brand/facturitas-horizontal-light.svg" />
  <img alt="Facturitas" src="./docs/brand/facturitas-horizontal-light.svg" width="340" />
</picture>

**Facturitas** is a full-stack electronic invoicing platform integrated in real time with **ARCA / AFIP** (Argentina's national tax authority) via **WSAA** and **WSFEv1** — built with **Java 21**, **Spring Boot 3**, **PostgreSQL**, **TypeScript**, and **Vite**.

![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot 3](https://img.shields.io/badge/Spring%20Boot-3.2-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-14+-4169E1?logo=postgresql&logoColor=white)
![TypeScript](https://img.shields.io/badge/TypeScript-5-3178C6?logo=typescript&logoColor=white)
![Vite](https://img.shields.io/badge/Vite-6-646CFF?logo=vite&logoColor=white)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](./LICENSE)
[![Español](https://img.shields.io/badge/Lang-Espa%C3%B1ol-1E40AF)](README.md)

---

## Highlights

- **Real Fiscal Integration (ARCA / AFIP):** Signs *Login Ticket Requests* (TRA) in PKCS#7/CMS with **BouncyCastle**, caches and refreshes **WSAA** access tickets with automatic retry, and requests **CAE** authorization through **WSFEv1** (`JAX-WS`).
- **Concurrency & Transactional Isolation:** Synchronizes invoice numbering per point of sale and isolates each invoice in its own transaction (`TransactionTemplate`) across single and batch submissions.
- **Strict Fiscal State Machine:** Enforces lifecycle rules (`BORRADOR`, `EN_PROCESO`, `AUTORIZADA`, `RECHAZADA`, `ANULADA`) for **Factura C (Code 011)** invoices in Argentine Pesos (`ARS`).
- **Documents & Reporting:** Generates **Factura C PDFs** with official **fiscal QR codes** (iText 9) and exports consolidated reports in **PDF** and **Excel (`.xlsx`)** (Apache POI).
- **Modular Frontend (Zero Heavy Frameworks):** Decoupled **TypeScript + Vite** architecture with domain HTTP services, paginated client/item search modals, reactive totals, and XSS-safe DOM rendering.

---

## Preview

![Invoice listing, filters and ARCA batch submission](docs/screenshots/listado.png)

| Invoice creation & reactive totals | ARCA-authorized invoice with CAE |
| :---: | :---: |
| ![Create invoice form](docs/screenshots/formulario.png) | ![ARCA-authorized invoice detail](docs/screenshots/detalle-autorizada.png) |

<p align="center">
  <strong>Generated Factura C PDF with Official ARCA Fiscal QR Code</strong><br/><br/>
  <img src="docs/screenshots/factura-c-pdf.png" alt="Factura C PDF with official ARCA QR code" width="760" />
</p>

---

## Invoice State Machine

Every invoice follows strict lifecycle rules enforced by `EstadoFactura`:

| State | Edit | Submit to ARCA | Void (`ANULAR`) | Delete |
| :--- | :---: | :---: | :---: | :---: |
| **BORRADOR** *(Draft)* | Yes | Yes | Yes | Yes (hard delete) |
| **EN_PROCESO** *(Processing)* | No | No | No | No |
| **AUTORIZADA** *(Authorized)* | No | No | Yes | No |
| **RECHAZADA** *(Rejected)* | Yes | Yes | Yes | No |
| **ANULADA** *(Voided)* | No | No | No | No |

- Correlative invoice numbers and issue dates are assigned only upon ARCA authorization; drafts remain unnumbered (`Borrador #ID`).
- Batch submissions (`/api/facturas/informar-arca-lote`) execute each invoice in an independent transaction so partial failures or client disconnects never lose already-issued CAEs.

---

## Quick Start

### Prerequisites
- **Java 17–21** (JDK 21 recommended)
- **Node.js 18+** with `npm`
- **PostgreSQL 14+**
- **ARCA / AFIP Testing (Homologación) X.509 Certificate & Private Key** *(optional for local draft & catalog management)*

### 1. Database
```sql
CREATE DATABASE factura_arca;
```
Configure connection credentials via environment variables (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`) or in `backend/src/main/resources/application.properties`. The `model` schema and demo seed data (`poblar_db.sql`) are initialized automatically on startup.

### 2. ARCA / AFIP Credentials
Place locally inside `backend/` (gitignored):
- `backend/afip_private.key` — Unencrypted OpenSSL RSA private key.
- `backend/afip_certificado.crt` — Testing X.509 certificate issued by ARCA.

Set the required `ARCA_CUIT` environment variable (digits only) before starting the backend. WSAA tickets are automatically cached in memory and persisted to `backend/ta_wsfe_cache.xml` (up to 12 hours).

### 3. Backend (Spring Boot)
```powershell
# PowerShell
$env:ARCA_CUIT="YOUR_CUIT_WITHOUT_DASHES"
cd backend
.\gradlew.bat bootRun
```
```bash
# Linux / macOS
ARCA_CUIT=YOUR_CUIT_WITHOUT_DASHES ./gradlew -p backend bootRun
```
REST API available at `http://localhost:8080/api/facturas`.

### 4. Frontend (TypeScript + Vite)
```bash
cd frontend
npm install
npm run dev
```
Web client available at `http://localhost:5173`.

---

## Technical Reference

<details>
<summary><strong>Project Structure</strong></summary>

```text
.
├── backend/                                  # REST API (Spring Boot 3 + JPA + PostgreSQL + JAX-WS)
│   ├── src/main/java/com/facturaarca/
│   │   ├── arca/                             # ArcaWsaaClient (PKCS#7), ArcaWsfeClient (SOAP)
│   │   ├── wsfe/                             # SOAP classes generated from official WSDL
│   │   ├── config/                           # MVC & CORS config (WebConfig)
│   │   ├── controllers/                      # REST controllers & global error handler
│   │   ├── dto/                              # Request, response & pagination DTOs
│   │   ├── entities/                         # Domain JPA entities
│   │   ├── enums/                            # EstadoFactura & business rules
│   │   ├── repository/                       # Spring Data JPA repositories
│   │   ├── services/                         # FacturaService, ArcaService, FacturaPdfService, ReporteService, CatalogoService, ClienteService
│   │   └── util/                             # Formatting & SQL escaping helpers
│   └── src/main/resources/
│       ├── application.properties
│       └── poblar_db.sql
└── frontend/                                 # Web Client (TypeScript + HTML5 + Vite)
    ├── index.html / listado.ts               # Invoice listing, filters & batch submission
    ├── factura.html / factura.ts             # Create, edit & detail view
    ├── components/                           # Paginated modals, reactive table, toasts, paginator
    ├── models/                               # Domain models & API DTOs
    ├── services/                             # Domain-separated HTTP clients
    └── utils/                                # Calculations, formatting & DOM helpers
```

</details>

<details>
<summary><strong>REST API Endpoints</strong></summary>

#### Invoicing
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/facturas` | Paginated listing with filters (`fechaDesde`, `fechaHasta`, `estado`, `montoMinimo`, `clienteId`, `busqueda`, `informadaArca`, `pagina`, `tamanio`). |
| `GET` | `/api/facturas/{id}` | Full invoice detail with line items and totals. |
| `GET` | `/api/facturas/{id}/pdf` | Download individual Factura C PDF with fiscal QR code. |
| `POST` | `/api/facturas` | Create a new draft invoice (`BORRADOR`). |
| `PUT` | `/api/facturas/{id}` | Edit a `BORRADOR` or `RECHAZADA` invoice. |
| `DELETE` | `/api/facturas/{id}` | Hard-delete a `BORRADOR` invoice. |
| `POST` | `/api/facturas/{id}/anular` | Void an invoice (`BORRADOR`, `RECHAZADA`, or `AUTORIZADA`). |
| `POST` | `/api/facturas/{id}/informar-arca` | Request CAE via WSFEv1 and persist the fiscal result. |
| `POST` | `/api/facturas/informar-arca-lote` | Batch-submit invoices to ARCA with atomic per-invoice server orchestration. |

#### Catalogs & Search
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/clientes/buscar` | Paginated client search by business name or CUIT. |
| `GET` | `/api/articulos` | Item search filtered by price list (min 3 characters). |
| `GET` | `/api/articulos/buscar` | Paginated item search by code, name, or brand + price list. |
| `GET` | `/api/articulos/{id}/listas-precio` | Available price lists for an item. |
| `GET` | `/api/listas-precio` | Active price lists catalog. |
| `GET` | `/api/puntos-venta` | Configured points of sale catalog. |
| `GET` | `/api/condiciones-iva` | VAT conditions catalog (AFIP). |
| `GET` | `/api/tipos-moneda` | Currencies catalog (ARS). |

#### Consolidated Reports
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/reportes/facturas/pdf` | Consolidated landscape PDF report. |
| `GET` | `/api/reportes/facturas/excel` | Consolidated Microsoft Excel (`.xlsx`) report. |

</details>

---

## Team & Project Origin

Built as a team capstone for the **Software Development** course at **UTN FRM (Universidad Tecnológica Nacional — Facultad Regional Mendoza)** and extracted into a standalone repository for documentation and portfolio presentation.

- **Team:** Franco Castellarin, Matías Oliva, Thiago Sinatra, Mailén Claros, and Karina Vega.
- **Original coursework repository:** [TPs-Desarrollo-de-Software](https://github.com/m4tiasnt/TPs-Desarrollo-de-Software)

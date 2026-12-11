# ARCA / AFIP Electronic Invoicing System

🇺🇸 **English** | 🇦🇷 [Español](README.md)

![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot 3](https://img.shields.io/badge/Spring%20Boot-3.2-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-14+-4169E1?logo=postgresql&logoColor=white)
![TypeScript](https://img.shields.io/badge/TypeScript-5-3178C6?logo=typescript&logoColor=white)
![Vite](https://img.shields.io/badge/Vite-6-646CFF?logo=vite&logoColor=white)

Full-stack electronic invoicing platform integrated in real time with **ARCA / AFIP** (Argentina's national tax authority) via **WSAA** (PKCS#7/CMS cryptographic authentication) and **WSFEv1** (SOAP electronic authorization / CAE issuance).

Built with a **Java 21 + Spring Boot 3 REST API** backed by **PostgreSQL** and a modular **TypeScript + Vite** frontend, covering the full lifecycle of **Factura C (Code 011)** invoices—from draft creation to fiscal authorization, PDF rendering with official QR codes, and consolidated reporting.

### Engineering Highlights

- **Real Fiscal Integration (ARCA / AFIP):** Signs *Login Ticket Requests* (TRA) in PKCS#7/CMS using **BouncyCastle**, caches and refreshes **WSAA** access tickets with automatic retry, and authorizes invoices through **WSFEv1** (`JAX-WS`).
- **Concurrency & Transactional Resilience:** Synchronizes invoice authorization per point of sale and isolates each invoice in its own transaction (`TransactionTemplate`) for both single and batch submissions—preventing numbering collisions or losing already-issued CAEs on partial failures.
- **Documents & Reporting:** Generates **Factura C PDFs** with official **fiscal QR codes** (iText 9) and exports consolidated reports in **PDF** and **Excel (.xlsx)** (Apache POI).
- **Modular Frontend (Zero Heavy Frameworks):** Decoupled **TypeScript + Vite** architecture with domain-specific HTTP services, paginated client/item search modals, reactive invoice totals, and XSS-safe DOM manipulation.

### Tech Stack

- **Backend:** Java 21, Spring Boot 3.2, Spring Data JPA / Hibernate, PostgreSQL, JAX-WS, BouncyCastle, iText 9, Apache POI, Gradle.
- **Frontend:** TypeScript, HTML5, CSS3, Vite.

---

## Preview

### Invoice Listing, Filters & ARCA Batch Submission
![Invoice listing](docs/screenshots/listado.png)

### Invoice Creation with Paginated Modals & Reactive Totals
![Create invoice form](docs/screenshots/formulario.png)

### ARCA-Authorized Invoice Detail with CAE
![ARCA-authorized invoice detail](docs/screenshots/detalle-autorizada.png)

---

## Architecture

```mermaid
flowchart LR
    UI["Frontend<br/>TypeScript + Vite"] -->|REST / JSON| API["Backend<br/>Spring Boot 3"]
    API -->|JPA / Hibernate| DB[("PostgreSQL")]
    API -->|"1. PKCS#7 Signed TRA<br/>(BouncyCastle)"| WSAA["ARCA WSAA<br/>Auth & Ticket Cache"]
    WSAA -->|Token + Sign| API
    API -->|"2. CAE Request<br/>(JAX-WS SOAP)"| WSFE["ARCA WSFEv1<br/>Fiscal Authorization"]
    WSFE -->|CAE + Expiration| API
    API -->|iText 9 + Apache POI| DOCS["Factura C PDF + QR<br/>& Excel/PDF Reports"]
```

---

## Project Structure

```text
.
├── backend/                                  # REST API (Spring Boot 3 + JPA + PostgreSQL + JAX-WS)
│   ├── src/main/java/com/facturaarca/
│   │   ├── arca/                             # SOAP & WSAA integration clients
│   │   │   ├── ArcaWsaaClient.java           # PKCS#7 CMS-signed login with BouncyCastle
│   │   │   ├── ArcaWsfeClient.java           # WSFEv1: FECompUltimoAutorizado & FECAESolicitar
│   │   │   └── ResultadoAutorizacionArca.java# Fiscal authorization result DTO
│   │   ├── wsfe/                             # SOAP classes generated from the official WSDL
│   │   ├── config/                           # Centralized MVC & CORS config (WebConfig)
│   │   ├── controllers/                      # REST controllers (*RestController) & global error handler
│   │   ├── dto/                              # Request, response, and pagination DTOs
│   │   ├── entities/                         # Domain JPA entities
│   │   ├── enums/                            # EstadoFactura & business rules
│   │   ├── repository/                       # Spring Data JPA repositories & dynamic queries
│   │   ├── services/                         # Business logic (FacturaService, CatalogoService, ClienteService, ArcaService, FacturaPdfService, ReporteService)
│   │   └── util/                             # Receipt formatting & SQL escaping utilities
│   ├── src/main/resources/application.properties
│   ├── src/main/resources/poblar_db.sql      # Seed script with demo data
│   ├── afip_private.key                      # RSA private key for WSAA (gitignored)
│   ├── afip_certificado.crt                  # Testing X.509 certificate (gitignored)
│   └── build.gradle
└── frontend/                                 # Web Client (TypeScript + HTML5 + Vite)
    ├── config.ts                             # Base REST API URL (VITE_API_URL)
    ├── index.html                            # Invoice listing, filters, and batch actions
    ├── listado.ts                            # Listing view controller
    ├── factura.html                          # Create, edit, and detail view
    ├── factura.ts                            # Invoice form controller
    ├── styles.css                            # Responsive UI styling
    ├── components/                           # Decoupled UI components
    │   ├── BuscadorArticuloModal.ts          # Paginated item search modal
    │   ├── BuscadorClienteModal.ts           # Paginated client search modal
    │   ├── NotificadorToast.ts               # Non-intrusive toast notifications
    │   ├── PaginadorControl.ts               # Numeric pagination control
    │   └── TablaDetallesFactura.ts           # Reactive line-items table & totals
    ├── models/                               # Domain models (Factura, FacturaDetalle) & API DTOs
    ├── utils/                                # Calculation, formatting, and DOM helpers
    ├── services/                             # Domain-separated REST clients
    │   ├── FacturaService.ts                 # Invoice CRUD & ARCA authorization
    │   ├── ClienteService.ts                 # Paginated client search
    │   ├── ArticuloService.ts                # Items & price lists
    │   ├── CatalogoService.ts                # Points of sale, VAT conditions & currencies
    │   └── ReporteService.ts                 # PDF & Excel report downloads
    ├── package.json
    └── vite.config.js                        # Multi-page Vite configuration
```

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

- Issues **Factura C (Code 011)** receipts in **Argentine Pesos (ARS)**.
- Correlative invoice number and issue date are assigned only upon ARCA authorization; drafts remain unnumbered and display `Borrador #ID`.
- Submitting to ARCA transitions the invoice to `EN_PROCESO`, queries the last authorized number, requests a CAE via WSFEv1, and persists `AUTORIZADA` or `RECHAZADA`.
- Both single and batch submissions (`/api/facturas/informar-arca-lote`) run on the backend with independent per-invoice transactions (`TransactionTemplate`), ensuring already-authorized CAEs are preserved even if another invoice fails or the client disconnects.
- Rejected invoices can be corrected and retried; authorized invoices are immutable and can only be logically voided (`ANULADA`).

---

## Prerequisites

- **Java 17–21** (JDK 21 recommended)
- **Node.js 18+** with `npm`
- **PostgreSQL 14+**
- **ARCA / AFIP Testing (Homologación) Digital Certificate & Private Key**

---

## ARCA / AFIP Credentials Setup

To communicate with ARCA / AFIP testing services (WSAA + WSFEv1), provide:

1. **Private Key & X.509 Certificate** (excluded from Git via `.gitignore`), placed in `backend/`:
   - `backend/afip_private.key` — OpenSSL RSA private key (unencrypted)
   - `backend/afip_certificado.crt` — Testing X.509 certificate issued by ARCA

   > **Note:** If `ARCA_CUIT` is set but the `.key` / `.crt` files are missing, the backend still starts cleanly for local draft and catalog management and returns a clear error when attempting fiscal authorization.

2. **Required Environment Variable (`ARCA_CUIT`):**
   Must be set to the issuer's CUIT (without dashes) before starting the backend:
   ```powershell
   # PowerShell
   $env:ARCA_CUIT="YOUR_CUIT_WITHOUT_DASHES"
   cd backend
   .\gradlew.bat bootRun
   ```
   ```bash
   # Linux / macOS
   ARCA_CUIT=YOUR_CUIT_WITHOUT_DASHES ./gradlew bootRun
   ```

3. **WSAA Ticket Cache:**
   Access tickets (Token & Sign) are cached in memory and persisted locally to `backend/ta_wsfe_cache.xml` (valid for up to 12 hours, gitignored).

---

## Running Locally

### 1. Database (PostgreSQL)

Create the `factura_arca` database:
```sql
CREATE DATABASE factura_arca;
```

Configure connection credentials via environment variables (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`) or in `backend/src/main/resources/application.properties`:
```properties
spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/factura_arca}
spring.datasource.username=${DB_USERNAME:postgres}
spring.datasource.password=${DB_PASSWORD:postgres}
```

### 2. Backend (Spring Boot)

From `backend/`:
```bash
# Windows
gradlew.bat bootRun

# Linux / macOS
./gradlew bootRun
```
API base URL: `http://localhost:8080/api/facturas`

### 3. Frontend (Vite + TypeScript)

From `frontend/`:
```bash
npm install
npm run dev
```
Open `http://localhost:5173` in your browser.

---

## REST API Endpoints

### Invoicing
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/facturas` | Paginated listing with filters (`fechaDesde`, `fechaHasta`, `estado`, `montoMinimo`, `clienteId`, `busqueda`, `informadaArca`, `pagina`, `tamanio`). |
| `GET` | `/api/facturas/{id}` | Full invoice detail with line items and totals. |
| `GET` | `/api/facturas/{id}/pdf` | Download individual Factura C PDF with fiscal QR code. |
| `POST` | `/api/facturas` | Create a new draft invoice (`BORRADOR`). |
| `PUT` | `/api/facturas/{id}` | Update header and line items of an editable invoice (`BORRADOR` or `RECHAZADA`). |
| `DELETE` | `/api/facturas/{id}` | Hard-delete a `BORRADOR` invoice. |
| `POST` | `/api/facturas/{id}/anular` | Void an invoice (`BORRADOR`, `RECHAZADA`, or `AUTORIZADA`). |
| `POST` | `/api/facturas/{id}/informar-arca` | Submit a single invoice to ARCA (requests CAE via WSFEv1). |
| `POST` | `/api/facturas/informar-arca-lote` | Batch-submit invoices to ARCA with atomic per-invoice server orchestration. |

### Catalogs & Search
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

### Consolidated Reports
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/reportes/facturas/pdf` | Download consolidated landscape PDF report. |
| `GET` | `/api/reportes/facturas/excel` | Download consolidated Microsoft Excel (`.xlsx`) report. |

---

## Team & Project Origin

This project was built as a team capstone for the **Software Development** course at **UTN FRM (Universidad Tecnológica Nacional — Facultad Regional Mendoza)** and extracted into a standalone repository for documentation and portfolio presentation.

- **Team:** Franco Castellarin, Matías Oliva, Thiago Sinatra, Mailén Claros, and Karina Vega.
- **Original coursework repository:** [TPs-Desarrollo-de-Software](https://github.com/m4tiasnt/TPs-Desarrollo-de-Software)

# Facturitas v2.0 — Technical Handoff (Ready for Phase 4)

**Last updated:** 2026-12-27  
**Workspace:** `d:\Proyectos\facturitas` (branch `v2`)  
**Status:** **Phases 1, 2, and 3 COMPLETE & AUDITED** (Backend `V1`–`V8` + Full React 19 `Estudio Verde` Frontend + Public Share Links `/p/:token` & `/c/:token` + Brand Redesign + Audit Trail + Libro IVA Ventas + Abonos + Recibo X PDF + WhatsApp Nivel 1 + Integral Audit & Hardening).  
**Next milestone:** **Phase 4 — Docker, CI (GitHub Actions), Free Deployment & Public Demo Layer**.

---

## 1. Environment & Tooling Gotchas (READ FIRST)

- **Shell:** Windows PowerShell 5.1 — chain commands with `;` (not `&&` / `||`).
- **Java / Gradle:** Gradle 8.7 requires **JDK 21** (system default JDK 26 fails). Always run:
  ```powershell
  $env:JAVA_HOME="C:\Program Files\Java\jdk-21.0.12.1"
  cd d:\Proyectos\facturitas\backend
  .\gradlew.bat test bootJar
  ```
- **Local PostgreSQL 18:** Windows service `postgresql-x64-18` on `localhost:5432`, database `factura_arca`, schema `model`, credentials `postgres` / `postgres`. Flyway migrations `V1`–`V8` are applied cleanly.
- **Git:** Branch `v2` has uncommitted working changes — **never commit or push** unless explicitly asked by the user.
- **Frontend build & UI lint:**
  ```powershell
  cd d:\Proyectos\facturitas\frontend
  npm run build
  npx --yes impeccable detect src --json
  ```

---

## 2. Canonical Reference Files

| Purpose | Path |
| --- | --- |
| Master phase tracker & full REST API contract | `docs/v2-tracker.md` |
| Product scope, personas & non-goals | `PRODUCT.md` |
| Estudio Verde design system & UI contracts | `DESIGN.md` |
| Official brand guidelines & pure-vector SVGs | `docs/brand/BRAND-GUIDELINES.md` |
| Web favicons & app icons | `frontend/public/` |
| Branded PDF footer symbol | `backend/src/main/resources/brand/facturitas-symbol-132520.png` |
| Backend RBAC security rules | `backend/src/main/java/com/facturaarca/security/SecurityConfig.java` |
| Frontend RBAC helper | `frontend/src/utils/permissions.ts` |

---

## 3. Architecture Summary (What Is Already Built)

### Backend (`backend/` — Java 21, Spring Boot 3.2.5, PostgreSQL, Flyway `V1`–`V8`)
- **Auth & 4-Role RBAC (`V4`):** JWT stateless auth (`POST /api/auth/login`, `GET /api/auth/me`, `PUT /api/auth/cambiar-clave`) with 4 roles:
  - `ADMIN` (`admin` / `admin123`): full access, users, points of sale, fiscal config, audit log.
  - `ENCARGADO` (`encargado` / `facturador123`): commercial ops + catalog, stock, bulk price updates, credit notes & voids.
  - `FACTURADOR` (`facturador` / `facturador123`): invoicing, quotes, subscriptions, collections & clients.
  - `CONTADOR` (`contador` / `facturador123`): read-only financial dashboard, Monotributo gauge, reports, Libro IVA Ventas & audit log.
- **ARCA Gateway:** Pluggable `ArcaGateway` — `ArcaSimuladoGateway` (default, zero certs) and `ArcaRealGateway` (`@Profile("arca-real")`, real WSAA PKCS#7 + WSFEv1 SOAP).
- **Fiscal & Commercial Modules:**
  - **Comprobantes:** Factura A/B/C, Nota de crédito/débito (`CbtesAsoc`), auto-letter resolution, `ConceptoFactura` + service dates, real per-line IVA (`0%` on Factura C), Consumidor Final (`clienteId: null`), duplicate, batch ARCA (`TransactionTemplate`), branded PDF with ARCA QR + optional `aliasCbu`.
  - **Abonos mensuales (`V6`):** Recurring templates (`MENSUAL`/`BIMESTRAL`/`TRIMESTRAL`), 1-click create from invoice, batch monthly draft generator (`POST /api/abonos/generar-pendientes`).
  - **Presupuestos (`V3`):** CRUD, PDF A4, 1-click convert to draft invoice.
  - **Cobranzas (`V3` + `V6`):** Partial/full payments, annulment, client running-balance `Cuenta corriente`, **Recibo X PDF** (`GET /api/cobros/{id}/pdf`).
  - **Stock & Precios (`V3`):** `PRODUCTO`/`SERVICIO`, append-only `movimientos_stock`, auto-deduct on sale / auto-restock on NC, bulk percentage price update with dry-run preview & rounding.
  - **Libro IVA Ventas (`V6`):** Monthly live summary JSON, 2-sheet `.xlsx`, and ARCA Libro IVA Digital `.txt`.
  - **Auditoría (`V5`):** Immutable `model.auditoria_eventos` with JPA `Specification` filtering (index-friendly), before→after JSON diffs, per-entity timeline (`GET /api/auditoria/entidad/FACTURA_VENTA/{id}`), and UTF-8 BOM CSV export.
  - **Configuración fiscal (`V3` + `V6` + `V8`):** Emitter data (valid Módulo 11 CUIT, conditional Monotributo fields), Monotributo rolling 12-month tracking, optional `aliasCbu` & `titularCuenta`, global defaults. Zero PII on public `GET /api/config/sistema` (returns `modoArca`, `modoDemo`, dynamic `nombreFantasia`).
  - **Enlaces públicos (`V7`):** Unauthenticated read-only quote (`/p/:token` with online approve/reject on `ENVIADO`) & authorized invoice (`/c/:token`) links with PDF download and token rotation/revocation.

### Frontend (`frontend/` — React 19, TypeScript 5, Vite 6, Tailwind CSS v4, Motion 12, Lucide)
- **Visual System (`Estudio Verde` — see `DESIGN.md`):** Light-mode-first (`#132520` rail, `#F5F6F3` ground, `#FFFFFF` surfaces, `#0F6B54` pine-emerald brand, `#5FD1A8` dark-surface accent). `Switzer` (`tabular-nums`) for UI & money; self-hosted `IBM Plex Mono` (`frontend/src/assets/fonts/`) strictly for CAE/SKU/PdV codes.
- **Brand:** Pure-vector dome-up 3-segment *medialuna* (`<BrandLogo />`, zero `<mask>`, ~3% thinned on dark surfaces) + full web-icon pack in `frontend/public/`.
- **Code-Splitting:** All 14 pages lazy-loaded in `frontend/src/App.tsx` via `React.lazy` + `Suspense` (12 protected pages + `LoginPage` + `DocumentoPublicoPage`; zero chunk warnings).
- **14 Dedicated Pages:**
  1. `LoginPage.tsx` — Architectural split (Option A), zero PII pre-login, inline `¿Olvidaste tu contraseña?` admin-recovery hint.
  2. `DashboardPage.tsx` — Role-aware: financial KPIs + 6-month chart + Monotributo gauge for `ADMIN`/`CONTADOR`; operational shortcuts for `ENCARGADO`/`FACTURADOR`.
  3. `ComprobantesPage.tsx` — Top switcher (`Comprobantes | Abonos mensuales`), 5 gliding status buckets, search + `Filtros` popover, `Exportar` menu (PDF, Excel, **Libro IVA Ventas** modal), Floating Batch ARCA dock, Slide-Over detail drawer (CAE, cobranza inline + Recibo PDF/WhatsApp, Nota de crédito, `PDF + WhatsApp`, `Recordar pago`, `Repetir cada mes`, and **Trazabilidad** audit timeline).
  4. `NuevoComprobantePage.tsx` — Explicit `Consumidor Final` toggle (`clienteId: null`), auto-filled/locked IVA with 1-click `Cambiar`, auto-derived Concepto, flush `Observaciones` + `Resumen`, inline quick-create inside Client/Article Explorers, live CUIT Módulo 11 validation, automatic per-user `localStorage` draft recovery + navigation guard.
  5. `PresupuestosPage.tsx` — Gliding status tabs, CRUD modal, PDF, WhatsApp, 1-click convert to invoice.
  6. `CobrosPage.tsx` (*Cobranzas*) — `Cobros recibidos` (Recibo X PDF + WhatsApp + annul) & `Cuenta corriente` (`Recordar saldo por WhatsApp`).
  7. `ClientesPage.tsx` — Directory with live CUIT Módulo 11 validation, saldo link to Cuenta corriente, soft-delete/restore.
  8. `ArticulosPage.tsx` — Calm table (color reserved for low stock, role-gated Costo), portalized `⋯` row menu, stock movement modal, stock history drawer, bulk price update modal.
  9. `CatalogosPage.tsx` — Listas de precios, Rubros, Marcas (auto-generated codes, proper Spanish gender labels).
  10. `AuditoriaPage.tsx` — Compact 4-column activity ledger (`ADMIN` & `CONTADOR`), severity pills, `Filtros` popover (Module + Period), expandable `antes → después` diffs, clickable invoice links, CSV export.
  11. `PuntosVentaPage.tsx` — `ADMIN`-only PdV management with plain-Spanish `Modalidad ARCA` select.
  12. `UsuariosPage.tsx` — `ADMIN`-only 4-column team management, role tabs, scope summaries, per-user defaults, temp password generator + copy.
  13. `ConfiguracionPage.tsx` — `ADMIN`-only fiscal config, built-in Monotributo A–K scale auto-fill, live CUIT validation, optional `Alias / CBU` & `Titular`, unsaved-changes guard.
  14. `DocumentoPublicoPage.tsx` — Unauthenticated read-only viewer for shared quotes (`/p/:token`, approve/reject) and authorized invoices (`/c/:token`, balance breakdown, CAE/Alias copy, PDF).
- **Global Shell (`AppShell.tsx`):** OS-aware shortcut badge (`Ctrl K` on Windows/Linux, `⌘K` on macOS), self-service `Cambiar contraseña` modal for all users, smart logout/navigation unsaved-changes guard.

---

## 4. Hard Rules & User Decisions (Do NOT Regress)

1. **Naming & Capitalization:** Strict Sentence case in `es-AR`. Sidebar Operación = `Inicio`, `Comprobantes`, `Presupuestos`, `Cobranzas` (do **not** revert to `Cobros y cta. cte.`).
2. **Calm Tables:** Reserve color badges for exceptions (`Inactivo`, `Stock bajo`, `Crítico`, `Por cobrar`). Do not put green `Activo` or grey `Info` pills on every row.
3. **Zero Clipping:** Keep `<Select />` and table row action menus rendered via `createPortal(..., document.body)` with auto-flip. Keep search placeholders concise so they never truncate at `1024px+`.
4. **Consumidor Final:** Always pass `clienteId: null` (never create a fake client row).
5. **No Silent DB Auto-Saves:** Unsaved invoice drafts live strictly in `localStorage` scoped by `user.id`.
6. **Zero PII on `/login`:** Never display emitter Razón Social or CUIT before login.
7. **Zero SMTP Dependency:** Keep password management self-contained (`PUT /api/auth/cambiar-clave` + admin temp reset).
8. **Out of Scope for v2.0:** Multi-CUIT (v3), Dark Mode, Excel/CSV catalog import, ARCA Padrón A5, WhatsApp Cloud API (Meta).

---

## 5. Next Steps — Phase 4 (Docker, CI, Free Deployment & Public Demo Layer)

1. **Dockerization:**
   - Multi-stage `backend/Dockerfile` (Gradle/JDK 21 build → slim JRE 21 runtime, non-root user, `/actuator/health` healthcheck).
   - Multi-stage `frontend/Dockerfile` (Node 20 Vite build → Nginx alpine serving SPA with `try_files` + `/api` reverse proxy).
   - Root `docker-compose.yml` orchestrating `postgres:16-alpine` + `backend` + `frontend` with `.env.example`.
2. **CI Pipeline (`.github/workflows/ci.yml`):**
   - Backend job: JDK 21 + `./gradlew test bootJar`.
   - Frontend job: Node 20 + `npm ci && npm run build`.
3. **Public Demo Layer (Opt-in `VITE_DEMO_MODE=true`):**
   - Optional quick-fill role switcher (`Admin`, `Encargado`, `Facturador`, `Contador`) on `/login` ONLY when `VITE_DEMO_MODE=true` (zero impact on production builds).
   - Optionally refine Login left-panel commercial copy if requested by the user.
4. **Deployment Config & Live Screenshots:**
   - Free-tier deployment manifests (e.g. Render / Railway / Fly.io + Neon/Supabase Postgres + Vercel/Cloudflare Pages) and refreshed v2.0 screenshots for `README.md`.

---

## 6. Copy-Paste Starter Prompt for the Next Session

> Read `docs/v2-frontend-handoff.md`, `docs/v2-tracker.md`, `DESIGN.md`, and `PRODUCT.md`. Phases 1–3 are complete; let's plan and execute **Phase 4 (Docker, GitHub Actions CI, free deployment config, and opt-in `VITE_DEMO_MODE` layer)**.

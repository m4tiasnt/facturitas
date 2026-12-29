# Product

<!-- impeccable:product-schema 1 -->

## Platform

web

## Users

Argentine PyMEs, shops, service studios, monotributistas, and their accountants managing day-to-day electronic invoicing (ARCA / AFIP), quotes, collections, recurring subscriptions, inventory, and fiscal reporting across up to 4 roles (`ADMIN`, `ENCARGADO`, `FACTURADOR`, `CONTADOR`).

## Product Purpose

Provide a fast, cohesive, end-to-end commercial and fiscal workspace integrated with **ARCA / AFIP** (`WSAA` + `WSFEv1`) — replacing fragmented spreadsheets and ARCA's clunky web portal with a unified workflow covering invoices (A/B/C + Credit/Debit Notes), quotes, monthly subscriptions, collections & accounts receivable, real-time stock, Libro IVA Ventas, and an immutable audit trail.

## Positioning

A calm, high-craft Argentine billing & commercial management platform built for real everyday speed:
- Single and batch ARCA authorization (`TransactionTemplate` per-invoice isolation) with pluggable `ArcaSimuladoGateway` (zero-certificate local/demo mode) and `ArcaRealGateway` (`arca-real` profile for Homologación/Producción).
- Full Argentine fiscal rules out of the box: auto-resolved letter (`A`/`B`/`C`), Notas de crédito/débito (`CbtesAsoc`), Consumidor Final anonymous sales (`clienteId: null`), Monotributo rolling 12-month cap gauge, Módulo 11 CUIT validation, and Libro IVA Ventas (`.xlsx` + ARCA Libro IVA Digital `.txt`).
- Integrated commercial cycle: Presupuestos (1-click convert to invoice), Abonos mensuales (batch monthly draft generation), Cobranzas (partial/full payments, Recibo X PDF, client Cuenta corriente), Stock (append-only ledger, auto-deduct/restock), WhatsApp Nivel 1 (PDF + chat, payment reminders with Alias/CBU), and Auditoría (immutable event log + CSV export).

## Operating Context

Runs as a **React 19 + TypeScript + Vite 6 + Tailwind CSS v4 + Motion 12** SPA (`frontend/`, `http://localhost:5173`) backed by a **Java 21 + Spring Boot 3.2 + PostgreSQL 18 + Flyway (`V1`–`V2`)** REST API (`backend/`, `http://localhost:8080/api`).

Primary operating areas (14 lazy-loaded pages: 12 protected workspace pages + Login + Public Document view):
- **Operación:** Inicio (role-aware financial/Monotributo or operational dashboard), Comprobantes (gliding status tabs + Abonos mensuales tab + Libro IVA Ventas modal + slide-over detail with Audit Traceability & WhatsApp), Nuevo comprobante (local draft recovery + inline Explorer quick-create), Presupuestos, Cobranzas (`Cobros recibidos` + `Cuenta corriente`).
- **Catálogo:** Clientes, Artículos y stock (movements, history drawer, bulk price updates), Listas y catálogos.
- **Control / Administración:** Auditoría (`ADMIN` & `CONTADOR`), Puntos de venta (`ADMIN`), Usuarios (`ADMIN`), Configuración fiscal (`ADMIN`, Monotributo scales + Alias/CBU).

## Capabilities and Constraints

- Strict fiscal lifecycle (`BORRADOR`, `EN_PROCESO`, `AUTORIZADA`, `RECHAZADA`, `ANULADA`): authorized invoices are immutable and corrected via electronic Notas de crédito (`CbtesAsoc`).
- 4-role RBAC (`ADMIN`, `ENCARGADO`, `FACTURADOR`, `CONTADOR` read-only) enforced in Spring Security (`SecurityConfig`) and mirrored in UI permissions (`frontend/src/utils/permissions.ts`).
- Strict Light-Mode-first **Estudio Verde** design system (`DESIGN.md`) with Argentine Spanish (`es-AR`), ARS (`$ 180.000,00`), `DD/MM/YYYY` dates, and Sentence case capitalization.
- Zero PII exposed before authentication (`/login` only receives `modoArca`, `modoDemo`, and `nombreFantasia`).
- Self-service password change (`PUT /api/auth/cambiar-clave`) + Admin temporary password reset (zero SMTP dependency).
- Explicitly out of scope for v2.0: Multi-CUIT emitter profiles (v3), Excel/CSV catalog bulk import, live ARCA Padrón A5 lookup, WhatsApp Cloud API (Meta), Dark Mode.

## Brand Commitments

- Name: **Facturitas**.
- Visual identity: **Estudio Verde** (`#132520` rail, `#F5F6F3` alabaster ground, `#0F6B54` pine-emerald brand, `#5FD1A8` dark-surface accent) + pure-vector dome-up 3-segment geometric *medialuna* & outlined Switzer Bold wordmark (`docs/brand/BRAND-GUIDELINES.md`, `frontend/src/components/ui/BrandLogo.tsx`, `frontend/public/`).
- Typography: `Switzer` (`tabular-nums`) for UI & financial figures; self-hosted `IBM Plex Mono` strictly for opaque codes (CAE, SKU, Punto de Venta).
- Brand mark printed cleanly in PDF footers (`FacturaPdfService` — Facturas, Presupuestos, Recibo X).

## Evidence on Hand

- Full working backend (`backend/`, Flyway `V1`–`V2`, JUnit 5/Mockito/WebMvcTest passing on JDK 21) and frontend (`frontend/`, strict `tsc -b && vite build` clean, `impeccable detect src --json` = `[]`).
- Brand assets in `docs/brand/` and `frontend/public/`.
- No customer testimonials, case studies, or press quotes exist in the repo; never fabricate them.

## Product Principles

- Keep routine, recurring, and batch ARCA invoicing dramatically faster and calmer than ARCA's official portal.
- Make fiscal state, CAE authorization, and irreversible actions unmistakable.
- Preserve keyboard-first, low-friction data entry (`Ctrl K`/`⌘K`, `N`, `↑↓ Enter Esc`, inline quick-create, local draft recovery).
- Keep every message, error, label, and PDF authentic Argentine Spanish (`es-AR`).

## Accessibility & Inclusion

- Keyboard-friendly everyday data entry targeting WCAG AA contrast (including `#93ABA2` on `#132520`), OS-aware shortcut hints (`Ctrl K` on Windows/Linux, `⌘K` on macOS), and `prefers-reduced-motion` support via `<MotionConfig reducedMotion="user">`.

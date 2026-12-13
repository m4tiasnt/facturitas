# Facturitas v2.0 — Design System (`Estudio Verde`)

## 1. Visual Direction & Palette

Facturitas v2.0 uses a Light-Mode-first financial & commercial workspace palette called **Estudio Verde**: a deep obsidian-forest navigation rail framing a crisp white & warm-alabaster operating surface, accented by pine-emerald actions.

| Token | Hex | Usage |
|---|---|---|
| `--color-rail` | `#132520` | Left navigation rail & Login architectural split panel |
| `--color-rail-surface` | `#1B332C` | Active rail item pill & user badge container |
| `--color-rail-border` | `#244037` | Subtle dividers inside dark rail |
| `--color-rail-ink` | `#F2F5F3` | Primary rail text |
| `--color-rail-muted` | `#93ABA2` | Rail group headers & secondary labels (≥ 4.5:1 AA on `#132520`) |
| `--color-rail-accent` | `#5FD1A8` | Active rail icons & mint medialuna emblem on dark ground |
| `--color-ground` | `#F5F6F3` | Warm alabaster application canvas |
| `--color-surface` | `#FFFFFF` | Cards, tables, forms, drawers & modals |
| `--color-surface-tint` | `#F9FAF8` | Table headers, secondary inputs, subtle footers |
| `--color-border` | `#E2E6DF` | Default hairline borders |
| `--color-border-strong` | `#C5CCC0` | Hover/interactive borders |
| `--color-ink` | `#111A17` | Primary headings, totals & table primary values |
| `--color-ink-secondary` | `#41514B` | Secondary body copy, unit prices & labels |
| `--color-ink-muted` | `#65766F` | Captions, table metadata, helper text |
| `--color-brand` | `#0F6B54` | Primary CTAs, active rings, brand mark on light ground |
| `--color-brand-hover` | `#0B5542` | Primary CTA hover state |
| `--color-brand-soft` | `#EBF7F3` | Active tab fill, soft action buttons, filter chips |
| `--color-brand-border` | `#B5DFD2` | Soft brand outlines & CAE confirmation banners |

### Semantic Status Tokens
- **Autorizada / Cobrada / Stock OK:** `#047857` ink on `#ECFDF5` with `#A7F3D0` border
- **Por cobrar / Parcial / Nota de crédito / Advertencia:** `#B45309` ink on `#FFFBEB` with `#FDE68A` border
- **Rechazada / Stock bajo / Crítico / Acción destructiva:** `#B91C1C` ink on `#FEF2F2` with `#FECACA` border
- **Enviado / En proceso / Nota de débito / Solo lectura:** `#1D4ED8` ink on `#EFF6FF` with `#BFDBFE` border
- **Calm Signal Rule:** Never badge healthy/default states (`Activo`, `Info`, normal stock) with loud colored pills on every row; reserve color strictly for exceptions (`Inactivo`, `Stock bajo`, `Crítico`, `Por cobrar`).

---

## 2. Typography & Editorial Copy

- **Primary UI & Financial Numerals:** **`Switzer`** (`400`, `500`, `600`, `700`) with `font-variant-numeric: tabular-nums` (`.tabular`) applied to **all** currency amounts, dates, CUITs, quantities, and invoice numbers.
  - Line-item pricing hierarchy uses unified `Switzer` `tabular-nums`: `Precio unit.` at weight `500` (`#41514B`) and `Subtotal`/`Total` at weight `600` (`#111A17`).
- **Machine Codes Only:** Self-hosted **`IBM Plex Mono`** (`400`, `500`, bundled in `frontend/src/assets/fonts/`) strictly for opaque identifiers (ARCA CAE codes, Article SKUs, Punto de Venta prefixes, generated temporary passwords).
- **Editorial Standard (`es-AR`):**
  - Strict **Sentence case** on headings, nav items, tabs, buttons, and labels (`Artículos y stock`, `Listas y catálogos`, `Puntos de venta`, `Nota de crédito`, `Cuenta corriente`, `Abonos mensuales`).
  - Keep acronyms (`ARCA`, `IVA`, `CUIT`, `CUIL`, `DNI`, `CAE`, `PDF`, `CSV`, `CBU`) and official ARCA fiscal names (`Consumidor Final`, `Responsable Inscripto`, `Monotributo`, `Libro IVA Ventas`) capitalized.
  - Short toast titles omit trailing periods.

---

## 3. Brand Emblem & Signature Moves

- **`<BrandLogo />`** (`frontend/src/components/ui/BrandLogo.tsx`): Renders the pure-vector 3-segment geometric *medialuna* (`30°` channels, dome-up, zero `<mask>`) paired with custom-kerned outlined Switzer Bold typography from [`docs/brand/BRAND-GUIDELINES.md`](docs/brand/BRAND-GUIDELINES.md). Uses the `~3%` optically thinned dark-surface geometry on `#132520` surfaces and the dedicated small-size favicon pack in `frontend/public/`.
- **Branded PDFs (`FacturaPdfService`):** Facturas A/B/C, Notas de crédito/débito, Presupuestos, and Recibo X embed `backend/src/main/resources/brand/facturitas-symbol-132520.png` + `"Emitido con Facturitas"` cleanly in the page footer (never cluttering the official ARCA fiscal header).
- **`<FiscalStamp />`**: Rectangular stamped fiscal badges (`FC A`, `FC B`, `FC C`, `NC A/B/C`, `ND A/B/C`, `PRE`) with crisp 1.5px outlines and tactile stamp-settle animation upon ARCA authorization.
- **Monotributo Recategorización Gauge**: Rolling 12-month revenue bar on the Dashboard (`ADMIN` & `CONTADOR`) with 80% amber and 95% crimson alert thresholds.
- **Honest Environment Signaling**: Sidebar footer displays `Simulación · Sin CAE real` (or `Homologación · Pruebas ARCA`) only in non-production profiles; stays quiet in production. Zero `WSFEv1` jargon.

---

## 4. Standardized Controls & Layout Contracts

- **Portalized `<Select />` (Zero Native `<select>` Arrows)**: Every dropdown across the entire application uses `<Select />` (`frontend/src/components/ui/Select.tsx`) rendered via `createPortal(..., document.body)` with `position: fixed`, automatic viewport **flip-up** (prevents modal scroll stretching and bottom clipping), `min-width: 240px`, multi-line wrapping sublabels, and keyboard navigation.
- **Portalized Row Overflow Menus**: Table row action popovers (e.g. `ArticulosPage` `⋯`) render via `createPortal` with auto-flip so bottom rows never clip inside `overflow-hidden` cards.
- **Standardized High-Cardinality Picker (`<EntityExplorerModal />`)**: Clients & Articles selectors use `<EntityExplorerModal />` (6 rows/page, keyboard `↑↓ Enter Esc`, optional inline quick-create without leaving the page).
- **Live CUIT Validation (`<CuitValidationHint />`)**: Real-time Argentine Módulo 11 check-digit validation in `ClientesPage`, `NuevoComprobantePage` inline create, and `ConfiguracionPage`.
- **Full Dedicated Pages (12 Routes, `React.lazy` Code-Split)**: `Inicio`, `Comprobantes` (with `Abonos mensuales` & `Libro IVA Ventas` modal), `Nuevo comprobante`, `Presupuestos`, `Cobranzas` (`Cobros recibidos` + `Cuenta corriente`), `Clientes`, `Artículos y stock`, `Listas y catálogos`, `Auditoría`, `Puntos de venta`, `Usuarios`, `Configuración fiscal`.
- **Unsaved Changes & Local Draft Recovery**: `UnsavedChangesContext` guards sidebar navigation and logout; `NuevoComprobantePage` quietly persists drafts in `localStorage` scoped per `user.id` (never polluting PostgreSQL until explicit user action).
- **Responsive Tables & Zero-Clip Search Bars**: All tables use 4–6 scannable columns + `.table-scroll-container` + `.table-sticky-right`; every search input has generous width and concise placeholders that never truncate at `1024px+`.
- **Privacy-First Login (Option A — Architectural Split)**: `/login` exposes zero taxpayer PII before authentication, with an inline admin-recovery note under `¿Olvidaste tu contraseña?`.

---

## 5. Motion & Interaction Grammar (`motion/react`)

Wrapped globally in `<MotionConfig reducedMotion="user">` with snappy `140–240ms` durations and `[0.16, 1, 0.3, 1]` ease-out curves:
- **Gliding Active Pills**: Spring-animated `layoutId` pills on the sidebar navigation and page tabs (`Comprobantes`, `Presupuestos`, `Cobranzas`, `Catálogos`, `Auditoría`, `Usuarios`).
- **Tactile CAE Stamp**: Scale-and-settle stamp animation on newly authorized comprobantes and CAE cards.
- **Floating Batch ARCA Dock**: Smooth slide-up dark dock when selecting draft/rejected invoices for batch authorization.
- **Click-to-Copy Morph**: `<CopyButton />` morphs `Copy` → emerald `Check` on CUIT and CAE codes.
- **OS-Aware Keyboard Shortcuts**: Command Palette shows `Ctrl K` on Windows/Linux and `⌘K` on macOS; `N` opens *Nuevo comprobante*; `↑↓ Enter Esc` navigates pickers and dropdowns.

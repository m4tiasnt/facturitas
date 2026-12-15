# Facturitas — Brand & Logo Guidelines

> Compact production reference and asset handover for **Facturitas** (**Estudio Verde** v2.0 direction).

## 1. The Logo

- **Idea:** A grounded, three-segment geometric *medialuna* divided by exact 30° radial channels paired with optically kerned, vector-outlined **Switzer Bold** typography — turning Facturitas's warm Argentine pun into a calm, architectural fintech mark.
- **Technical guarantee:** All master SVGs are 100% pure flat vector `<path>` geometry — zero `<mask>`, zero `<text>`, zero filters, zero embedded rasters (`svg_audit.py` score `100/100` on symbols, `99/100` on outlined lockups).
- **Versions:**
  - **Primary horizontal lockup:** `facturitas-horizontal-light.svg` (light surfaces) · `facturitas-horizontal-dark.svg` (`#132520` dark sidebar rail & dark-background README header)
  - **Stacked lockup:** `facturitas-stacked-light.svg` · `facturitas-stacked-dark.svg`
  - **Symbol only:** `facturitas-symbol.svg` (primary `#0F6B54`) · `facturitas-symbol-dark.svg` (thinned `#5FD1A8` for dark surfaces) · `facturitas-symbol-small.svg` (dedicated `16–24 px` small-size cut with wider 20-unit channels)
  - **Wordmark only:** `facturitas-wordmark-light.svg` · `facturitas-wordmark-dark.svg`

## 2. Clear Space

Keep a clear zone of at least **`1 × H`** around the logo on all sides, where **`H`** equals the cap height of the **`F`** in the wordmark (or `25%` of the symbol's width when using the symbol alone). The clear zone scales proportionally with the logo.

## 3. Minimum Size

| Version | Screen | Print | File to use |
| :--- | :--- | :--- | :--- |
| **Horizontal lockup** | `104 px` wide | `28 mm` wide | `facturitas-horizontal-light.svg` / `-dark.svg` |
| **Stacked lockup** | `72 px` wide | `20 mm` wide | `facturitas-stacked-light.svg` / `-dark.svg` |
| **Symbol (standard)** | `24 px` wide | `8 mm` wide | `facturitas-symbol.svg` / `-dark.svg` |
| **Symbol (favicon / tiny)** | `16 px` wide | `6 mm` wide | `facturitas-symbol-small.svg` or `web-icons/facturitas-favicon.svg` |

## 4. Colour Palette (Estudio Verde)

| Role | Name | HEX | RGB | CMYK (approx.) | Pantone (approx.) | Contrast |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Primary mark (light bg)** | Pine Emerald | `#0F6B54` | `15, 107, 84` | `86, 0, 21, 58` | `3295 C` | `6.4:1` on `#FFFFFF` |
| **Dark rail / app tile** | Obsidian Forest | `#132520` | `19, 37, 32` | `49, 0, 14, 85` | `5535 C` | — |
| **Primary mark (dark bg)** | Mint Accent | `#5FD1A8` | `95, 209, 168` | `55, 0, 20, 18` | `338 C` | `9.5:1` on `#132520` |
| **Wordmark (light bg)** | Deep Ink | `#111A17` | `17, 26, 23` | `35, 0, 12, 90` | `Black 7 C` | `17.6:1` on `#FFFFFF` |
| **Wordmark (dark bg)** | Rail Ink | `#F2F5F3` | `242, 245, 243` | `1, 0, 1, 4` | — | `14.3:1` on `#132520` |
| **Canvas neutral** | Warm Alabaster | `#F5F6F3` | `245, 246, 243` | `0, 0, 1, 4` | — | — |

*(CMYK and Pantone values are close approximations — verify against a physical swatch book before offset/spot print production.)*

**Approved logo / background pairings:**
- **Light backgrounds (`#FFFFFF`, `#F5F6F3`):** Pine Emerald `#0F6B54` symbol + Deep Ink `#111A17` wordmark (`facturitas-horizontal-light.svg`), or one-colour black (`variants/facturitas-horizontal-black.svg`) for monochrome Factura C PDF printouts.
- **Dark backgrounds (`#132520` sidebar rail, dark headers):** Optically thinned Mint Accent `#5FD1A8` symbol + Rail Ink `#F2F5F3` wordmark (`facturitas-horizontal-dark.svg`), or pure white (`variants/facturitas-horizontal-white.svg`).
- **App icon / social avatar:** Mint Accent `#5FD1A8` medialuna on Obsidian Forest `#132520` tile (`web-icons/facturitas-app-icon.svg`), or White `#FFFFFF` medialuna on Pine Emerald `#0F6B54` tile (`variants/facturitas-symbol-app-icon.svg`).

## 5. Typography

- **Logo wordmark:** Outlined **Switzer Bold (700)** with custom optical logo kerning (stored as pure vector paths — never re-type the logo wordmark in live text).
- **UI & headings:** **Switzer** (`400`, `500`, `600`, `700` — Indian Type Foundry / Fontshare free commercial licence). Fallback: `system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif`.
- **Fiscal codes (CAE, SKU, PdV, Alias/CBU):** **IBM Plex Mono** (`400`, `500` — SIL Open Font License, bundled in `frontend/src/assets/fonts/`). Note: monetary amounts, dates, and CUITs use `Switzer` with `font-variant-numeric: tabular-nums` (`.tabular`) per `DESIGN.md`.

## 6. Don'ts

- Don't stretch, squash, or rotate the medialuna (always keep it horizontal and dome-up).
- Don't recolour outside the Estudio Verde palette (replace legacy `#1E40AF` cobalt blue everywhere).
- Don't add drop shadows, outer strokes, bevels, or gradients.
- Don't rearrange or resize the symbol relative to the wordmark inside a lockup.
- Don't recreate the wordmark with live `<text>` — always use the outlined SVG masters.

## 7. Asset Inventory & Handover for Integration Agent

All production assets live under `docs/brand/`:

```text
docs/brand/
├── facturitas-horizontal-light.svg       # README light mode, light headers, login light panel
├── facturitas-horizontal-dark.svg        # #132520 sidebar rail, README dark mode (optically thinned mark)
├── facturitas-stacked-light.svg          # Centered light lockup (splash / print / social)
├── facturitas-stacked-dark.svg           # Centered dark lockup (thinned mark)
├── facturitas-symbol.svg                 # Standalone symbol (#0F6B54, 256×256)
├── facturitas-symbol-dark.svg            # Standalone dark-surface symbol (#5FD1A8, ~3% thinned)
├── facturitas-symbol-small.svg           # Dedicated 16–24 px cut (wider 20-unit channels)
├── facturitas-wordmark-light.svg         # Outlined Switzer Bold wordmark (#111A17)
├── facturitas-wordmark-dark.svg          # Outlined Switzer Bold wordmark (#F2F5F3)
├── variants/                             # One-colour black/white/mono SVGs + transparent PNGs (512/800/1200 px)
├── web-icons/                            # Ready-to-deploy web & PWA icon bundle:
│   ├── facturitas-favicon.svg            # Installed at frontend/public/favicon.svg
│   ├── facturitas-app-icon.svg           # Obsidian #132520 tile + Mint #5FD1A8 small-cut medialuna
│   ├── favicon.ico                       # Multi-size 16/32/48 ICO
│   ├── favicon-16.png / -32.png / -48.png
│   ├── apple-touch-icon.png              # 180×180 iOS touch icon
│   ├── icon-192.png / icon-512.png / maskable-512.png
│   ├── site.webmanifest                  # Update name/theme_color (#132520) as needed
│   └── head-snippet.html                 # Drop-in <link> tags for frontend/index.html
├── presentation/
│   ├── brand-board.html                  # Interactive presentation board with 6 SaaS mockups
│   └── slides/                           # Exported PNG slides
└── BRAND-GUIDELINES.md                   # This guide
```

### Integration Status
1. **`frontend/src/components/ui/BrandLogo.tsx`:** Integrated using pure-fill `<path>` geometry (zero `<mask>` or `useId()`).
2. **Favicon & PWA icons (`frontend/public/`):** Installed (`favicon.svg`, `favicon.ico`, `apple-touch-icon.png`, `icon-192.png`, `icon-512.png`, `maskable-512.png`, `site.webmanifest`) and linked from `frontend/index.html`.
3. **README (`README.md` / `README.en.md`):** Point directly to `./docs/brand/facturitas-horizontal-light.svg` and `./docs/brand/facturitas-horizontal-dark.svg`.
4. **PDF footer (`FacturaPdfService`):** Uses `backend/src/main/resources/brand/facturitas-symbol-132520.png`.

## 8. Verification & Legal Note

- **Tested & verified:** All master symbols passed `svg_audit.py` at `100/100` (outlined lockups `99/100`), checked on light (`#FFFFFF`), dark (`#132520`), and small (`16/32/64 px`) scales, with dedicated `16–24 px` small-size channels (`20 u`) and `~3%` thinned reversed geometry for dark backgrounds.
- **Trademark clearance:** Automated logo checks cannot guarantee legal clearance. Before public commercial launch, run an official trademark search (e.g., INPI Argentina) and a reverse-image search on the final symbol.

---
description: Reglas de ingeniería, UX, dominio fiscal argentino y entorno local para Facturitas v2.0.
---

# Facturitas v2.0 — Reglas del proyecto

Antes de iniciar cambios estructurales o una nueva fase, leé `docs/v2-frontend-handoff.md` y `DESIGN.md` (y `docs/v2-tracker.md` para el contrato API y migraciones).

## 1. Arquitectura, Backend y PostgreSQL

- **Hibernate 6 + PostgreSQL (prohibido `null` en JPQL `LOWER/CONCAT`):** Nunca escribas filtros opcionales en JPQL del estilo `(:q IS NULL OR LOWER(col) LIKE LOWER(CONCAT('%', :q, '%')))`. En PostgreSQL, Hibernate 6 tipa parámetros `null` como `bytea` y dispara `500` en runtime. Usá `JpaSpecificationExecutor<T>` con `Specification` dinámica (además aprovecha los índices B-Tree).
- **Inmutabilidad fiscal:** Los comprobantes en estado `AUTORIZADA` nunca se editan ni se eliminan; toda corrección se realiza mediante Nota de Crédito electrónica asociada (`CbtesAsoc`).
- **Privacidad pre-autenticación:** Los endpoints públicos previos al login (`/login`) solo pueden exponer `modoArca` y `nombreFantasia`. Nunca expongas CUIT, razón social/titular real, domicilios ni emails antes de autenticar.
- **Sin dependencias externas pagas ni SMTP:** Facturitas v2.0 funciona en modo local/demo sin servidor SMTP ni API paga de WhatsApp. La gestión de contraseñas se resuelve con cambio propio (`PUT /api/auth/cambiar-clave`) y reseteo temporal por `ADMIN`; el envío por WhatsApp usa Nivel 1 (`wa.me` + descarga PDF).
- **RBAC coherente (4 roles):** Todo permiso nuevo debe aplicarse en Spring Security (`SecurityConfig`) y reflejarse en `frontend/src/utils/permissions.ts` para `ADMIN`, `ENCARGADO`, `FACTURADOR` y `CONTADOR` (solo lectura).

## 2. UI/UX y Sistema de Diseño (*Estudio Verde*)

- **Calm Signal Rule (cero ruido visual):** No pongas pills/badges repetitivos para el estado normal en cada fila (`Activo`, `Info`, etiquetas redundantes en headers). Mostrá badges solo para excepciones (`Inactivo`, `Crítico`, `Advertencia`) o estados fiscales reales. Priorizá tablas calmas de 4–5 columnas con jerarquía clara.
- **Cero recortes y overlays portalizados:** Verificá que ningún placeholder, título, botón ni opción de filtro quede truncado. Todo `<Select>` y menú contextual (`⋯`) dentro de modales o tablas con `overflow-hidden` debe renderizarse mediante Portal con auto-flip vertical para no estirar ni romper el scroll del modal.
- **Atajos conscientes del SO:** Nunca hardcodees `⌘` en la UI. Mostrá `Ctrl K` en Windows/Linux y `⌘K` en macOS (usar la detección centralizada en `AppShell` / `CommandPalette`).
- **Mensajes honestos basados en estado real:** No muestres advertencias genéricas falsas (por ejemplo, avisar de borradores sin guardar al cerrar sesión sin comprobar primero si realmente existe un borrador activo).
- **Catálogos grandes con Explorer modal:** Para entidades que crecen en volumen (clientes, artículos), usá búsqueda paginada + modal Explorer reutilizable y sin botones que naveguen fuera perdiendo el formulario en curso. La gestión completa vive en su propia página dedicada, no en modales chicos.
- **Vocabulario e idioma (`es-AR`):** Respetá el vocabulario acordado (`Cobranzas` en lugar de `Cobros y cta. cte.`, `Modalidad ARCA` en lugar de `Tipo de emisión`), Sentence case en español, moneda ARS `$ 180.000,00` y fechas `DD/MM/YYYY`.
- **Identidad visual y alcance:** Mantené el modo claro *Estudio Verde* y la marca vectorial pura (`DESIGN.md`, `docs/brand/BRAND-GUIDELINES.md`). No implementes Dark Mode ni inventes testimonios/casos de clientes ficticios.

## 3. Seguridad y Git

- Nunca hagas `git commit` ni `git push` salvo pedido explícito del usuario.
- Nunca incluyas certificados reales de ARCA (`afip_private.key`, `afip_certificado.crt`) en el repositorio.

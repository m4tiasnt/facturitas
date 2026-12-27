# Facturitas v2.0 — Evolution Tracker

Branch: `v2`

## Phase Checklist

- [x] **Phase 1 — Backend Foundation**: Entities, JPA Auditing, `BigDecimal` precision, Flyway migrations, Spring Security + JWT, pluggable `ArcaGateway`, OpenAPI/Swagger UI
- [x] **Phase 2 — Backend Feature Expansion**: Dashboard KPIs & charts API, full CRUD endpoints (Clientes, Artículos/Precios, Rubros, Marcas, Listas de Precio, Puntos de Venta, Usuarios), V3 full Argentine billing/stock/cobros/presupuestos, V4 4-role RBAC (`ADMIN`, `ENCARGADO`, `FACTURADOR`, `CONTADOR`), V5 append-only `auditoria_eventos` + CSV export, V6 `abonos_mensuales` + Recibo X PDF + Libro IVA Ventas (Excel & TXT ARCA) + `aliasCbu`, V7 public share tokens (`/p/:token`, `/c/:token`), V8 audit hardening, seed integrity, partial unique & FK indexes, and 74 JUnit 5 + Mockito / WebMvcTest automated tests
- [x] **Phase 3 — React + TypeScript + Vite Frontend Overhaul**: Complete React 19 + TypeScript + Tailwind CSS v4 + Motion migration (`Estudio Verde` + new geometric medialuna brand), route-level `React.lazy` code-splitting, Architectural Split Login (zero PII), JWT interceptor, 4-role guards, `⌘K` Command Palette, Dashboard with Monotributo 12-month gauge, Comprobantes + Abonos mensuales + Libro IVA Ventas modal + slide-over detail with Audit Traceability & WhatsApp Level 1 (PDF + WhatsApp + payment reminders), Nuevo Comprobante (auto A/B/C letter, Consumidor Final `clienteId: null`, local draft recovery, live CUIT Módulo 11 validation), Presupuestos (1-click convert + WhatsApp), Cobranzas (Cobros recibidos with Recibo X PDF + WhatsApp, Cuenta corriente), Clientes, Artículos & Stock (movements, history drawer, bulk price update), Listas y Catálogos, Auditoría, Puntos de Venta, Usuarios (per-user defaults), Configuración Fiscal (Monotributo scales + Alias/CBU), and `DESIGN.md`
- [ ] **Phase 4 — Docker, CI, Free Deployment & Public Demo Layer**: Multi-stage Dockerfiles, Docker Compose, GitHub Actions CI, cloud deployment configuration, and public demo showcase

---

## Phase 1 — Per-File Progress

| File | Status | Summary of Changes | What's Still Missing |
|------|--------|--------------------|----------------------|
| `backend/build.gradle` | Done | Added `spring-boot-starter-security`, `spring-boot-starter-actuator`, `org.flywaydb:flyway-core`, `io.jsonwebtoken:jjwt-{api,impl,jackson}:0.12.6`, `org.springdoc:springdoc-openapi-starter-webmvc-ui:2.5.0` | — |
| `backend/src/main/resources/application.properties` | Done | Switched to `ddl-auto=validate`, disabled `spring.sql.init.mode`, configured Flyway (`model` schema), JWT (`JWT_SECRET`, `JWT_EXPIRATION_MS`), CORS (`CORS_ALLOWED_ORIGINS`), default `ARCA_CUIT` for simulated mode, Actuator health | — |
| `backend/src/main/java/com/facturaarca/enums/RolUsuario.java` | Done | Created `RolUsuario` enum (`ADMIN`, `FACTURADOR`) | — |
| `backend/src/main/java/com/facturaarca/entities/Usuario.java` | Done | Made `usuario` unique; added `email` (unique), `rol` (`@Enumerated(STRING)`, non-null), `activo` (`boolean`, default `true`), `@ToString.Exclude` on `clave` | — |
| `backend/src/main/java/com/facturaarca/entities/AuditoriaApp.java` | Done | Added `@EntityListeners(AuditingEntityListener.class)` and `@CreatedDate`, `@LastModifiedDate`, `@CreatedBy`, `@LastModifiedBy` | — |
| `backend/src/main/java/com/facturaarca/config/JpaAuditingConfig.java` | Done | Added `@EnableJpaAuditing` + `AuditorAware<Usuario>` reading `CustomUserDetails` from `SecurityContextHolder` via `getReferenceById` with safe fallback to user ID `1L` | — |
| `backend/src/main/java/com/facturaarca/entities/Cliente.java` | Done | Added optional lazy `@ManyToOne` `condicionIva`; changed `contacto` and `domicilio` `@OneToOne` to `FetchType.LAZY` | — |
| `backend/src/main/java/com/facturaarca/entities/Articulo.java` | Done | Added `unique = true` on `codigo` | — |
| `backend/src/main/java/com/facturaarca/entities/PuntoVenta.java` | Done | Added `unique = true` on `numero` | — |
| `backend/src/main/java/com/facturaarca/entities/ListaPrecioArticulo.java` | Done | Migrated `precioVenta` to `BigDecimal(14, 2)` | — |
| `backend/src/main/java/com/facturaarca/entities/FacturaVenta.java` | Done | Migrated `importeTotal`, `importeCobrado`, `importeSaldo` to `BigDecimal(14, 2)` with `RoundingMode.HALF_UP` | — |
| `backend/src/main/java/com/facturaarca/entities/FacturaVentaDetalle.java` | Done | Migrated `precioUnitario`, `importeNeto`, `importeIva`, `importeSubtotal` to `BigDecimal(14, 2)` with `RoundingMode.HALF_UP` | — |
| `backend/src/main/java/com/facturaarca/dto/FacturaVentaDTO.java` | Done | Migrated monetary fields to `BigDecimal` | — |
| `backend/src/main/java/com/facturaarca/dto/FacturaVentaDetalleDTO.java` | Done | Migrated monetary fields to `BigDecimal` | — |
| `backend/src/main/java/com/facturaarca/dto/FacturaVentaListadoDTO.java` | Done | Migrated `importeTotal` and JPQL constructor to `BigDecimal` | — |
| `backend/src/main/java/com/facturaarca/dto/FacturaVentaReporteDTO.java` | Done | Migrated `importeTotal` to `BigDecimal` | — |
| `backend/src/main/java/com/facturaarca/dto/ArticuloPrecioDTO.java` | Done | Migrated `precioVenta` to `BigDecimal` | — |
| `backend/src/main/java/com/facturaarca/dto/ListaPrecioArticuloDTO.java` | Done | Migrated `precioVenta` to `BigDecimal` | — |
| `backend/src/main/java/com/facturaarca/dto/ClienteDTO.java` | Done | Added `condicionIvaId` and `condicionIvaDenominacion` (default VAT condition) | — |
| `backend/src/main/java/com/facturaarca/repository/UsuarioRepository.java` | Done | Added `findByUsuario`, `existsByUsuario`, `existsByEmail` | — |
| `backend/src/main/java/com/facturaarca/repository/ClienteRepository.java` | Done | Updated JPQL projections to `LEFT JOIN c.condicionIva` into `ClienteDTO` | — |
| `backend/src/main/java/com/facturaarca/repository/FacturaVentaRepository.java` | Done | Added `findMaxNumeroByPuntoVentaNumero(int)` for simulated correlative numbering | — |
| `backend/src/main/java/com/facturaarca/repository/FacturaRepository.java` | Done | Migrated `montoMinimo` filter parameter to `BigDecimal` | — |
| `backend/src/main/java/com/facturaarca/services/FacturaService.java` | Done | Migrated calculations/filters to `BigDecimal`, injected `AuditorAware<Usuario>` and `ArcaGateway` | — |
| `backend/src/main/java/com/facturaarca/services/FacturaPdfService.java` | Done | Migrated PDF totals/QR formatting to `BigDecimal`; added default fallback on `arca.cuit` | — |
| `backend/src/main/java/com/facturaarca/services/ReporteService.java` | Done | Migrated Excel/PDF report generation and `montoMinimo` filter to `BigDecimal` | — |
| `backend/src/main/java/com/facturaarca/controllers/FacturaRestController.java` | Done | Migrated `montoMinimo` query parameter to `BigDecimal` | — |
| `backend/src/main/java/com/facturaarca/controllers/ReporteRestController.java` | Done | Migrated `montoMinimo` query parameter to `BigDecimal` | — |
| `backend/src/main/resources/db/migration/V1__init_schema.sql` | Done | Created `model` schema, all 14 tables, constraints, `NUMERIC(14,2)` monetary columns, and indexes | Runtime verification pending local PostgreSQL startup |
| `backend/src/main/resources/db/migration/V2__seed_data.sql` | Done | Seeded BCrypt users, catalogs, clients with `condicion_iva_id`, 30 multi-month invoices (18 `AUTORIZADA`, 6 `BORRADOR`, 3 `RECHAZADA`, 3 `ANULADA`), 35 detail lines, and `setval` sequence sync | Runtime verification pending local PostgreSQL startup |
| `backend/src/main/java/com/facturaarca/security/CustomUserDetails.java` | Done | `UserDetails` wrapper carrying `id`, `rol` (`ROLE_*`), `activo`, and profile fields | — |
| `backend/src/main/java/com/facturaarca/security/CustomUserDetailsService.java` | Done | Loads `Usuario` by `usuario` from `UsuarioRepository` | — |
| `backend/src/main/java/com/facturaarca/security/JwtService.java` | Done | HS256 JWT generation & validation (`sub`, `uid`, `rol`, configurable `jwt.secret` and `jwt.expiration-ms`) | — |
| `backend/src/main/java/com/facturaarca/security/JwtAuthenticationFilter.java` | Done | Stateless `OncePerRequestFilter` validating `Authorization: Bearer <token>` and `userDetails.isEnabled()` | — |
| `backend/src/main/java/com/facturaarca/security/SecurityConfig.java` | Done | Stateless `SecurityFilterChain`, CORS from `cors.allowed-origins`, public/authenticated/ADMIN routes, 401/403 JSON handlers, `BCryptPasswordEncoder` | — |
| `backend/src/main/java/com/facturaarca/config/WebConfig.java` | Done | Updated CORS allowed origins to `${cors.allowed-origins:http://localhost:5173}` with `Content-Disposition` exposed | — |
| `backend/src/main/java/com/facturaarca/controllers/ManejadorErrores.java` | Done | Added `AccessDeniedException` (403) and `AuthenticationException` (401) JSON handlers | — |
| `backend/src/main/java/com/facturaarca/dto/LoginRequestDTO.java` | Done | Validated login payload (`usuario`, `clave`) | — |
| `backend/src/main/java/com/facturaarca/dto/LoginResponseDTO.java` | Done | Auth response (`token`, `usuario`) | — |
| `backend/src/main/java/com/facturaarca/dto/UsuarioPerfilDTO.java` | Done | User profile DTO (`id`, `usuario`, `nombre`, `apellido`, `email`, `rol`) | — |
| `backend/src/main/java/com/facturaarca/controllers/AuthRestController.java` | Done | `POST /api/auth/login` and `GET /api/auth/me` | — |
| `backend/src/main/java/com/facturaarca/arca/ArcaGateway.java` | Done | Pluggable ARCA authorization interface (`solicitarAutorizacion`, `getModoOperacion`) | — |
| `backend/src/main/java/com/facturaarca/arca/ArcaRealGateway.java` | Done | `@Profile("arca-real")` real WSAA/WSFEv1 gateway (replaces deleted `services/ArcaService.java`) | — |
| `backend/src/main/java/com/facturaarca/arca/ArcaSimuladoGateway.java` | Done | `@Profile("!arca-real")` default simulated gateway with thread-safe correlative numbering per `PuntoVenta` and 14-digit CAE | — |
| `backend/src/main/java/com/facturaarca/dto/ConfigSistemaDTO.java` | Done | DTO for `/api/config/sistema` | — |
| `backend/src/main/java/com/facturaarca/controllers/ConfigRestController.java` | Done | Public `GET /api/config/sistema` endpoint | — |
| `backend/src/main/java/com/facturaarca/config/OpenApiConfig.java` | Done | OpenAPI 3 / Swagger UI config with `bearerAuth` JWT security scheme | — |

---

## Phase 2 — Per-File Progress

| File | Status | Summary of Changes | What's Still Missing |
|------|--------|--------------------|----------------------|
| `backend/src/main/java/com/facturaarca/dto/RespuestaPaginadaDTO.java` | Done | Added `from(Page<T>)` static helper to eliminate pagination boilerplate across services | — |
| `backend/src/main/java/com/facturaarca/dto/DashboardResumenDTO.java` | Done | Created Dashboard summary DTO with KPIs, 6-month series, top 5 clients, and last 5 invoices | — |
| `backend/src/main/java/com/facturaarca/dto/FacturacionMensualDTO.java` | Done | Created monthly revenue DTO (`mes` YYYY-MM, `totalFacturado`, `cantidadFacturas`) | — |
| `backend/src/main/java/com/facturaarca/dto/TopClienteDTO.java` | Done | Created top client revenue DTO (`clienteId`, `denominacion`, `cuitCuil`, `totalFacturado`, `cantidadFacturas`) | — |
| `backend/src/main/java/com/facturaarca/dto/ContactoDTO.java` | Done | Created client contact response DTO (`id`, `email`, `telefono`, `celular`) | — |
| `backend/src/main/java/com/facturaarca/dto/DomicilioDTO.java` | Done | Created client address response DTO (`id`, `nombreCalle`, `numeroCalle`) | — |
| `backend/src/main/java/com/facturaarca/dto/ClienteDetalleDTO.java` | Done | Created full client management/detail DTO (`activo`, `fechaBaja`, `condicionIvaId`, `contacto`, `domicilio`) | — |
| `backend/src/main/java/com/facturaarca/dto/ClienteRequestDTO.java` | Done | Created validated client create/update DTO with nested `ContactoRequestDTO` & `DomicilioRequestDTO` | — |
| `backend/src/main/java/com/facturaarca/dto/ArticuloDetalleDTO.java` | Done | Created full article management/detail DTO including `rubro`, `marca`, `activo`, `fechaBaja`, and `precios` | — |
| `backend/src/main/java/com/facturaarca/dto/ArticuloRequestDTO.java` | Done | Created validated article create/update DTO with `PrecioItemRequestDTO` list (`BigDecimal > 0`) | — |
| `backend/src/main/java/com/facturaarca/dto/RubroDTO.java` | Done | Created Rubro response DTO (`id`, `codigo`, `denominacion`, `activo`) | — |
| `backend/src/main/java/com/facturaarca/dto/RubroRequestDTO.java` | Done | Created validated Rubro create/update request DTO | — |
| `backend/src/main/java/com/facturaarca/dto/MarcaDTO.java` | Done | Created Marca response DTO (`id`, `codigo`, `denominacion`, `activo`) | — |
| `backend/src/main/java/com/facturaarca/dto/MarcaRequestDTO.java` | Done | Created validated Marca create/update request DTO | — |
| `backend/src/main/java/com/facturaarca/dto/ListaPrecioDTO.java` | Done | Added `activo` field and `@Builder` while keeping 3-arg constructor compatibility | — |
| `backend/src/main/java/com/facturaarca/dto/ListaPrecioRequestDTO.java` | Done | Created validated ListaPrecio create/update request DTO | — |
| `backend/src/main/java/com/facturaarca/dto/PuntoVentaDTO.java` | Done | Added `tipoEmision`, `domicilioComercial`, `activo`, `fechaBaja` while keeping 3-arg constructor compatibility | — |
| `backend/src/main/java/com/facturaarca/dto/PuntoVentaRequestDTO.java` | Done | Created validated PuntoVenta create/update request DTO (`numero` 1..99999) | — |
| `backend/src/main/java/com/facturaarca/dto/UsuarioDTO.java` | Done | Created admin user response DTO (`id`, `usuario`, `nombre`, `apellido`, `email`, `rol`, `activo`, never `clave`) | — |
| `backend/src/main/java/com/facturaarca/dto/UsuarioCreateRequestDTO.java` | Done | Created validated user creation request DTO | — |
| `backend/src/main/java/com/facturaarca/dto/UsuarioUpdateRequestDTO.java` | Done | Created validated user update request DTO | — |
| `backend/src/main/java/com/facturaarca/dto/UsuarioResetClaveRequestDTO.java` | Done | Created validated password reset request DTO | — |
| `backend/src/main/java/com/facturaarca/repository/RubroRepository.java` | Done | Created repository for active Rubros ordering and `codigo` uniqueness checks | — |
| `backend/src/main/java/com/facturaarca/repository/MarcaRepository.java` | Done | Created repository for active Marcas ordering and `codigo` uniqueness checks | — |
| `backend/src/main/java/com/facturaarca/repository/ListaPrecioRepository.java` | Done | Added `findByIdAndFechaBajaIsNull` and case-insensitive `codigo` uniqueness checks | — |
| `backend/src/main/java/com/facturaarca/repository/ListaPrecioArticuloRepository.java` | Done | Added `findByArticuloIdOrderByIdAsc` (`@EntityGraph`) and batch query `buscarPreciosActivosPorArticulos` | — |
| `backend/src/main/java/com/facturaarca/repository/ArticuloRepository.java` | Done | Added `countByFechaBajaIsNull`, `codigo` uniqueness checks, `buscarDetallePorId`, and paginated `buscarGestion` | — |
| `backend/src/main/java/com/facturaarca/repository/ClienteRepository.java` | Done | Added `countByFechaBajaIsNull`, `cuitCuil` uniqueness checks, `buscarDetallePorId`, and paginated `buscarGestion` | — |
| `backend/src/main/java/com/facturaarca/repository/PuntoVentaRepository.java` | Done | Added `findAllByOrderByNumeroAsc` and `numero` uniqueness checks | — |
| `backend/src/main/java/com/facturaarca/repository/UsuarioRepository.java` | Done | Added case-insensitive uniqueness checks and JPQL `buscarPaginado` projection (excluding `clave`) | — |
| `backend/src/main/java/com/facturaarca/repository/FacturaVentaRepository.java` | Done | Added dashboard count, monthly aggregation, date-range sum, and top-clients queries | — |
| `backend/src/main/java/com/facturaarca/services/DashboardService.java` | Done | Implemented KPIs, 6-month gap-filled `facturacionMensual`, `topClientes`, and `ultimasFacturas` | — |
| `backend/src/main/java/com/facturaarca/services/ClienteService.java` | Done | Added paginated management, detail, create, update, soft delete, restore, and CUIT normalization/uniqueness (`409`) | — |
| `backend/src/main/java/com/facturaarca/services/ArticuloService.java` | Done | Implemented article CRUD, batch price hydration, price upsert/soft-delete sync, soft delete & restore | — |
| `backend/src/main/java/com/facturaarca/services/CatalogoService.java` | Done | Added Rubro, Marca, and ListaPrecio create/update with uniqueness checks; preserved invoice-form searches | — |
| `backend/src/main/java/com/facturaarca/services/PuntoVentaService.java` | Done | Implemented PuntoVenta list/create/update/soft-delete/restore with unique `numero` (`409`) | — |
| `backend/src/main/java/com/facturaarca/services/UsuarioService.java` | Done | Implemented User CRUD + BCrypt hashing + password reset + self-deactivation/demotion guards (`409`) | — |
| `backend/src/main/java/com/facturaarca/controllers/DashboardRestController.java` | Done | Exposed `GET /api/dashboard/resumen` | — |
| `backend/src/main/java/com/facturaarca/controllers/ClienteRestController.java` | Done | Added `GET /api/clientes`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`, `POST /{id}/restaurar`; kept `/buscar` | — |
| `backend/src/main/java/com/facturaarca/controllers/ArticuloRestController.java` | Done | Added `GET /api/articulos/gestion`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`, `POST /{id}/restaurar`; kept `/buscar` & `/{id}/listas-precio` | — |
| `backend/src/main/java/com/facturaarca/controllers/CatalogoRestController.java` | Done | Added `GET/POST/PUT /api/rubros`, `/api/marcas`, `POST/PUT /api/listas-precio`; removed conflicting `/clientes` and moved `/puntos-venta` to `PuntoVentaRestController` | — |
| `backend/src/main/java/com/facturaarca/controllers/PuntoVentaRestController.java` | Done | Exposed `GET /api/puntos-venta` and `ADMIN`-only `POST`, `PUT /{id}`, `DELETE /{id}`, `POST /{id}/restaurar` | — |
| `backend/src/main/java/com/facturaarca/controllers/UsuarioRestController.java` | Done | Exposed `ADMIN`-only `GET /api/usuarios`, `GET /{id}`, `POST`, `PUT /{id}`, `PUT /{id}/clave` | — |
| `backend/src/test/java/com/facturaarca/enums/EstadoFacturaTest.java` | Done | JUnit 5 unit tests covering all `EstadoFactura` transition flags (5 tests) | — |
| `backend/src/test/java/com/facturaarca/services/FacturaServiceTest.java` | Done | JUnit 5 + Mockito tests covering invoice CRUD rules, `BigDecimal` math, query parsing, single & batch ARCA isolation (8 tests) | — |
| `backend/src/test/java/com/facturaarca/arca/ArcaSimuladoGatewayTest.java` | Done | Tests correlative numbering per PuntoVenta, 14-digit CAE, and 20-thread concurrency safety (3 tests) | — |
| `backend/src/test/java/com/facturaarca/security/JwtServiceTest.java` | Done | Tests JWT generation, short/long secret signing, claims, tampering, and expiration (5 tests) | — |
| `backend/src/test/java/com/facturaarca/services/UsuarioServiceTest.java` | Done | Tests BCrypt hashing, unique user/email (`409`), self-deactivation & self-demotion guards (7 tests) | — |
| `backend/src/test/java/com/facturaarca/services/ClienteServiceTest.java` | Done | Tests CUIT normalization/uniqueness (`409`), default contact/address, soft delete & restore (4 tests) | — |
| `backend/src/test/java/com/facturaarca/services/DashboardServiceTest.java` | Done | Tests KPI aggregation, 6-month gap-filling, top clients, and zero-data fallbacks (2 tests) | — |
| `backend/src/test/java/com/facturaarca/services/ArticuloServiceTest.java` | Done | Tests article creation, duplicate `codigo` (`409`), and price upsert/soft-delete sync (3 tests) | — |
| `backend/src/test/java/com/facturaarca/services/CatalogoServiceTest.java` | Done | Tests Rubro/Marca/ListaPrecio uniqueness (`409`) and article search minimum length (4 tests) | — |
| `backend/src/test/java/com/facturaarca/services/PuntoVentaServiceTest.java` | Done | Tests PuntoVenta creation, unique `numero` (`409`), soft delete & restore (3 tests) | — |
| `backend/src/test/java/com/facturaarca/controllers/SecurityAndValidationWebMvcTest.java` | Done | `@WebMvcTest` verifying public routes, JWT `401`, `ADMIN` vs `FACTURADOR` `403`, Bean Validation `400`, and controller wiring (3 tests) | — |

### Verification Notes (Phase 1 & Phase 2)
- `.\gradlew.bat test bootJar` — **PASSED** (with `JAVA_HOME=C:\Program Files\Java\jdk-21.0.12.1`; Gradle 8.7 requires JDK 21 and fails if `JAVA_HOME` defaults to JDK 26).
- **Automated Test Suite**: 47 tests executed across 11 test classes — **47 passed, 0 failures, 0 errors, 0 skipped**.
- **PostgreSQL runtime verification**: PostgreSQL was not running locally on `localhost:5432` during Phase 1 & Phase 2 verification (`Test-NetConnection` returned `False`). Flyway migrations (`V1__init_schema.sql`, `V2__seed_data.sql`) and Hibernate `ddl-auto=validate` startup should be verified once PostgreSQL / Docker is started (drop/recreate any legacy v1 `model` schema if present so Flyway can cleanly apply `V1` and `V2`).
- `frontend/` was **not modified** in Phase 1 or Phase 2.

---

## Complete REST API Contract (For Phase 3 Frontend Overhaul)

### 1. Development Seed Credentials (`V2__seed_data.sql`)

| Usuario | Contraseña | Rol | Activo | Email |
|---------|------------|-----|--------|-------|
| `admin` | `admin123` | `ADMIN` | `true` | `admin@facturitas.local` |
| `facturador` | `facturador123` | `FACTURADOR` | `true` | `facturador@facturitas.local` |
| `clopez` | `facturador123` | `FACTURADOR` | `true` | `clopez@facturitas.local` |
| `amartinez` | `facturador123` | `FACTURADOR` | `true` | `amartinez@facturitas.local` |
| `lgomez` | `facturador123` | `FACTURADOR` | `false` | `lgomez@facturitas.local` |

### 2. Global Conventions, Auth & Error Contract

- **Auth Header**: `Authorization: Bearer <token>` (HS256 JWT, 24h expiration by default).
- **JWT Claims**: `sub` (`usuario`), `uid` (`Long`), `rol` (`"ADMIN"` | `"FACTURADOR"`), `iat`, `exp`.
- **Spring Security Authorities**: `ROLE_ADMIN`, `ROLE_FACTURADOR`.
- **Monetary fields (`BigDecimal`, scale 2)**: Serialized as JSON numbers (e.g., `1500.00`).
- **Timestamps / Dates**: Serialized by Jackson in ISO-8601 format (e.g., `"2026-12-12T23:30:00.000+00:00"` for `Date` fields; `YYYY-MM-DD` for `LocalDate` query params).
- **Pagination Wrapper (`RespuestaPaginadaDTO<T>`)**:
  ```json
  {
    "contenido": [],
    "paginaActual": 0,
    "tamanioPagina": 20,
    "totalElementos": 30,
    "totalPaginas": 2
  }
  ```
- **Uniform Error Payload (`ManejadorErrores` & `SecurityConfig`)**: All `400`, `401`, `403`, `404`, `405`, `409`, `415`, `500` responses return:
  ```json
  { "mensaje": "Descripción del error en español" }
  ```

### 3. Authorization Matrix

| Route Pattern | HTTP Method(s) | Required Access |
|---------------|----------------|-----------------|
| `/api/auth/login` | `POST` | Public |
| `/api/config/sistema` | `GET` | Public |
| `/swagger-ui/**`, `/swagger-ui.html`, `/v3/api-docs/**`, `/actuator/health` | `GET` | Public |
| `/api/usuarios/**` | `GET`, `POST`, `PUT` | `ADMIN` |
| `/api/puntos-venta/**` | `POST`, `PUT`, `PATCH`, `DELETE` | `ADMIN` |
| `/api/puntos-venta` | `GET` | Authenticated (`ADMIN` or `FACTURADOR`) |
| All other `/api/**` endpoints (Dashboard, Facturas, Reportes, Clientes, Artículos, Rubros, Marcas, Listas de Precio, Condiciones IVA, Tipos Moneda, `/api/auth/me`) | All supported | Authenticated (`ADMIN` or `FACTURADOR`) |

---

### 4. Autenticación (`/api/auth`)

#### `POST /api/auth/login` (Public)
Request:
```json
{
  "usuario": "admin",
  "clave": "admin123"
}
```
Response `200 OK`:
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "usuario": {
    "id": 1,
    "usuario": "admin",
    "nombre": "Administrador",
    "apellido": "Sistema",
    "email": "admin@facturitas.local",
    "rol": "ADMIN"
  }
}
```
Errors: `400` validation error, `401` invalid credentials, `403` disabled user (`activo == false`).

#### `GET /api/auth/me` (Authenticated)
Response `200 OK`:
```json
{
  "id": 1,
  "usuario": "admin",
  "nombre": "Administrador",
  "apellido": "Sistema",
  "email": "admin@facturitas.local",
  "rol": "ADMIN"
}
```

---

### 5. Configuración del Sistema (`/api/config`)

#### `GET /api/config/sistema` (Public)
Response `200 OK`:
```json
{
  "modoArca": "SIMULACION",
  "emisor": {
    "nombreFantasia": "Facturitas",
    "razonSocial": "Martín Alejandro Gómez",
    "cuit": "20-12345678-9",
    "condicionIva": "Responsable Monotributo"
  }
}
```
- `modoArca`: `"SIMULACION"` (default) or `"HOMOLOGACION"` (when `arca-real` Spring profile is active).

---

### 6. Dashboard (`/api/dashboard`)

#### `GET /api/dashboard/resumen` (Authenticated)
Response `200 OK`:
```json
{
  "totalFacturadoMesActual": 266000.00,
  "totalFacturadoTotal": 914500.00,
  "cantidadAutorizadas": 18,
  "cantidadBorradores": 6,
  "cantidadRechazadas": 3,
  "cantidadAnuladas": 3,
  "cantidadClientesActivos": 11,
  "cantidadArticulosActivos": 22,
  "facturacionMensual": [
    { "mes": "2026-07", "totalFacturado": 103500.00, "cantidadFacturas": 3 },
    { "mes": "2026-08", "totalFacturado": 65000.00, "cantidadFacturas": 2 },
    { "mes": "2026-09", "totalFacturado": 65000.00, "cantidadFacturas": 3 },
    { "mes": "2026-10", "totalFacturado": 172000.00, "cantidadFacturas": 4 },
    { "mes": "2026-11", "totalFacturado": 235500.00, "cantidadFacturas": 3 },
    { "mes": "2026-12", "totalFacturado": 266000.00, "cantidadFacturas": 3 }
  ],
  "topClientes": [
    {
      "clienteId": 9,
      "denominacion": "Carolina Díaz",
      "cuitCuil": "27-33333333-9",
      "totalFacturado": 195000.00,
      "cantidadFacturas": 2
    }
  ],
  "ultimasFacturas": [
    {
      "id": 30,
      "numero": null,
      "numeroComprobante": null,
      "fechaEmision": null,
      "clienteDenominacion": "Electrohogar S.A.",
      "condicionIva": "Responsable Inscripto",
      "puntoVentaNumero": 2,
      "puntoVentaDescripcion": "Sucursal Norte",
      "importeTotal": 180000.00,
      "cantidadItems": 1,
      "estado": "BORRADOR"
    }
  ]
}
```
- `facturacionMensual` always returns the last 6 calendar months in ascending chronological order (`YYYY-MM`), filling months with no `AUTORIZADA` invoices as `0.00` / `0`.
- `topClientes` returns up to 5 active clients sorted by authorized billed total descending.
- `ultimasFacturas` returns the 5 most recent invoices (any non-deleted status, `id DESC`).

---

### 7. Facturas (`/api/facturas`) & Reportes (`/api/reportes`)

#### `GET /api/facturas` (Authenticated)
Query params (all optional):
- `fechaDesde` (`YYYY-MM-DD`)
- `fechaHasta` (`YYYY-MM-DD`)
- `estado` (`BORRADOR` | `EN_PROCESO` | `AUTORIZADA` | `RECHAZADA` | `ANULADA`)
- `montoMinimo` (`BigDecimal >= 0`)
- `clienteId` (`Long`)
- `busqueda` (`String`: `#15`, `Borrador #15`, `00001-00000042`, `1-`, or `42`)
- `informadaArca` (`Boolean`)
- `pagina` (`int`, default `0`, min `0`)
- `tamanio` (`int`, default `20`, min `1`, max `100`)

Response `200 OK`: `RespuestaPaginadaDTO<FacturaVentaListadoDTO>` (items matching `ultimasFacturas` shape above).

#### `GET /api/facturas/{id}` (Authenticated)
Response `200 OK` (`FacturaVentaDTO`):
```json
{
  "id": 1,
  "numero": 1,
  "numeroComprobante": "00001-00000001",
  "fechaEmision": "2026-07-10T12:00:00.000+00:00",
  "clienteId": 1,
  "clienteDenominacion": "Empresa Demo S.A.",
  "clienteCuitCuil": "30-12345678-1",
  "condicionIvaId": 1,
  "condicionIva": "Responsable Inscripto",
  "puntoVentaId": 1,
  "puntoVentaNumero": 1,
  "puntoVentaDescripcion": "Casa Central",
  "tipoMonedaId": 1,
  "tipoMoneda": "Peso Argentino",
  "tipoMonedaSimbolo": "$",
  "importeNeto": 2892.56,
  "importeIva": 607.44,
  "importeTotal": 3500.00,
  "importeCobrado": 3500.00,
  "importeSaldo": 0.00,
  "estado": "AUTORIZADA",
  "cae": "74250100000001",
  "caeFechaVencimiento": "2026-07-20",
  "resultadoAfip": "A",
  "motivoRechazo": null,
  "observaciones": null,
  "fechaAlta": "2026-07-10T12:00:00.000+00:00",
  "fechaModificacion": "2026-07-10T12:00:00.000+00:00",
  "fechaAnulacion": null,
  "detalles": [
    {
      "id": 1,
      "articuloId": 1,
      "codigoArticulo": "ART001",
      "denominacionArticulo": "Mouse Inalámbrico",
      "listaPrecioArticuloId": 1,
      "listaPrecio": "Lista General",
      "descripcion": "Mouse Inalámbrico",
      "cantidad": 1.0,
      "precioUnitario": 1500.00,
      "porcentajeBonificacion": 0.0,
      "importeNeto": 1239.67,
      "importeIva": 260.33,
      "importeSubtotal": 1500.00
    }
  ]
}
```

#### `GET /api/facturas/{id}/pdf` (Authenticated)
Response `200 OK`: `application/pdf` binary with `Content-Disposition: attachment; filename="factura_00001-00000001.pdf"`.

#### `POST /api/facturas` (Authenticated)
Request (`FacturaVentaRequestDTO`):
```json
{
  "clienteId": 1,
  "condicionIvaId": 1,
  "puntoVentaId": 1,
  "tipoMonedaId": 1,
  "observaciones": "Entrega en sucursal",
  "detalles": [
    {
      "articuloId": 1,
      "listaPrecioArticuloId": 1,
      "descripcion": "Mouse Inalámbrico",
      "cantidad": 2.0,
      "porcentajeBonificacion": 10.0
    }
  ]
}
```
- `clienteId` may be `null` only when `condicionIvaId` corresponds to `"Consumidor Final"`.
- Response `201 Created`: `FacturaVentaDTO` in `BORRADOR` state.

#### `PUT /api/facturas/{id}` (Authenticated)
- Request: `FacturaVentaRequestDTO` (same as `POST`). Only editable when `BORRADOR` or `RECHAZADA` (`409` otherwise).
- Response `200 OK`: `FacturaVentaDTO`.

#### `DELETE /api/facturas/{id}` (Authenticated)
- Hard deletes only when `BORRADOR` (`409` otherwise).
- Response `204 No Content`.

#### `POST /api/facturas/{id}/anular` (Authenticated)
- Allowed when `BORRADOR`, `RECHAZADA`, or `AUTORIZADA` (`409` otherwise).
- Response `200 OK`: `FacturaVentaDTO` in `ANULADA` state.

#### `POST /api/facturas/{id}/informar-arca` (Authenticated)
- Allowed when `BORRADOR` or `RECHAZADA` (`409` otherwise).
- Response `200 OK` (`ResultadoAutorizacionDTO`):
```json
{
  "id": 25,
  "numero": 8,
  "estado": "AUTORIZADA",
  "cae": "74123456789012",
  "caeFechaVencimiento": "2026-12-22T03:00:00.000+00:00",
  "fechaEmision": "2026-12-12T23:30:00.000+00:00",
  "motivoRechazo": null,
  "mensaje": "Autorizada en modo simulación. CAE: 74123456789012"
}
```

#### `POST /api/facturas/informar-arca-lote` (Authenticated)
- Request body: `[25, 26, 28]` (`@NotEmpty List<@NotNull Long>`).
- Response `200 OK`: `List<ResultadoAutorizacionDTO>` (one entry per ID; individual errors/conflicts do not abort other valid IDs).

#### `GET /api/reportes/facturas/pdf` & `GET /api/reportes/facturas/excel` (Authenticated)
- Query params: `fechaDesde`, `fechaHasta`, `estado`, `montoMinimo`, `clienteId`, `busqueda`, `informadaArca`.
- Response `200 OK`: binary `application/pdf` or `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet` with `Content-Disposition`.

---

### 8. Clientes (`/api/clientes`)

> **Important Note for Phase 3**: `GET /api/clientes` now returns the paginated management response (`RespuestaPaginadaDTO<ClienteDetalleDTO>`), replacing the Phase 1 flat list. Keep using `GET /api/clientes/buscar` for the invoice-form client selector modal.

#### `GET /api/clientes/buscar` (Authenticated)
Query params: `cuit` (default `""`), `razonSocial` (default `""`), Spring `Pageable` (`page` default `0`, `size` default `10`, `sort` default `denominacion`; allowed sort fields: `id`, `denominacion`, `cuitCuil`).
Response `200 OK`: `RespuestaPaginadaDTO<ClienteDTO>`:
```json
{
  "contenido": [
    {
      "id": 1,
      "cuitCuil": "30-12345678-1",
      "denominacion": "Empresa Demo S.A.",
      "condicionIvaId": 1,
      "condicionIvaDenominacion": "Responsable Inscripto"
    }
  ],
  "paginaActual": 0,
  "tamanioPagina": 10,
  "totalElementos": 11,
  "totalPaginas": 2
}
```

#### `GET /api/clientes` (Authenticated)
Query params:
- `busqueda` (`String`, default `""`, matches `denominacion` or `cuitCuil` with or without dashes)
- `incluirInactivos` (`boolean`, default `false`)
- `pagina` (`int`, default `0`, min `0`)
- `tamanio` (`int`, default `20`, min `1`, max `100`)

Response `200 OK`: `RespuestaPaginadaDTO<ClienteDetalleDTO>`.

#### `GET /api/clientes/{id}` (Authenticated)
Response `200 OK` (`ClienteDetalleDTO`):
```json
{
  "id": 1,
  "cuitCuil": "30-12345678-1",
  "denominacion": "Empresa Demo S.A.",
  "condicionIvaId": 1,
  "condicionIvaDenominacion": "Responsable Inscripto",
  "activo": true,
  "fechaBaja": null,
  "contacto": {
    "id": 1,
    "email": "empresademos.a@mail.com",
    "telefono": "4261000",
    "celular": "2615123456"
  },
  "domicilio": {
    "id": 1,
    "nombreCalle": "Av. San Martín",
    "numeroCalle": "456"
  }
}
```

#### `POST /api/clientes` (Authenticated)
Request (`ClienteRequestDTO`):
```json
{
  "cuitCuil": "30-12345678-1",
  "denominacion": "Empresa Demo S.A.",
  "condicionIvaId": 1,
  "contacto": {
    "email": "contacto@empresa.com",
    "telefono": "4261000",
    "celular": "2615123456"
  },
  "domicilio": {
    "nombreCalle": "Av. San Martín",
    "numeroCalle": "456"
  }
}
```
- `cuitCuil`: required, accepts `XX-XXXXXXXX-X` or 7–11 digits (11 raw digits are normalized to `XX-XXXXXXXX-X`).
- `condicionIvaId`, `contacto`, `domicilio`: optional.
- Errors: `400` validation/invalid `condicionIvaId`, `409` duplicate `cuitCuil`.
- Response `201 Created`: `ClienteDetalleDTO`.

#### `PUT /api/clientes/{id}` (Authenticated)
- Request: `ClienteRequestDTO`.
- Errors: `404` not found, `409` soft-deleted client or duplicate `cuitCuil`.
- Response `200 OK`: `ClienteDetalleDTO`.

#### `DELETE /api/clientes/{id}` (Authenticated)
- Soft delete (`fechaBaja = now`, `usuarioBaja = currentUser`).
- Response `204 No Content`.

#### `POST /api/clientes/{id}/restaurar` (Authenticated)
- Clears `fechaBaja` and `usuarioBaja`.
- Response `200 OK`: `ClienteDetalleDTO`.

---

### 9. Artículos (`/api/articulos`)

#### `GET /api/articulos` (Authenticated — invoice form autocomplete)
- Query params: `search` (required >= 3 chars, else `400`), `listaPrecioId` (required `Long`).
- Response `200 OK`: `List<ArticuloPrecioDTO>` (up to 15 items):
```json
[
  {
    "id": 1,
    "codigo": "ART001",
    "denominacion": "Mouse Inalámbrico",
    "marca": "Genérica",
    "precioVenta": 1500.00,
    "listaPrecioArticuloId": 1,
    "listaPrecioId": 1,
    "listaPrecioDenominacion": "Lista General"
  }
]
```

#### `GET /api/articulos/buscar` (Authenticated — invoice form modal)
- Query params: `listaPrecioId` (required), `codigo` (default `""`), `termino` (default `""`), `page` (default `0`), `size` (default `5`, max `100`).
- Response `200 OK`: `RespuestaPaginadaDTO<ArticuloPrecioDTO>`.

#### `GET /api/articulos/{id}/listas-precio` (Authenticated)
- Response `200 OK`: `List<ListaPrecioArticuloDTO>`:
```json
[
  {
    "id": 1,
    "listaPrecioId": 1,
    "listaPrecio": "Lista General",
    "precioVenta": 1500.00
  }
]
```

#### `GET /api/articulos/gestion` (Authenticated)
Query params:
- `busqueda` (`String`, default `""`, matches `codigo` or `denominacion`)
- `rubroId` (`Long`, optional)
- `marcaId` (`Long`, optional)
- `incluirInactivos` (`boolean`, default `false`)
- `pagina` (`int`, default `0`, min `0`)
- `tamanio` (`int`, default `20`, min `1`, max `100`)

Response `200 OK`: `RespuestaPaginadaDTO<ArticuloDetalleDTO>`.

#### `GET /api/articulos/{id}` (Authenticated)
Response `200 OK` (`ArticuloDetalleDTO`):
```json
{
  "id": 1,
  "codigo": "ART001",
  "denominacion": "Mouse Inalámbrico",
  "rubroId": 1,
  "rubroDenominacion": "Electrónica",
  "marcaId": 1,
  "marcaDenominacion": "Genérica",
  "activo": true,
  "fechaBaja": null,
  "precios": [
    {
      "id": 1,
      "listaPrecioId": 1,
      "listaPrecio": "Lista General",
      "precioVenta": 1500.00
    }
  ]
}
```

#### `POST /api/articulos` (Authenticated)
Request (`ArticuloRequestDTO`):
```json
{
  "codigo": "ART023",
  "denominacion": "Webcam HD 1080p",
  "rubroId": 7,
  "marcaId": 5,
  "precios": [
    { "listaPrecioId": 1, "precioVenta": 45000.00 },
    { "listaPrecioId": 2, "precioVenta": 38500.00 }
  ]
}
```
- `rubroId` and `marcaId` are optional (`null` allowed).
- `precios`: non-null array, unique `listaPrecioId` per item, each `precioVenta > 0`.
- Errors: `400` validation / invalid catalog ID / duplicate `listaPrecioId`, `409` duplicate `codigo`.
- Response `201 Created`: `ArticuloDetalleDTO`.

#### `PUT /api/articulos/{id}` (Authenticated)
- Request: `ArticuloRequestDTO`. Upserts active/restored `ListaPrecioArticulo` entries for submitted `listaPrecioId`s and soft-deletes omitted entries safely (preserving invoice line-item FK references).
- Errors: `404` not found, `409` soft-deleted article or duplicate `codigo`.
- Response `200 OK`: `ArticuloDetalleDTO`.

#### `DELETE /api/articulos/{id}` (Authenticated)
- Soft delete (`fechaBaja = now`, `usuarioBaja = currentUser`).
- Response `204 No Content`.

#### `POST /api/articulos/{id}/restaurar` (Authenticated)
- Clears `fechaBaja` and `usuarioBaja`.
- Response `200 OK`: `ArticuloDetalleDTO`.

---

### 10. Catálogos Auxiliares (`/api/rubros`, `/api/marcas`, `/api/listas-precio`, `/api/condiciones-iva`, `/api/tipos-moneda`)

#### `GET /api/rubros` (Authenticated)
Response `200 OK`:
```json
[
  { "id": 1, "codigo": 1, "denominacion": "Electrónica", "activo": true }
]
```
#### `POST /api/rubros` & `PUT /api/rubros/{id}` (Authenticated)
Request (`RubroRequestDTO`):
```json
{ "codigo": 8, "denominacion": "Accesorios" }
```
Response: `201 Created` / `200 OK` (`RubroDTO`). Errors: `400` validation, `404` not found, `409` duplicate `codigo` or soft-deleted.

#### `GET /api/marcas` (Authenticated)
Response `200 OK`:
```json
[
  { "id": 1, "codigo": 1, "denominacion": "Genérica", "activo": true }
]
```
#### `POST /api/marcas` & `PUT /api/marcas/{id}` (Authenticated)
Request (`MarcaRequestDTO`):
```json
{ "codigo": 12, "denominacion": "Dell" }
```
Response: `201 Created` / `200 OK` (`MarcaDTO`). Errors: `400` validation, `404` not found, `409` duplicate `codigo` or soft-deleted.

#### `GET /api/listas-precio` (Authenticated)
Response `200 OK`:
```json
[
  { "id": 1, "codigo": "LP001", "denominacion": "Lista General", "activo": true }
]
```
#### `POST /api/listas-precio` & `PUT /api/listas-precio/{id}` (Authenticated)
Request (`ListaPrecioRequestDTO`):
```json
{ "codigo": "LP004", "denominacion": "Lista Distribuidores" }
```
Response: `201 Created` / `200 OK` (`ListaPrecioDTO`). Errors: `400` validation, `404` not found, `409` duplicate `codigo` or soft-deleted.

#### `GET /api/condiciones-iva` (Authenticated)
Response `200 OK`:
```json
[
  { "id": 1, "codigoAfip": 1, "denominacion": "Responsable Inscripto" }
]
```

#### `GET /api/tipos-moneda` (Authenticated)
Response `200 OK`:
```json
[
  { "id": 1, "codigoAfip": 1, "denominacion": "Peso Argentino", "simbolo": "$" }
]
```

---

### 11. Puntos de Venta (`/api/puntos-venta`)

#### `GET /api/puntos-venta` (Authenticated)
Query param: `incluirInactivos` (`boolean`, default `false`).
Response `200 OK`:
```json
[
  {
    "id": 1,
    "numero": 1,
    "descripcion": "Casa Central",
    "tipoEmision": "Electronica",
    "domicilioComercial": "Av. Siempre Viva 123",
    "activo": true,
    "fechaBaja": null
  }
]
```

#### `POST /api/puntos-venta` (`ADMIN` only)
Request (`PuntoVentaRequestDTO`):
```json
{
  "numero": 9,
  "descripcion": "Sucursal Centro",
  "tipoEmision": "Electronica",
  "domicilioComercial": "San Martín 999"
}
```
- `numero`: required `1..99999`, unique (`409` on duplicate). `tipoEmision` defaults to `"Electronica"` if omitted/blank.
- Response `201 Created`: `PuntoVentaDTO`.

#### `PUT /api/puntos-venta/{id}` (`ADMIN` only)
- Request: `PuntoVentaRequestDTO`.
- Errors: `403` non-admin, `404` not found, `409` soft-deleted or duplicate `numero`.
- Response `200 OK`: `PuntoVentaDTO`.

#### `DELETE /api/puntos-venta/{id}` (`ADMIN` only)
- Soft delete (`fechaBaja = now`, `usuarioBaja = currentUser`).
- Response `204 No Content`.

#### `POST /api/puntos-venta/{id}/restaurar` (`ADMIN` only)
- Clears `fechaBaja` and `usuarioBaja`.
- Response `200 OK`: `PuntoVentaDTO`.

---

### 12. Usuarios (`/api/usuarios` — `ADMIN` only)

#### `GET /api/usuarios` (`ADMIN` only)
Query params:
- `busqueda` (`String`, default `""`, matches `usuario`, `nombre`, `apellido`, `email`)
- `rol` (`ADMIN` | `FACTURADOR`, optional)
- `activo` (`Boolean`, optional)
- `pagina` (`int`, default `0`, min `0`)
- `tamanio` (`int`, default `20`, min `1`, max `100`)

Response `200 OK`: `RespuestaPaginadaDTO<UsuarioDTO>` (never includes `clave`):
```json
{
  "contenido": [
    {
      "id": 1,
      "usuario": "admin",
      "nombre": "Administrador",
      "apellido": "Sistema",
      "email": "admin@facturitas.local",
      "rol": "ADMIN",
      "activo": true
    }
  ],
  "paginaActual": 0,
  "tamanioPagina": 20,
  "totalElementos": 5,
  "totalPaginas": 1
}
```

#### `GET /api/usuarios/{id}` (`ADMIN` only)
Response `200 OK`: `UsuarioDTO`.

#### `POST /api/usuarios` (`ADMIN` only)
Request (`UsuarioCreateRequestDTO`):
```json
{
  "usuario": "jperez",
  "clave": "password123",
  "nombre": "Juan",
  "apellido": "Pérez",
  "email": "jperez@facturitas.local",
  "rol": "FACTURADOR",
  "activo": true
}
```
- `usuario`: 3–50 chars (`^[a-zA-Z0-9._-]+$`), unique (`409`).
- `clave`: 6–100 chars (stored BCrypt-hashed).
- `email`: optional valid email, normalized lowercase, unique when provided (`409`).
- `activo`: optional, defaults to `true`.
- Response `201 Created`: `UsuarioDTO`.

#### `PUT /api/usuarios/{id}` (`ADMIN` only)
Request (`UsuarioUpdateRequestDTO`):
```json
{
  "nombre": "Juan Carlos",
  "apellido": "Pérez",
  "email": "jperez@facturitas.local",
  "rol": "FACTURADOR",
  "activo": true
}
```
- Prevents currently authenticated admin from deactivating (`activo=false`) or demoting (`rol != ADMIN`) themselves (`409 Conflict`).
- Validates `email` uniqueness (`409`).
- Response `200 OK`: `UsuarioDTO`.

#### `PUT /api/usuarios/{id}/clave` (`ADMIN` only)
Request (`UsuarioResetClaveRequestDTO`):
```json
{
  "clave": "nuevaPassword123"
}
```
- `clave`: 6–100 chars (stored BCrypt-hashed).
- Response `204 No Content`.


---

## Backend V3 Expansion & Phase 3 Frontend Summary

### Backend V3 Additions (`V3__v2_full_billing_and_stock.sql`)
- **Fiscal A/B/C & Notas de Crédito/Débito**: `TipoComprobante` (`FACTURA_A/B/C`, `NOTA_CREDITO_A/B/C`, `NOTA_DEBITO_A/B/C`), `ConceptoFactura` (`PRODUCTOS`, `SERVICIOS`, `PRODUCTOS_Y_SERVICIOS`) with service dates, per-line `alicuotaIva`, zero fake IVA on Factura C, `POST /api/facturas/{id}/nota-credito`, `POST /api/facturas/{id}/duplicar`, and upgraded `GET /api/facturas` flexible search & filters.
- **Stock & Inventory**: `tipo` (`PRODUCTO`/`SERVICIO`), `controlaStock`, `stockActual`, `stockMinimo`, `unidadMedida`, `costo`, `alicuotaIva`, append-only `movimientos_stock`, automatic deduction on ARCA authorization, automatic restock on Nota de Crédito, and `GET/POST /api/stock/movimientos`.
- **Cobros & Cuenta Corriente**: `condicionVenta` (`CONTADO`/`CUENTA_CORRIENTE`), `estadoCobro`, `cobros` table with partial/full payments (`MedioPago`), auto-cobro on Contado, `GET/POST/DELETE /api/cobros`, and `GET /api/cobros/cuenta-corriente/{clienteId}`.
- **Presupuestos**: `presupuestos` + `presupuesto_detalles`, PDF export (`GET /api/presupuestos/{id}/pdf`), and 1-click conversion (`POST /api/presupuestos/{id}/convertir-factura`).
- **Emitter Config & Bulk Tools**: `configuracion_emisor` (`GET/PUT /api/config/emisor`), PII-free `GET /api/config/sistema`, Monotributo 12-month rolling metrics on `/api/dashboard/resumen`, per-user default PdV/Lista (`Usuario`), per-client default price list (`Cliente`), and `POST /api/listas-precio/actualizacion-masiva` (dry-run preview + rounding).
- **Backend Verification**: `.\gradlew.bat test bootJar` — **56 passed, 0 failures** (`JDK 21`).

### Phase 3 Frontend Overhaul (`frontend/`)
- Migrated from vanilla HTML/TS to **React 19 + TypeScript + Vite 6 + Tailwind CSS v4 + Motion 12 + Lucide**.
- Implemented **Estudio Verde** design system (documented in [`DESIGN.md`](../DESIGN.md)), self-hosted `IBM Plex Mono` for machine codes + `Switzer` `tabular-nums` for UI and financial figures, and integrated the new pure-vector dome-up 3-segment geometric *medialuna* brand (`docs/brand/`).
- Built standardized primitives: `<BrandLogo />` (pure-vector flat `<path>`, zero `<mask>`, optically thinned ~3% for dark `#132520` surfaces), portalized `<Select />` (auto-flip upward, multi-line sublabels), `<EntityExplorerModal />` (6 rows/page + inline quick-create), `<CuitValidationHint />` (real Módulo 11 validator), `<Modal />`, `<ConfirmModal />`, `<SlideOver />`, `<FiscalStamp />`, `<StatusPill />`, `<CopyButton />`, `<CommandPalette />` (OS-aware `Ctrl K` / `⌘K`), `<AppShell />`, `<LibroIvaModal />`, and `<AbonosSection />`.
- Built all 12 dedicated pages with route-level `React.lazy` code-splitting (`index` bundle ~300 kB / `94 kB` gzip, zero chunk warnings): `LoginPage`, `DashboardPage`, `ComprobantesPage`, `NuevoComprobantePage`, `PresupuestosPage`, `CobrosPage` (*Cobranzas*), `ClientesPage`, `ArticulosPage`, `CatalogosPage`, `AuditoriaPage`, `PuntosVentaPage`, `UsuariosPage`, and `ConfiguracionPage`.
- **Frontend Verification**: `npm run build` (`tsc -b && vite build`) — **0 errors**; `impeccable detect src --json` — **`[]` (0 findings)**.

---

## Backend V4–V6 Expansion & Updated API Contract (2026-12-27)

### Database Migrations Summary (`backend/src/main/resources/db/migration/`)
| Migration | Scope |
| :--- | :--- |
| `V1__init_schema.sql` | Initial `model` schema (14 tables, `NUMERIC(14,2)`, constraints & indexes) |
| `V2__seed_data.sql` | Demo seed users (`admin`, `facturador`, etc.), catalogs, clients, articles, 30 multi-month invoices |
| `V3__v2_full_billing_and_stock.sql` | `configuracion_emisor`, per-user/client defaults, stock + `movimientos_stock`, A/B/C/NC/ND + `concepto`, `cobros`, `presupuestos` |
| `V4__roles_encargado_contador.sql` | Adds `ENCARGADO` and `CONTADOR` roles + seeds `encargado` and `contador` demo accounts |
| `V5__auditoria_eventos.sql` | Append-only `model.auditoria_eventos` with composite B-Tree indexes + backfill from existing invoices/payments |
| `V6__abonos_y_datos_pago.sql` | `alias_cbu` & `titular_cuenta` on `configuracion_emisor`; `abonos_mensuales` + `abono_detalle` + 1 active seed subscription |

### Updated 4-Role RBAC Matrix (`SecurityConfig.java`)
| Endpoint Pattern | Methods | Allowed Roles |
| :--- | :--- | :--- |
| `/api/auth/login`, `/api/config/sistema`, `/actuator/health`, `/swagger-ui/**` | `GET` / `POST` | Public |
| `/api/auth/me`, `/api/auth/cambiar-clave` | `GET` / `PUT` | Any authenticated user |
| `/api/usuarios/**`, `PUT /api/config/emisor`, write `/api/puntos-venta/**` | `GET`/`POST`/`PUT`/`PATCH`/`DELETE` | `ADMIN` only |
| `/api/auditoria`, `/api/auditoria/export/csv` | `GET` | `ADMIN`, `CONTADOR` |
| `/api/auditoria/entidad/**` | `GET` | Any authenticated user |
| Write `/api/articulos/**`, `/api/listas-precio/**`, `/api/rubros/**`, `/api/marcas/**`, `/api/stock/**`, `POST /api/facturas/*/nota-credito`, `POST /api/facturas/*/anular` | Write | `ADMIN`, `ENCARGADO` |
| Write `/api/facturas/**`, `/api/presupuestos/**`, `/api/cobros/**`, `/api/abonos/**`, `/api/clientes/**` | Write | `ADMIN`, `ENCARGADO`, `FACTURADOR` |
| All other `GET /api/**` | `GET` | Any authenticated user (`CONTADOR` is strictly read-only) |

### Updated Seed Credentials (`V2` + `V4`)
- `admin` / `admin123` (`ADMIN`)
- `encargado` / `facturador123` (`ENCARGADO`)
- `facturador` / `facturador123` (`FACTURADOR`)
- `contador` / `facturador123` (`CONTADOR`)

### New REST Endpoints (V4–V6)
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `PUT` | `/api/auth/cambiar-clave` | Authenticated user changes own password (`claveActual`, `claveNueva`), logs `ACCESO/CAMBIAR_CLAVE`. |
| `GET` | `/api/auditoria` | Paginated audit log using JPA `Specification` (`modulo`, `accion`, `severidad`, `usuarioId`, `entidadTipo`, `entidadId`, `fechaDesde`, `fechaHasta`, `busqueda`). |
| `GET` | `/api/auditoria/entidad/{entidadTipo}/{entidadId}` | Top 50 chronological audit events for a specific entity (e.g. `FACTURA_VENTA/{id}` in slide-over drawer). |
| `GET` | `/api/auditoria/export/csv` | Exports filtered audit events to UTF-8 BOM CSV (`auditoria-facturitas.csv`). |
| `GET` | `/api/cobros/{id}/pdf` | Downloads non-fiscal **Recibo X** A4 PDF (`REC-00000001`) with Facturitas footer brand mark. |
| `GET` | `/api/reportes/libro-iva-ventas?anio=&mes=` | Live monthly Subdiario IVA Ventas JSON (netos & débito fiscal by `21%`/`10.5%`/`27%`/`Exento`, NC subtracted). |
| `GET` | `/api/reportes/libro-iva-ventas/excel?anio=&mes=` | Multi-sheet `.xlsx` (`Libro IVA Ventas` + `Resumen por Alícuota`). |
| `GET` | `/api/reportes/libro-iva-ventas/txt?anio=&mes=` | ARCA RG 4597 fixed-width TXT (`LIBRO_IVA_DIGITAL_VENTAS_CBTE_YYYYMM.txt`). |
| `GET` | `/api/abonos` | Lists all recurring subscriptions with `pendientePeriodoActual` and `importeEstimado`. |
| `POST` | `/api/abonos` | Creates a recurring subscription (`MENSUAL`, `BIMESTRAL`, `TRIMESTRAL`). |
| `POST` | `/api/abonos/desde-factura/{facturaId}` | Creates a monthly subscription directly from an existing invoice. |
| `PUT` | `/api/abonos/{id}` | Updates an existing subscription. |
| `PATCH` | `/api/abonos/{id}/activo` | Pauses/resumes a subscription (`{ "activo": boolean }`). |
| `DELETE` | `/api/abonos/{id}` | Soft-deletes a subscription. |
| `POST` | `/api/abonos/generar-pendientes` | Generates draft invoices for all active pending subscriptions for the current month and logs an audit event. |

### Updated DTO Additions
- `ConfiguracionEmisorDTO` / `ConfiguracionEmisorRequestDTO`: added optional `aliasCbu` and `titularCuenta` (printed on invoice PDFs and injected into WhatsApp reminders).
- `FacturaVentaDTO`: added `usuarioCargaNombre` and `usuarioModificacionNombre`.
- `CobroDTO`: added `clienteTelefono` and `facturaSaldoActual`.
- `CuentaCorrienteClienteDTO`: added `clienteTelefono`.

### Runtime & Test Verification (2026-12-27)
- **PostgreSQL 18 (local Windows service `postgresql-x64-18`):** DB `factura_arca`, schema `model`, `postgres`/`postgres`, Flyway applied cleanly through `V6`.
- **Backend:** `$env:JAVA_HOME="C:\Program Files\Java\jdk-21.0.12.1"; .\gradlew.bat test bootJar` — **BUILD SUCCESSFUL** (all tests passing). Live smoke tests verified `200 OK` on `/actuator/health`, `/api/auditoria`, `/api/auditoria/export/csv`, `/api/reportes/libro-iva-ventas` (JSON/Excel/TXT), `/api/abonos`, `/api/cobros/{id}/pdf`, `/api/facturas/1/pdf`, and `400` validation on `/api/auth/cambiar-clave`.
- **Frontend:** `npm run build` (`tsc -b && vite build`) — **0 errors**, `index` chunk `299.75 kB` (`94.26 kB` gzip), `impeccable detect src --json` = `[]`.
- **Next Phase:** **Phase 4 — Docker, CI (GitHub Actions), Free Deployment & Public Demo Layer** (plus optional Login left-panel commercial copy polish if requested by the user).

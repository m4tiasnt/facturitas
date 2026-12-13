# Facturitas v2.0 — Evolution Tracker

Branch: `v2`

## Phase Checklist

- [x] **Phase 1 — Backend Foundation**: Entities, JPA Auditing, `BigDecimal` precision, Flyway migrations, Spring Security + JWT, pluggable `ArcaGateway`, OpenAPI/Swagger UI
- [ ] **Phase 2 — Backend Feature Expansion**: Dashboard KPIs, CRUD endpoints (Clientes, Artículos, Listas de Precio, Puntos de Venta, Usuarios)
- [ ] **Phase 3 — Frontend Foundation & Auth**: Login flow, JWT interceptor, route guards, role-aware navigation, system mode banner
- [ ] **Phase 4 — Frontend Feature Expansion**: Dashboard, CRUD screens, client default IVA auto-fill, polish & QA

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

### Verification Notes (Phase 1)
- `.\gradlew.bat compileJava` — **PASSED** (with `JAVA_HOME=C:\Program Files\Java\jdk-21.0.12.1`; note that Gradle 8.7 requires JDK 21 and fails if `JAVA_HOME` defaults to JDK 26).
- `.\gradlew.bat bootJar` — **PASSED**.
- **PostgreSQL runtime verification**: PostgreSQL was not running locally on `localhost:5432` during Phase 1 verification (`Test-NetConnection` returned `False`). Flyway migrations (`V1__init_schema.sql`, `V2__seed_data.sql`) and Hibernate `ddl-auto=validate` startup should be verified once PostgreSQL is started (note: if an existing v1 `model` schema exists, drop/recreate the `model` schema or DB so Flyway can cleanly apply `V1` and `V2`).
- `frontend/` was **not modified** in Phase 1.

---

## Backend API & Auth Contract (For Phase 2 & Phase 3)

### 1. Development Seed Credentials (`V2__seed_data.sql`)

| Usuario | Contraseña | Rol | Activo | Email |
|---------|------------|-----|--------|-------|
| `admin` | `admin123` | `ADMIN` | `true` | `admin@facturitas.local` |
| `facturador` | `facturador123` | `FACTURADOR` | `true` | `facturador@facturitas.local` |
| `clopez` | `facturador123` | `FACTURADOR` | `true` | `clopez@facturitas.local` |
| `amartinez` | `facturador123` | `FACTURADOR` | `true` | `amartinez@facturitas.local` |
| `lgomez` | `facturador123` | `FACTURADOR` | `false` | `lgomez@facturitas.local` |

### 2. Authentication & JWT Format

- **Header**: `Authorization: Bearer <token>`
- **Algorithm**: HMAC-SHA256 (`HS256`)
- **Expiration**: 24 hours by default (`jwt.expiration-ms=86400000`)
- **JWT Claims**:
  - `sub`: `usuario` (username string)
  - `uid`: `Long` (user ID)
  - `rol`: `"ADMIN"` | `"FACTURADOR"`
  - `iat`, `exp`
- **Spring Security Authorities**: `ROLE_ADMIN`, `ROLE_FACTURADOR`
- **Error Responses**: All errors (400, 401, 403, 404, 409, 500) return uniform JSON:
  ```json
  { "mensaje": "Descripción del error en español" }
  ```

### 3. Auth Endpoints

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
Errors: `401` invalid credentials, `403` account disabled (`activo == false`).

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

### 4. System Config Endpoint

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
- `modoArca` is `"SIMULACION"` by default, or `"HOMOLOGACION"` when Spring profile `arca-real` is active (`--spring.profiles.active=arca-real`).

### 5. Route Authorization Rules (`SecurityConfig`)

| Route Pattern | Method(s) | Access |
|---------------|-----------|--------|
| `/api/auth/login` | `POST` | Public |
| `/api/config/sistema` | `GET` | Public |
| `/swagger-ui/**`, `/swagger-ui.html`, `/v3/api-docs/**` | `GET` | Public |
| `/actuator/health` | `GET` | Public |
| `/api/usuarios/**` | All | `ROLE_ADMIN` |
| `/api/puntos-venta/**` | `POST`, `PUT`, `PATCH`, `DELETE` | `ROLE_ADMIN` |
| `/api/**` (all other endpoints, incl. `GET /api/puntos-venta`) | All | Authenticated (`ADMIN` or `FACTURADOR`) |

### 6. DTO Field Changes (v1 -> v2)

- **Monetary fields (`BigDecimal`, scale 2)** — serialized as JSON numbers by Jackson (same numeric JSON representation, no floating-point drift):
  - `FacturaVentaDTO`: `importeNeto`, `importeIva`, `importeTotal`, `importeCobrado`, `importeSaldo`
  - `FacturaVentaDetalleDTO`: `precioUnitario`, `importeNeto`, `importeIva`, `importeSubtotal`
  - `FacturaVentaListadoDTO`: `importeTotal`
  - `FacturaVentaReporteDTO`: `importeTotal`
  - `ArticuloPrecioDTO`: `precioVenta`
  - `ListaPrecioArticuloDTO`: `precioVenta`
  - Query param `montoMinimo` on `/api/facturas`, `/api/reportes/facturas/pdf`, `/api/reportes/facturas/excel` is now `BigDecimal`.
- **`ClienteDTO`** now includes default VAT condition fields:
  ```json
  {
    "id": 1,
    "cuitCuil": "30-12345678-1",
    "denominacion": "Empresa Demo S.A.",
    "condicionIvaId": 1,
    "condicionIvaDenominacion": "Responsable Inscripto"
  }
  ```

### 7. Pending for Phase 2 (Backend Feature Expansion)
- Dashboard KPIs & monthly revenue/status endpoints (can query the 6-month seeded `factura_venta` data directly).
- Full CRUD endpoints for Clientes, Artículos, Listas de Precio, Puntos de Venta (write ops already guarded by `ROLE_ADMIN`), and Usuarios (already guarded by `ROLE_ADMIN`).
- Runtime verification of Flyway + Hibernate `validate` against a running PostgreSQL instance.

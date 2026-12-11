<picture>
  <source media="(prefers-color-scheme: dark)" srcset="./docs/brand/facturitas-horizontal-dark.svg" />
  <source media="(prefers-color-scheme: light)" srcset="./docs/brand/facturitas-horizontal-light.svg" />
  <img alt="Facturitas" src="./docs/brand/facturitas-horizontal-light.svg" width="340" />
</picture>

**Facturitas** es una plataforma full-stack de facturación electrónica integrada en tiempo real con **ARCA / AFIP** (**WSAA** + **WSFEv1**) — construida con **Java 21**, **Spring Boot 3**, **PostgreSQL**, **TypeScript** y **Vite**.

![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot 3](https://img.shields.io/badge/Spring%20Boot-3.2-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-14+-4169E1?logo=postgresql&logoColor=white)
![TypeScript](https://img.shields.io/badge/TypeScript-5-3178C6?logo=typescript&logoColor=white)
![Vite](https://img.shields.io/badge/Vite-6-646CFF?logo=vite&logoColor=white)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](./LICENSE)
[![English](https://img.shields.io/badge/Lang-English-1E40AF)](README.en.md)

---

## Destacados

- **Integración fiscal real (ARCA / AFIP):** Firma de *Login Ticket Requests* (TRA) en PKCS#7/CMS con **BouncyCastle**, caché de tickets **WSAA** con precarga y reintento automático, y autorización de **CAE** vía **WSFEv1** (`JAX-WS`).
- **Concurrencia y aislamiento transaccional:** Sincronización de numeración por punto de venta y transacciones independientes por comprobante (`TransactionTemplate`) en envíos individuales y masivos por lote.
- **Ciclo de vida fiscal estricto:** Máquina de estados (`BORRADOR`, `EN_PROCESO`, `AUTORIZADA`, `RECHAZADA`, `ANULADA`) con emisión de **Factura C (COD. 011)** en Pesos Argentinos (`$`).
- **Comprobantes y reportes:** Descarga de **Factura C en PDF** con **código QR fiscal** oficial (iText 9) y exportación de reportes consolidados en **PDF** y **Excel (`.xlsx`)** (Apache POI).
- **Frontend modular sin frameworks pesados:** Arquitectura desacoplada en **TypeScript + Vite** con servicios HTTP por dominio, modales paginados de clientes y artículos, cálculo reactivo de importes y renderizado seguro del DOM.

---

## Vista previa

![Listado de facturas, filtros y envío a ARCA](docs/screenshots/listado.png)

| Alta de factura y cálculo reactivo | Comprobante autorizado por ARCA con CAE |
| :---: | :---: |
| ![Formulario de nueva factura](docs/screenshots/formulario.png) | ![Detalle de factura autorizada por ARCA](docs/screenshots/detalle-autorizada.png) |

<p align="center">
  <strong>Comprobante Factura C generado en PDF con QR fiscal ARCA</strong><br/><br/>
  <img src="docs/screenshots/factura-c-pdf.png" alt="Factura C PDF con QR fiscal ARCA" width="760" />
</p>

---

## Ciclo de vida del comprobante

Cada factura se rige por `EstadoFactura`:

| Estado | Editar | Informar ARCA | Anular | Eliminar |
| :--- | :---: | :---: | :---: | :---: |
| **BORRADOR** | Sí | Sí | Sí | Sí (baja física) |
| **EN_PROCESO** | No | No | No | No |
| **AUTORIZADA** | No | No | Sí | No |
| **RECHAZADA** | Sí | Sí | Sí | No |
| **ANULADA** | No | No | No | No |

- El número correlativo y la fecha de emisión son asignados recién cuando ARCA autoriza el comprobante; los borradores se muestran como `Borrador #ID`.
- En envíos por lote (`/api/facturas/informar-arca-lote`), cada factura corre en su propia transacción: si una falla o es rechazada por el fisco, las demás continúan y las autorizadas conservan su CAE.

---

## Puesta en marcha

### Requisitos previos
- **Java 17–21** (recomendado JDK 21)
- **Node.js 18+** con `npm`
- **PostgreSQL 14+**
- **Certificado X.509 y clave privada de Homologación ARCA / AFIP** *(opcional para probar borradores y catálogos locales)*

### 1. Base de datos
```sql
CREATE DATABASE factura_arca;
```
Configurá las credenciales mediante variables de entorno (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`) o en `backend/src/main/resources/application.properties`. El esquema `model` y los datos demo (`poblar_db.sql`) se inicializan automáticamente al arrancar.

### 2. Credenciales ARCA / AFIP
Copiá localmente (excluidos de Git en `.gitignore`):
- `backend/afip_private.key` — Clave privada RSA sin passphrase.
- `backend/afip_certificado.crt` — Certificado X.509 de homologación.

Definí la variable obligatoria `ARCA_CUIT` (sin guiones) antes de levantar el backend. El ticket WSAA se cachea automáticamente en memoria y en `backend/ta_wsfe_cache.xml` (hasta 12 h).

### 3. Backend (Spring Boot)
```powershell
# PowerShell
$env:ARCA_CUIT="TU_CUIT_SIN_GUIONES"
cd backend
.\gradlew.bat bootRun
```
```bash
# Linux / macOS
ARCA_CUIT=TU_CUIT_SIN_GUIONES ./gradlew -p backend bootRun
```
API REST disponible en `http://localhost:8080/api/facturas`.

### 4. Frontend (TypeScript + Vite)
```bash
cd frontend
npm install
npm run dev
```
Aplicación disponible en `http://localhost:5173`.

---

## Referencia técnica

<details>
<summary><strong>Estructura del proyecto</strong></summary>

```text
.
├── backend/                                  # API REST (Spring Boot 3 + JPA + PostgreSQL + JAX-WS)
│   ├── src/main/java/com/facturaarca/
│   │   ├── arca/                             # ArcaWsaaClient (PKCS#7), ArcaWsfeClient (SOAP)
│   │   ├── wsfe/                             # Clases SOAP generadas desde el WSDL oficial
│   │   ├── config/                           # Configuración MVC y CORS (WebConfig)
│   │   ├── controllers/                      # Controladores REST y ManejadorErrores
│   │   ├── dto/                              # DTOs de entrada, salida y paginación
│   │   ├── entities/                         # Entidades JPA del modelo de dominio
│   │   ├── enums/                            # EstadoFactura y reglas de negocio
│   │   ├── repository/                       # Repositorios Spring Data JPA
│   │   ├── services/                         # FacturaService, ArcaService, FacturaPdfService, ReporteService, CatalogoService, ClienteService
│   │   └── util/                             # Utilidades de formato y escape SQL
│   └── src/main/resources/
│       ├── application.properties
│       └── poblar_db.sql
└── frontend/                                 # Cliente Web (TypeScript + HTML5 + Vite)
    ├── index.html / listado.ts               # Listado de facturas, filtros y envío por lote
    ├── factura.html / factura.ts             # Alta, edición y detalle de comprobante
    ├── components/                           # Modales paginados, tabla reactiva, toasts, paginador
    ├── models/                               # Modelos de dominio y DTOs
    ├── services/                             # Clientes HTTP desacoplados por dominio
    └── utils/                                # Cálculos, formato y utilidades DOM
```

</details>

<details>
<summary><strong>Endpoints de la API REST</strong></summary>

#### Facturación
| Método | Ruta | Descripción |
| :--- | :--- | :--- |
| `GET` | `/api/facturas` | Listado paginado con filtros (`fechaDesde`, `fechaHasta`, `estado`, `montoMinimo`, `clienteId`, `busqueda`, `informadaArca`, `pagina`, `tamanio`). |
| `GET` | `/api/facturas/{id}` | Detalle completo de una factura con artículos y totales. |
| `GET` | `/api/facturas/{id}/pdf` | Descarga del comprobante individual en PDF (Factura C con QR fiscal). |
| `POST` | `/api/facturas` | Crea una factura en estado `BORRADOR`. |
| `PUT` | `/api/facturas/{id}` | Edita una factura en estado `BORRADOR` o `RECHAZADA`. |
| `DELETE` | `/api/facturas/{id}` | Baja física (solo en estado `BORRADOR`). |
| `POST` | `/api/facturas/{id}/anular` | Anula una factura (`BORRADOR`, `RECHAZADA` o `AUTORIZADA`). |
| `POST` | `/api/facturas/{id}/informar-arca` | Solicita CAE ante WSFEv1 y persiste el resultado. |
| `POST` | `/api/facturas/informar-arca-lote` | Envío masivo a ARCA con procesamiento atómico por comprobante. |

#### Catálogos y búsqueda
| Método | Ruta | Descripción |
| :--- | :--- | :--- |
| `GET` | `/api/clientes/buscar` | Búsqueda paginada de clientes por razón social o CUIT. |
| `GET` | `/api/articulos` | Búsqueda de artículos por lista de precios (mín. 3 caracteres). |
| `GET` | `/api/articulos/buscar` | Búsqueda paginada por código, denominación o marca y lista de precios. |
| `GET` | `/api/articulos/{id}/listas-precio` | Listas de precios disponibles para un artículo. |
| `GET` | `/api/listas-precio` | Catálogo de listas de precios activas. |
| `GET` | `/api/puntos-venta` | Catálogo de puntos de venta configurados. |
| `GET` | `/api/condiciones-iva` | Catálogo de condiciones de IVA (AFIP). |
| `GET` | `/api/tipos-moneda` | Catálogo de monedas (Peso Argentino). |

#### Reportes consolidados
| Método | Ruta | Descripción |
| :--- | :--- | :--- |
| `GET` | `/api/reportes/facturas/pdf` | Reporte consolidado en PDF (apaisado). |
| `GET` | `/api/reportes/facturas/excel` | Reporte consolidado en Microsoft Excel (`.xlsx`). |

</details>

---

## Equipo y origen del proyecto

Desarrollado en equipo para la cátedra **Desarrollo de Software (UTN FRM)** y extraído como repositorio independiente para su documentación y presentación técnica.

- **Equipo:** Franco Castellarin, Matías Oliva, Thiago Sinatra, Mailén Claros y Karina Vega.
- **Repositorio original de la cursada:** [TPs-Desarrollo-de-Software](https://github.com/m4tiasnt/TPs-Desarrollo-de-Software)
